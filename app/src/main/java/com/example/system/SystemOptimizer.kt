package com.example.system

import android.app.Activity
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.view.WindowManager
import com.example.data.BackgroundAppItem
import com.example.data.PermissionStatus

class SystemOptimizer(context: Context) {

    private val appContext = context.applicationContext
    private val activityManager =
        appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
    private val wifiManager =
        appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var activeWifiLock: WifiManager.WifiLock? = null
    private var previousDndFilter: Int? = null

    fun checkPermissions(): PermissionStatus {
        return PermissionStatus(
            usageAccessGranted = hasUsageStatsPermission(),
            dndAccessGranted = runCatching {
                notificationManager?.isNotificationPolicyAccessGranted == true
            }.getOrDefault(false),
        )
    }

    fun hasUsageStatsPermission(): Boolean {
        return runCatching {
            val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return@runCatching false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    appContext.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    appContext.packageName,
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun queryRecentBackgroundApps(): List<BackgroundAppItem> {
        if (!hasUsageStatsPermission()) return emptyList()

        return runCatching {
            val usageStatsManager =
                appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                    ?: return@runCatching emptyList()
            val end = System.currentTimeMillis()
            val start = end - 1000L * 60L * 60L * 6L // last 6 hours

            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                start,
                end,
            ).orEmpty()

            val pm = appContext.packageManager
            val excluded = setOf(
                appContext.packageName,
                "com.dts.freefiremax",
                "com.dts.freefireth",
            )

            stats
                .filter { it.packageName !in excluded && it.lastTimeUsed > start }
                .groupBy { it.packageName }
                .mapNotNull { (pkg, entries) ->
                    val latest = entries.maxByOrNull { it.lastTimeUsed } ?: return@mapNotNull null
                    val appInfo = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getApplicationInfo(pkg, 0)
                        }
                    }.getOrNull() ?: return@mapNotNull null

                    val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    if (isSystemApp) return@mapNotNull null

                    pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null

                    val label = pm.getApplicationLabel(appInfo).toString()
                    val totalFg = entries.sumOf { it.totalTimeInForeground }

                    BackgroundAppItem(
                        packageName = pkg,
                        appName = label,
                        lastUsedTimestamp = latest.lastTimeUsed,
                        totalTimeInForegroundMs = totalFg,
                        isSelected = true,
                        wasTrimmed = false,
                    )
                }
                .sortedByDescending { it.lastUsedTimestamp }
                .take(20)
        }.getOrDefault(emptyList())
    }

    fun trimBackgroundProcesses(packages: List<String>): Int {
        var trimmed = 0
        val am = activityManager
        if (am != null) {
            packages.forEach { pkg ->
                runCatching {
                    am.killBackgroundProcesses(pkg)
                    trimmed++
                }
            }
        }
        runCatching {
            appContext.cacheDir?.deleteRecursively()
        }
        return trimmed
    }

    fun applyWindowRefreshRateAndAwake(
        activity: Activity?,
        displayModeId: Int?,
        keepScreenAwake: Boolean,
    ): Boolean {
        activity ?: return false
        return runCatching {
            val window = activity.window ?: return@runCatching false
            val params = window.attributes
            var modeUpdated = false
            if (displayModeId != null && params.preferredDisplayModeId != displayModeId) {
                params.preferredDisplayModeId = displayModeId
                modeUpdated = true
            }
            if (keepScreenAwake) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            if (modeUpdated) {
                window.attributes = params
            }
            true
        }.getOrDefault(false)
    }

    fun setGamingDnd(enable: Boolean): Boolean {
        val nm = notificationManager ?: return false
        if (!runCatching { nm.isNotificationPolicyAccessGranted }.getOrDefault(false)) return false
        return runCatching {
            if (enable) {
                if (previousDndFilter == null) {
                    previousDndFilter = nm.currentInterruptionFilter
                }
                nm.setInterruptionFilter(
                    NotificationManager.INTERRUPTION_FILTER_PRIORITY,
                )
            } else {
                val restore = previousDndFilter ?: NotificationManager.INTERRUPTION_FILTER_ALL
                nm.setInterruptionFilter(restore)
                previousDndFilter = null
            }
            true
        }.getOrDefault(false)
    }

    fun setWifiLowLatencyLock(enable: Boolean): Boolean {
        val wm = wifiManager ?: return false
        return runCatching {
            if (enable) {
                if (activeWifiLock == null) {
                    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    } else {
                        @Suppress("DEPRECATION")
                        WifiManager.WIFI_MODE_FULL_HIGH_PERF
                    }
                    activeWifiLock = wm.createWifiLock(mode, "FFMaxBooster:LowLatency").apply {
                        setReferenceCounted(false)
                    }
                }
                if (activeWifiLock?.isHeld == false) {
                    activeWifiLock?.acquire()
                }
                activeWifiLock?.isHeld == true
            } else {
                if (activeWifiLock?.isHeld == true) {
                    activeWifiLock?.release()
                }
                false
            }
        }.getOrDefault(false)
    }

    fun releaseSessionLocks() {
        setWifiLowLatencyLock(false)
        if (previousDndFilter != null) {
            setGamingDnd(false)
        }
    }

    fun launchApp(packageName: String): Boolean {
        val intent = appContext.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            appContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openPlayStoreForGame(packageName: String) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val started = runCatching {
            appContext.startActivity(marketIntent)
            true
        }.getOrDefault(false)
        if (!started) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { appContext.startActivity(webIntent) }
        }
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun openDndAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun openDisplaySettings() {
        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun openBatterySaverSettings() {
        val intent = Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { appContext.startActivity(intent) }
    }

    fun openAppDetailsSettings(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appContext.startActivity(intent) }
    }
}
