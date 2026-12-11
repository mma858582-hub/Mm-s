package com.example.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackgroundAppItem
import com.example.data.BatteryStats
import com.example.data.BoostPhase
import com.example.data.BoostResultSummary
import com.example.data.BoosterPreferencesRepository
import com.example.data.CpuStats
import com.example.data.DisplayCapabilityInfo
import com.example.data.InstalledGameInfo
import com.example.data.NetworkPingStats
import com.example.data.PerformanceMode
import com.example.data.PermissionStatus
import com.example.data.PingEndpoint
import com.example.data.RamStats
import com.example.data.SmoothGameplaySettings
import com.example.system.DeviceTelemetryManager
import com.example.system.NetworkPingMonitor
import com.example.system.SystemOptimizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BoosterUiState(
    val ramStats: RamStats = RamStats(),
    val cpuStats: CpuStats = CpuStats(),
    val batteryStats: BatteryStats = BatteryStats(),
    val networkPingStats: NetworkPingStats = NetworkPingStats(),
    val displayCapabilities: DisplayCapabilityInfo = DisplayCapabilityInfo(),
    val installedGames: List<InstalledGameInfo> = emptyList(),
    val backgroundApps: List<BackgroundAppItem> = emptyList(),
    val permissions: PermissionStatus = PermissionStatus(),
    val performanceMode: PerformanceMode = PerformanceMode.PRO_GAMING,
    val selectedFpsTarget: Int = 120,
    val liveRenderedFps: Int = 60,
    val smoothSettings: SmoothGameplaySettings = SmoothGameplaySettings(),
    val boostPhase: BoostPhase = BoostPhase.IDLE,
    val boostProgress: Float = 0f,
    val boostStatusText: String = "SYSTEM STANDBY",
    val lastBoostSummary: BoostResultSummary? = null,
    val totalBoostsCount: Int = 0,
    val lastBoostTimestampMs: Long = 0L,
    val isRefreshingApps: Boolean = false,
    val isSymbolicKeyUnlocked: Boolean = false,
    val symbolicKeyLabel: String = "V40E-PRO-KEY",
)

class BoosterViewModel(application: Application) : AndroidViewModel(application) {

    private val telemetry = DeviceTelemetryManager(application)
    private val pingMonitor = NetworkPingMonitor(application)
    private val optimizer = SystemOptimizer(application)
    private val prefsRepo = BoosterPreferencesRepository(application)

    private val _uiState = MutableStateFlow(BoosterUiState())
    val uiState: StateFlow<BoosterUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    init {
        refreshStaticAndPermissions()
        observePreferences()
        startTelemetryLoop()
        runPingDiagnostic()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            prefsRepo.preferencesFlow.collectLatest { prefs ->
                _uiState.update { state ->
                    val maxSupported = state.displayCapabilities.maxHardwareRefreshRateHz.toInt()
                        .coerceAtLeast(60)
                    val effectiveFps = state.displayCapabilities.fpsOptions
                        .filter { it.isHardwareSupported }
                        .maxByOrNull { if (it.targetFps <= prefs.preferredFps) it.targetFps else 0 }
                        ?.targetFps ?: prefs.preferredFps.coerceAtMost(maxSupported)

                    state.copy(
                        performanceMode = prefs.performanceMode,
                        selectedFpsTarget = effectiveFps,
                        smoothSettings = prefs.smoothSettings,
                        lastBoostTimestampMs = prefs.lastBoostTimestampMs,
                        totalBoostsCount = prefs.totalBoostsCount,
                        isSymbolicKeyUnlocked = prefs.isSymbolicKeyUnlocked,
                        symbolicKeyLabel = prefs.symbolicKeyLabel,
                    )
                }
            }
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                val interval = _uiState.value.performanceMode.telemetryIntervalMs
                val current = _uiState.value

                val snapshot = withContext(Dispatchers.IO) {
                    val ram = telemetry.readRamStats(current.ramStats.history)
                    val cpu = telemetry.readCpuStats(current.cpuStats.history)
                    val battery = telemetry.readBatteryStats()
                    val (transport, detail) = pingMonitor.readTransportInfo()
                    val perms = optimizer.checkPermissions()
                    TelemetrySnapshot(ram, cpu, battery, transport, detail, perms)
                }

                _uiState.update { state ->
                    state.copy(
                        ramStats = snapshot.ram,
                        cpuStats = snapshot.cpu,
                        batteryStats = snapshot.battery,
                        permissions = snapshot.perms,
                        networkPingStats = state.networkPingStats.copy(
                            transportType = snapshot.transport,
                            signalDetail = snapshot.detail,
                        ),
                    )
                }
                delay(interval)
            }
        }
    }

    fun refreshStaticAndPermissions() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val games = telemetry.inspectInstalledGames()
                val display = telemetry.inspectDisplayCapabilities(games)
                val perms = optimizer.checkPermissions()
                val apps = if (perms.usageAccessGranted) {
                    optimizer.queryRecentBackgroundApps()
                } else {
                    emptyList()
                }
                StaticLoadResult(games, display, perms, apps)
            }

            _uiState.update { state ->
                val validFps = loaded.display.fpsOptions
                    .filter { it.isHardwareSupported }
                    .lastOrNull { it.targetFps <= state.selectedFpsTarget }
                    ?.targetFps
                    ?: loaded.display.fpsOptions.firstOrNull { it.isHardwareSupported }?.targetFps
                    ?: 60

                state.copy(
                    installedGames = loaded.games,
                    displayCapabilities = loaded.display,
                    permissions = loaded.perms,
                    backgroundApps = loaded.apps,
                    selectedFpsTarget = validFps,
                )
            }
        }
    }

    fun updateLiveRenderedFps(fps: Int) {
        if (fps > 0 && _uiState.value.liveRenderedFps != fps) {
            _uiState.update { it.copy(liveRenderedFps = fps) }
        }
    }

    fun selectPerformanceMode(mode: PerformanceMode, activity: Activity?) {
        viewModelScope.launch {
            prefsRepo.setPerformanceMode(mode)
            val updatedSmooth = _uiState.value.smoothSettings.copy(
                enableDndDuringBoost = mode.prefersDnd,
                wifiLowLatencyLock = mode.prefersLowLatencyWifi,
            )
            prefsRepo.updateSmoothSettings(updatedSmooth)

            if (mode == PerformanceMode.THERMAL_GUARD && _uiState.value.selectedFpsTarget > 90) {
                val safeCap = _uiState.value.displayCapabilities.fpsOptions
                    .lastOrNull { it.isHardwareSupported && it.targetFps <= 90 }
                    ?.targetFps ?: 60
                prefsRepo.setPreferredFps(safeCap)
                applyWindowPreferences(activity, safeCap, updatedSmooth.keepScreenAwake)
            } else if (mode == PerformanceMode.PRO_GAMING) {
                val maxCap = _uiState.value.displayCapabilities.fpsOptions
                    .lastOrNull { it.isHardwareSupported }
                    ?.targetFps ?: 60
                prefsRepo.setPreferredFps(maxCap)
                applyWindowPreferences(activity, maxCap, updatedSmooth.keepScreenAwake)
            }

            _toastEvents.tryEmit("${mode.title} mode activated")
        }
    }

    fun selectFpsTarget(targetFps: Int, activity: Activity?) {
        val option = _uiState.value.displayCapabilities.fpsOptions
            .firstOrNull { it.targetFps == targetFps } ?: return
        if (!option.isHardwareSupported) {
            _toastEvents.tryEmit(
                "Hardware panel max is ${_uiState.value.displayCapabilities.maxHardwareRefreshRateHz.toInt()} Hz",
            )
            return
        }
        viewModelScope.launch {
            prefsRepo.setPreferredFps(targetFps)
            applyWindowPreferences(
                activity,
                targetFps,
                _uiState.value.smoothSettings.keepScreenAwake,
            )
            _toastEvents.tryEmit("Display pacing target set to $targetFps FPS")
        }
    }

    fun updateSmoothSettings(settings: SmoothGameplaySettings, activity: Activity?) {
        viewModelScope.launch {
            prefsRepo.updateSmoothSettings(settings)
            applyWindowPreferences(activity, _uiState.value.selectedFpsTarget, settings.keepScreenAwake)
        }
    }

    fun applyWindowPreferences(activity: Activity?, targetFps: Int, keepAwake: Boolean) {
        val modeId = _uiState.value.displayCapabilities.fpsOptions
            .firstOrNull { it.targetFps == targetFps && it.isHardwareSupported }
            ?.displayModeId
        optimizer.applyWindowRefreshRateAndAwake(activity, modeId, keepAwake)
    }

    fun runOneTapBoost(activity: Activity?) {
        if (_uiState.value.boostPhase == BoostPhase.SCANNING ||
            _uiState.value.boostPhase == BoostPhase.OPTIMIZING
        ) {
            return
        }

        if (_uiState.value.boostPhase == BoostPhase.ACTIVE) {
            deactivateBoostSession()
            return
        }

        viewModelScope.launch {
            val actions = mutableListOf<String>()
            val beforeRam = withContext(Dispatchers.IO) {
                telemetry.readRamStats(_uiState.value.ramStats.history)
            }

            _uiState.update {
                it.copy(
                    boostPhase = BoostPhase.SCANNING,
                    boostProgress = 0.25f,
                    boostStatusText = "SCANNING MEMORY & THERMAL HEADROOM…",
                )
            }
            delay(360)

            _uiState.update {
                it.copy(
                    boostPhase = BoostPhase.OPTIMIZING,
                    boostProgress = 0.55f,
                    boostStatusText = "APPLYING DISPLAY & LOW-LATENCY PROFILE…",
                )
            }

            val state = _uiState.value
            val selectedOption = state.displayCapabilities.fpsOptions
                .firstOrNull { it.targetFps == state.selectedFpsTarget && it.isHardwareSupported }
                ?: state.displayCapabilities.fpsOptions.lastOrNull { it.isHardwareSupported }

            val windowApplied = optimizer.applyWindowRefreshRateAndAwake(
                activity = activity,
                displayModeId = selectedOption?.displayModeId,
                keepScreenAwake = state.smoothSettings.keepScreenAwake,
            )
            val appliedHz = selectedOption?.actualRefreshRateHz
                ?: state.displayCapabilities.currentRefreshRateHz
            if (windowApplied) {
                actions.add("Locked app window pacing to ${appliedHz.toInt()} Hz")
            }

            val ioWork = withContext(Dispatchers.IO) {
                val wifiLocked = if (state.smoothSettings.wifiLowLatencyLock) {
                    optimizer.setWifiLowLatencyLock(true)
                } else {
                    false
                }
                val dndApplied = if (state.smoothSettings.enableDndDuringBoost &&
                    state.permissions.dndAccessGranted
                ) {
                    optimizer.setGamingDnd(true)
                } else {
                    false
                }
                var trimmedCount = 0
                if (state.smoothSettings.autoTrimOnBoost) {
                    val packagesToTrim = state.backgroundApps
                        .filter { it.isSelected }
                        .map { it.packageName }
                    trimmedCount = optimizer.trimBackgroundProcesses(packagesToTrim)
                }
                Triple(wifiLocked, dndApplied, trimmedCount)
            }

            val wifiLocked = ioWork.first
            val dndApplied = ioWork.second
            val trimmedCount = ioWork.third

            if (wifiLocked) {
                actions.add("Acquired Wi-Fi Low-Latency Lock")
            }
            if (dndApplied) {
                actions.add("Enabled Do Not Disturb gaming focus")
            } else if (state.smoothSettings.enableDndDuringBoost && !state.permissions.dndAccessGranted) {
                actions.add("DND skipped (grant DND access to silence alerts)")
            }
            if (state.smoothSettings.autoTrimOnBoost) {
                if (trimmedCount > 0) {
                    actions.add("Trimmed $trimmedCount cached background process(es)")
                } else {
                    actions.add("Cleared internal cache (grant Usage Access to trim apps)")
                }
            }

            _uiState.update {
                it.copy(
                    boostProgress = 0.85f,
                    boostStatusText = "MEASURING NETWORK PING & RECLAIMED RAM…",
                )
            }

            val pingResult = pingMonitor.measurePing(
                state.networkPingStats.selectedEndpoint,
                state.networkPingStats.history,
            )
            delay(320)

            val (afterRam, battery) = withContext(Dispatchers.IO) {
                telemetry.readRamStats(state.ramStats.history) to telemetry.readBatteryStats()
            }
            val reclaimedMb = (afterRam.availMb - beforeRam.availMb).coerceAtLeast(0L)

            val now = System.currentTimeMillis()
            prefsRepo.recordBoost(now)

            val summary = BoostResultSummary(
                timestampMs = now,
                ramReclaimedMb = reclaimedMb,
                trimmedAppCount = trimmedCount,
                appliedRefreshRateHz = appliedHz,
                dndActivated = dndApplied,
                wifiLockActive = wifiLocked,
                powerSaveWarning = battery.isPowerSaveMode,
                performanceMode = state.performanceMode,
                actionsTaken = actions,
            )

            _uiState.update { cur ->
                cur.copy(
                    ramStats = afterRam,
                    batteryStats = battery,
                    networkPingStats = pingResult,
                    boostPhase = BoostPhase.ACTIVE,
                    boostProgress = 1f,
                    boostStatusText = "BOOST ACTIVE • ${state.performanceMode.tag}",
                    lastBoostSummary = summary,
                    backgroundApps = cur.backgroundApps.map { app ->
                        if (app.isSelected) app.copy(wasTrimmed = true) else app
                    },
                )
            }
        }
    }

    private fun deactivateBoostSession() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                optimizer.releaseSessionLocks()
            }
            _uiState.update {
                it.copy(
                    boostPhase = BoostPhase.IDLE,
                    boostProgress = 0f,
                    boostStatusText = "SYSTEM STANDBY",
                )
            }
            _toastEvents.tryEmit("Boost session locks released")
        }
    }

    fun selectPingEndpoint(endpoint: PingEndpoint) {
        _uiState.update {
            it.copy(networkPingStats = it.networkPingStats.copy(selectedEndpoint = endpoint))
        }
        runPingDiagnostic()
    }

    fun runPingDiagnostic() {
        if (_uiState.value.networkPingStats.isTesting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(networkPingStats = it.networkPingStats.copy(isTesting = true))
            }
            val result = pingMonitor.measurePing(
                _uiState.value.networkPingStats.selectedEndpoint,
                _uiState.value.networkPingStats.history,
            )
            _uiState.update { it.copy(networkPingStats = result) }
        }
    }

    fun refreshBackgroundApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingApps = true) }
            val (perms, apps) = withContext(Dispatchers.IO) {
                val p = optimizer.checkPermissions()
                val a = if (p.usageAccessGranted) optimizer.queryRecentBackgroundApps() else emptyList()
                p to a
            }
            _uiState.update {
                it.copy(
                    permissions = perms,
                    backgroundApps = apps,
                    isRefreshingApps = false,
                )
            }
        }
    }

    fun toggleAppSelection(packageName: String) {
        _uiState.update { state ->
            state.copy(
                backgroundApps = state.backgroundApps.map { app ->
                    if (app.packageName == packageName) {
                        app.copy(isSelected = !app.isSelected)
                    } else {
                        app
                    }
                },
            )
        }
    }

    fun trimSelectedBackgroundApps() {
        val selected = _uiState.value.backgroundApps.filter { it.isSelected }
        if (selected.isEmpty()) {
            _toastEvents.tryEmit("Select at least one background app to trim")
            return
        }
        viewModelScope.launch {
            val before = withContext(Dispatchers.IO) {
                telemetry.readRamStats(_uiState.value.ramStats.history)
            }
            val count = withContext(Dispatchers.IO) {
                optimizer.trimBackgroundProcesses(selected.map { it.packageName })
            }
            delay(250)
            val after = withContext(Dispatchers.IO) {
                telemetry.readRamStats(before.history)
            }
            val freed = (after.availMb - before.availMb).coerceAtLeast(0L)
            _uiState.update { state ->
                state.copy(
                    ramStats = after,
                    backgroundApps = state.backgroundApps.map { app ->
                        if (app.isSelected) app.copy(wasTrimmed = true) else app
                    },
                )
            }
            val note = if (freed > 0) {
                "Trimmed $count cached app(s) • +$freed MB free"
            } else {
                "Requested background trim for $count app(s)"
            }
            _toastEvents.tryEmit(note)
        }
    }

    fun launchGame(game: InstalledGameInfo) {
        if (game.isInstalled) {
            val launched = optimizer.launchApp(game.packageName)
            if (!launched) {
                _toastEvents.tryEmit("Unable to launch ${game.displayName}")
            }
        } else {
            optimizer.openPlayStoreForGame(game.packageName)
        }
    }

    fun launchPreferredFreeFire() {
        val games = _uiState.value.installedGames
        val installed = games.firstOrNull { it.isInstalled }
        if (installed != null) {
            launchGame(installed)
        } else {
            val ffMax = games.firstOrNull() ?: InstalledGameInfo(
                packageName = "com.dts.freefiremax",
                displayName = "Free Fire MAX",
                versionName = null,
                isInstalled = false,
            )
            optimizer.openPlayStoreForGame(ffMax.packageName)
        }
    }

    fun unlockSymbolicKey(keyInput: String) {
        val cleanKey = keyInput.trim().ifBlank { "V40E-PRO-KEY" }
        viewModelScope.launch {
            prefsRepo.setSymbolicKeyState(unlocked = true, label = cleanKey)
            _toastEvents.tryEmit("Symbolic Key unlocked ($cleanKey)")
        }
    }

    fun lockSymbolicKey() {
        viewModelScope.launch {
            prefsRepo.setSymbolicKeyState(
                unlocked = false,
                label = _uiState.value.symbolicKeyLabel,
            )
            _toastEvents.tryEmit("Symbolic Key locked")
        }
    }

    fun openUsageAccessSettings() = optimizer.openUsageAccessSettings()
    fun openDndAccessSettings() = optimizer.openDndAccessSettings()
    fun openDisplaySettings() = optimizer.openDisplaySettings()
    fun openBatterySaverSettings() = optimizer.openBatterySaverSettings()
    fun openAppDetails(packageName: String) = optimizer.openAppDetailsSettings(packageName)

    override fun onCleared() {
        super.onCleared()
        optimizer.releaseSessionLocks()
    }

    private data class TelemetrySnapshot(
        val ram: RamStats,
        val cpu: CpuStats,
        val battery: BatteryStats,
        val transport: String,
        val detail: String,
        val perms: PermissionStatus,
    )

    private data class StaticLoadResult(
        val games: List<InstalledGameInfo>,
        val display: DisplayCapabilityInfo,
        val perms: PermissionStatus,
        val apps: List<BackgroundAppItem>,
    )
}
