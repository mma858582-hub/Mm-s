package com.example.data

enum class PerformanceMode(
    val title: String,
    val tag: String,
    val summary: String,
    val telemetryIntervalMs: Long,
    val prefersMaxRefreshRate: Boolean,
    val prefersLowLatencyWifi: Boolean,
    val prefersDnd: Boolean,
) {
    BALANCED(
        title = "Balanced",
        tag = "DAILY",
        summary = "Standard 1s telemetry polling, keeps OS thermal defaults.",
        telemetryIntervalMs = 1500L,
        prefersMaxRefreshRate = false,
        prefersLowLatencyWifi = false,
        prefersDnd = false,
    ),
    PRO_GAMING(
        title = "Pro Gaming",
        tag = "MAX FPS",
        summary = "Locks highest supported display Hz, Wi-Fi low-latency lock & DND focus.",
        telemetryIntervalMs = 800L,
        prefersMaxRefreshRate = true,
        prefersLowLatencyWifi = true,
        prefersDnd = true,
    ),
    THERMAL_GUARD(
        title = "Thermal Guard",
        tag = "COOL",
        summary = "Caps target at 60–90 Hz when warm to prevent Vivo thermal throttling.",
        telemetryIntervalMs = 1200L,
        prefersMaxRefreshRate = false,
        prefersLowLatencyWifi = true,
        prefersDnd = true,
    ),
}

enum class ThermalState(val label: String, val severityIndex: Int) {
    NONE("Cool", 0),
    LIGHT("Warm", 1),
    MODERATE("Elevated", 2),
    SEVERE("Hot", 3),
    CRITICAL("Throttling", 4),
    UNKNOWN("Monitoring", 0),
}

enum class BoostPhase {
    IDLE,
    SCANNING,
    OPTIMIZING,
    ACTIVE,
}

data class DisplayModeInfo(
    val modeId: Int,
    val width: Int,
    val height: Int,
    val refreshRateHz: Float,
)

data class FpsOption(
    val targetFps: Int,
    val displayModeId: Int?,
    val actualRefreshRateHz: Float,
    val isHardwareSupported: Boolean,
    val statusBadge: String,
    val detailText: String,
)

data class DisplayCapabilityInfo(
    val currentRefreshRateHz: Float = 60f,
    val maxHardwareRefreshRateHz: Float = 60f,
    val supportedModes: List<DisplayModeInfo> = emptyList(),
    val fpsOptions: List<FpsOption> = emptyList(),
    val manufacturer: String = "",
    val model: String = "",
    val socLabel: String = "",
    val androidVersionLabel: String = "",
    val isVivoV40e5G: Boolean = false,
)

data class RamStats(
    val totalBytes: Long = 0L,
    val availBytes: Long = 0L,
    val usedBytes: Long = 0L,
    val usagePercent: Float = 0f,
    val isLowMemory: Boolean = false,
    val history: List<Float> = emptyList(),
) {
    val totalGb: Float get() = totalBytes / (1024f * 1024f * 1024f)
    val usedGb: Float get() = usedBytes / (1024f * 1024f * 1024f)
    val availMb: Long get() = availBytes / (1024L * 1024L)
}

data class CpuStats(
    val coreCount: Int = 1,
    val currentFreqsMhz: List<Int> = emptyList(),
    val maxFreqsMhz: List<Int> = emptyList(),
    val loadPercent: Float = 0f,
    val sourceLabel: String = "OS Scheduler",
    val isPerCoreSysfsReadable: Boolean = false,
    val thermalState: ThermalState = ThermalState.UNKNOWN,
    val thermalHeadroom: Float? = null,
    val history: List<Float> = emptyList(),
)

data class BatteryStats(
    val levelPercent: Int = 0,
    val temperatureC: Float = 0f,
    val voltageMv: Int = 0,
    val isCharging: Boolean = false,
    val chargeSource: String = "Battery",
    val healthLabel: String = "Good",
    val isPowerSaveMode: Boolean = false,
)

data class PingEndpoint(
    val label: String,
    val host: String,
    val port: Int,
)

data class NetworkPingStats(
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val packetLossPercent: Int = 0,
    val transportType: String = "Checking…",
    val signalDetail: String = "",
    val selectedEndpoint: PingEndpoint = DEFAULT_ENDPOINTS.first(),
    val isTesting: Boolean = false,
    val history: List<Float> = emptyList(),
    val lastError: String? = null,
) {
    companion object {
        val DEFAULT_ENDPOINTS = listOf(
            PingEndpoint("SG / SEA Edge", "1.1.1.1", 443),
            PingEndpoint("IN / South Asia", "8.8.8.8", 443),
            PingEndpoint("Global Anycast", "9.9.9.9", 443),
        )
    }
}

data class InstalledGameInfo(
    val packageName: String,
    val displayName: String,
    val versionName: String?,
    val isInstalled: Boolean,
)

data class BackgroundAppItem(
    val packageName: String,
    val appName: String,
    val lastUsedTimestamp: Long,
    val totalTimeInForegroundMs: Long,
    val isSelected: Boolean = true,
    val wasTrimmed: Boolean = false,
)

data class SmoothGameplaySettings(
    val keepScreenAwake: Boolean = true,
    val enableDndDuringBoost: Boolean = true,
    val wifiLowLatencyLock: Boolean = true,
    val autoTrimOnBoost: Boolean = true,
)

data class PermissionStatus(
    val usageAccessGranted: Boolean = false,
    val dndAccessGranted: Boolean = false,
)

data class BoostResultSummary(
    val timestampMs: Long,
    val ramReclaimedMb: Long,
    val trimmedAppCount: Int,
    val appliedRefreshRateHz: Float,
    val dndActivated: Boolean,
    val wifiLockActive: Boolean,
    val powerSaveWarning: Boolean,
    val performanceMode: PerformanceMode,
    val actionsTaken: List<String>,
)
