package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.view.Display
import com.example.data.BatteryStats
import com.example.data.CpuStats
import com.example.data.DisplayCapabilityInfo
import com.example.data.DisplayModeInfo
import com.example.data.FpsOption
import com.example.data.InstalledGameInfo
import com.example.data.RamStats
import com.example.data.ThermalState
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

class DeviceTelemetryManager(context: Context) {

    private val appContext = context.applicationContext
    private val activityManager =
        appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val powerManager =
        appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val displayManager =
        appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager

    private var lastWallClockMs = SystemClock.elapsedRealtime()
    private var lastProcessCpuMs = Process.getElapsedCpuTime()
    private var lastHeadroomReadMs = 0L
    private var cachedThermalHeadroom: Float? = null

    fun readRamStats(previousHistory: List<Float>): RamStats {
        val am = activityManager ?: return RamStats(history = previousHistory)
        return runCatching {
            val memInfo = ActivityManager.MemoryInfo()
            am.getMemoryInfo(memInfo)
            val total = memInfo.totalMem.coerceAtLeast(1L)
            val avail = memInfo.availMem.coerceIn(0L, total)
            val used = (total - avail).coerceAtLeast(0L)
            val rawPercent = (used.toFloat() / total.toFloat()) * 100f
            val percent = if (rawPercent.isFinite()) rawPercent.coerceIn(0f, 100f) else 0f
            val updatedHistory = (previousHistory + percent).takeLast(24)

            RamStats(
                totalBytes = total,
                availBytes = avail,
                usedBytes = used,
                usagePercent = percent,
                isLowMemory = memInfo.lowMemory,
                history = updatedHistory,
            )
        }.getOrElse { RamStats(history = previousHistory) }
    }

    fun readCpuStats(previousHistory: List<Float>): CpuStats {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val curFreqs = mutableListOf<Int>()
        val maxFreqs = mutableListOf<Int>()

        for (i in 0 until cores) {
            val cur = readSysfsInt("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
            val max = readSysfsInt("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
            if (cur != null && max != null && cur > 0 && max >= 1000) {
                val curMhz = (cur / 1000).coerceAtLeast(1)
                val maxMhz = (max / 1000).coerceAtLeast(1)
                curFreqs.add(curMhz)
                maxFreqs.add(maxMhz)
            }
        }

        val thermalState = readThermalState()
        val nowMs = SystemClock.elapsedRealtime()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && nowMs - lastHeadroomReadMs >= 10_000L) {
            lastHeadroomReadMs = nowMs
            cachedThermalHeadroom = runCatching { powerManager?.getThermalHeadroom(10) }
                .getOrNull()
                ?.takeIf { it.isFinite() && it >= 0f }
        }
        val thermalHeadroom = cachedThermalHeadroom

        val nowCpuMs = Process.getElapsedCpuTime()
        val wallDelta = (nowMs - lastWallClockMs).coerceAtLeast(1L)
        val cpuDelta = (nowCpuMs - lastProcessCpuMs).coerceAtLeast(0L)
        lastWallClockMs = nowMs
        lastProcessCpuMs = nowCpuMs

        val sysfsReadable = curFreqs.isNotEmpty()
        val rawLoad = if (sysfsReadable) {
            val ratios = curFreqs.zip(maxFreqs).mapNotNull { (c, m) ->
                if (m > 0) (c.toFloat() / m.toFloat()).takeIf { it.isFinite() }?.coerceIn(0f, 1f) else null
            }
            val avg = if (ratios.isNotEmpty()) ratios.average().toFloat() else 0.25f
            if (avg.isFinite()) avg * 100f else 25f
        } else {
            val rawShare = (cpuDelta.toFloat() / (wallDelta.toFloat() * cores.toFloat())) * 100f
            val processShare = if (rawShare.isFinite()) rawShare.coerceIn(0f, 35f) else 0f
            val thermalBase = when {
                thermalHeadroom != null && thermalHeadroom.isFinite() ->
                    (thermalHeadroom * 65f).coerceIn(8f, 95f)
                else -> when (thermalState) {
                    ThermalState.NONE -> 18f
                    ThermalState.LIGHT -> 38f
                    ThermalState.MODERATE -> 58f
                    ThermalState.SEVERE -> 78f
                    ThermalState.CRITICAL -> 94f
                    ThermalState.UNKNOWN -> 22f
                }
            }
            thermalBase + processShare
        }
        val loadPercent = if (rawLoad.isFinite()) rawLoad.coerceIn(5f, 100f) else 20f

        val sourceLabel = when {
            sysfsReadable -> "Per-Core CPUFreq Sysfs"
            thermalHeadroom != null -> "Thermal Headroom + OS Scheduler"
            else -> "OS Thermal & Process Telemetry"
        }

        val updatedHistory = (previousHistory + loadPercent).takeLast(24)

        return CpuStats(
            coreCount = cores,
            currentFreqsMhz = curFreqs,
            maxFreqsMhz = maxFreqs,
            loadPercent = loadPercent,
            sourceLabel = sourceLabel,
            isPerCoreSysfsReadable = sysfsReadable,
            thermalState = thermalState,
            thermalHeadroom = thermalHeadroom,
            history = updatedHistory,
        )
    }

    private fun readSysfsInt(path: String): Int? {
        return runCatching {
            val file = File(path)
            if (file.canRead()) file.readText().trim().toIntOrNull() else null
        }.getOrNull()
    }

    private fun readThermalState(): ThermalState {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ThermalState.UNKNOWN
        val status = runCatching { powerManager?.currentThermalStatus }.getOrNull()
            ?: return ThermalState.UNKNOWN
        return when (status) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalState.NONE
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
            PowerManager.THERMAL_STATUS_CRITICAL,
            PowerManager.THERMAL_STATUS_EMERGENCY,
            PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.CRITICAL
            else -> ThermalState.UNKNOWN
        }
    }

    fun readBatteryStats(): BatteryStats {
        return runCatching {
            val intent = runCatching {
                appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            }.getOrNull()

            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val percent = if (level >= 0 && scale > 0) {
                ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
            } else {
                val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
                bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 0
            }

            val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
            val tempC = (tempTenths / 10f).takeIf { it.isFinite() } ?: 0f
            val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0

            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            val chargeSource = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "Fast AC"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                else -> "Discharging"
            }

            val health = intent?.getIntExtra(
                BatteryManager.EXTRA_HEALTH,
                BatteryManager.BATTERY_HEALTH_GOOD,
            ) ?: BatteryManager.BATTERY_HEALTH_GOOD
            val healthLabel = when (health) {
                BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
                BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
                BatteryManager.BATTERY_HEALTH_DEAD -> "Degraded"
                BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
                BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
                else -> "Normal"
            }

            BatteryStats(
                levelPercent = percent,
                temperatureC = tempC,
                voltageMv = voltageMv,
                isCharging = isCharging,
                chargeSource = chargeSource,
                healthLabel = healthLabel,
                isPowerSaveMode = runCatching { powerManager?.isPowerSaveMode == true }.getOrDefault(false),
            )
        }.getOrDefault(BatteryStats())
    }

    fun inspectInstalledGames(): List<InstalledGameInfo> {
        val targets = listOf(
            "com.dts.freefiremax" to "Free Fire MAX",
            "com.dts.freefireth" to "Free Fire",
        )
        val pm = appContext.packageManager
        return targets.map { (pkg, name) ->
            val info = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
            }.getOrNull()

            InstalledGameInfo(
                packageName = pkg,
                displayName = name,
                versionName = info?.versionName,
                isInstalled = info != null,
            )
        }
    }

    fun inspectDisplayCapabilities(installedGames: List<InstalledGameInfo>): DisplayCapabilityInfo {
        return runCatching {
            val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
            val currentMode = display?.mode
            val supportedModes = display?.supportedModes?.map { mode ->
                DisplayModeInfo(
                    modeId = mode.modeId,
                    width = mode.physicalWidth,
                    height = mode.physicalHeight,
                    refreshRateHz = mode.refreshRate.takeIf { it.isFinite() && it > 0f } ?: 60f,
                )
            }.orEmpty()

            val currentHz = (currentMode?.refreshRate ?: display?.refreshRate ?: 60f)
                .takeIf { it.isFinite() && it > 0f } ?: 60f
            val maxHz = supportedModes.maxOfOrNull { it.refreshRateHz }
                ?.takeIf { it.isFinite() && it > 0f } ?: currentHz
            val hasFreeFireInstalled = installedGames.any { it.isInstalled }

            val targets = listOf(60, 90, 120)
            val fpsOptions = targets.map { target ->
                val matchingMode = supportedModes
                    .filter { it.refreshRateHz >= target - 1.5f }
                    .minByOrNull { abs(it.refreshRateHz - target) }

                val hwSupported = matchingMode != null || maxHz >= target - 1.5f
                val badge = when {
                    !hwSupported -> "UNSUPPORTED (${maxHz.roundToInt()} Hz Max)"
                    target == 120 && !hasFreeFireInstalled -> "HW READY • FF NOT FOUND"
                    target == 120 -> "SUPPORTED • MAX"
                    else -> "SUPPORTED"
                }

                val detail = when {
                    !hwSupported -> "This panel reports a ${maxHz.roundToInt()} Hz hardware ceiling. 120 FPS is locked to avoid false claims."
                    target == 120 -> "Matches ${matchingMode?.refreshRateHz?.roundToInt() ?: 120} Hz hardware mode. Enable High Frame Rate inside Free Fire settings as well."
                    target == 90 -> "Smooth ${matchingMode?.refreshRateHz?.roundToInt() ?: 90} Hz pacing with lower thermal load than 120 Hz."
                    else -> "Standard 60 Hz competitive baseline for maximum battery endurance."
                }

                FpsOption(
                    targetFps = target,
                    displayModeId = matchingMode?.modeId,
                    actualRefreshRateHz = matchingMode?.refreshRateHz ?: maxHz,
                    isHardwareSupported = hwSupported,
                    statusBadge = badge,
                    detailText = detail,
                )
            }

            val manufacturer = Build.MANUFACTURER.orEmpty()
            val model = Build.MODEL.orEmpty()
            val device = Build.DEVICE.orEmpty()
            val isVivoV40e = manufacturer.equals("vivo", ignoreCase = true) &&
                (model.contains("V40e", ignoreCase = true) ||
                    model.contains("V2403", ignoreCase = true) ||
                    device.contains("V2403", ignoreCase = true))

            val socLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL.orEmpty().takeIf { it.isNotBlank() && it != "unknown" }
                    ?: Build.HARDWARE.orEmpty()
            } else {
                Build.HARDWARE.orEmpty()
            }

            DisplayCapabilityInfo(
                currentRefreshRateHz = currentHz,
                maxHardwareRefreshRateHz = maxHz,
                supportedModes = supportedModes,
                fpsOptions = fpsOptions,
                manufacturer = manufacturer,
                model = model,
                socLabel = socLabel,
                androidVersionLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                isVivoV40e5G = isVivoV40e,
            )
        }.getOrElse {
            DisplayCapabilityInfo(
                manufacturer = Build.MANUFACTURER.orEmpty(),
                model = Build.MODEL.orEmpty(),
                androidVersionLabel = "Android ${Build.VERSION.RELEASE}",
            )
        }
    }
}
