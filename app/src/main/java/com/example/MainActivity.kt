package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.os.SystemClock
import android.view.Choreographer
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.BoosterViewModel
import com.example.ui.components.CyberGridBackground
import com.example.ui.components.SymbolicKeyUnlockDialog
import com.example.ui.screens.BackgroundAppsScreen
import com.example.ui.screens.FpsAndModeScreen
import com.example.ui.screens.HudDashboardScreen
import com.example.ui.screens.NetworkAndSystemScreen
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.FFMaxBoosterTheme
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SteelGray
import com.example.ui.theme.TacticalWhite
import kotlinx.coroutines.flow.collectLatest

enum class BoosterTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    HUD("HUD", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_hud"),
    FPS("120 FPS", Icons.Rounded.Speed, Icons.Outlined.Speed, "nav_fps"),
    APPS("APPS", Icons.Rounded.Apps, Icons.Outlined.Apps, "nav_apps"),
    NETWORK("PING", Icons.Rounded.NetworkCheck, Icons.Outlined.NetworkCheck, "nav_network"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            FFMaxBoosterTheme {
                FFMaxBoosterApp()
            }
        }
    }
}

@Composable
fun FFMaxBoosterApp(
    viewModel: BoosterViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(BoosterTab.HUD) }
    var showSymbolicKeyDialog by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(Unit) {
        var active = true
        val choreographer = runCatching { Choreographer.getInstance() }.getOrNull()
        var frameCount = 0
        var windowStartMs = SystemClock.elapsedRealtime()

        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                if (!active) return
                frameCount++
                val now = SystemClock.elapsedRealtime()
                val elapsed = now - windowStartMs
                if (elapsed >= 1000L) {
                    val fps = ((frameCount * 1000f) / elapsed).toInt().coerceIn(1, 240)
                    viewModel.updateLiveRenderedFps(fps)
                    frameCount = 0
                    windowStartMs = now
                }
                choreographer?.postFrameCallback(this)
            }
        }
        choreographer?.postFrameCallback(callback)
        onDispose {
            active = false
            choreographer?.removeFrameCallback(callback)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshStaticAndPermissions()
                viewModel.applyWindowPreferences(
                    activity,
                    uiState.selectedFpsTarget,
                    uiState.smoothSettings.keepScreenAwake,
                )
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collectLatest { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    if (currentTab != BoosterTab.HUD) {
        BackHandler { currentTab = BoosterTab.HUD }
    }

    CyberGridBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = ObsidianDeep.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                        ) {
                            BoosterTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CrimsonNeon,
                                        selectedTextColor = TacticalWhite,
                                        indicatorColor = CrimsonDim,
                                        unselectedIconColor = SteelGray,
                                        unselectedTextColor = SteelGray,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = ObsidianDeep.copy(alpha = 0.96f),
                        ) {
                            BoosterTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    modifier = Modifier.testTag(tab.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CrimsonNeon,
                                        selectedTextColor = TacticalWhite,
                                        indicatorColor = CrimsonDim,
                                        unselectedIconColor = SteelGray,
                                        unselectedTextColor = SteelGray,
                                    ),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Crossfade(
                            targetState = currentTab,
                            animationSpec = tween(220),
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize(),
                            label = "tab_crossfade",
                        ) { tab ->
                            when (tab) {
                                BoosterTab.HUD -> HudDashboardScreen(
                                    uiState = uiState,
                                    onBoostNow = { viewModel.runOneTapBoost(activity) },
                                    onLaunchPreferred = { viewModel.launchPreferredFreeFire() },
                                    onLaunchSpecific = { game -> viewModel.launchGame(game) },
                                    onOpenFpsTab = { currentTab = BoosterTab.FPS },
                                    onOpenPingTab = { currentTab = BoosterTab.NETWORK },
                                    onOpenBatterySaverSettings = { viewModel.openBatterySaverSettings() },
                                    onOpenSymbolicKey = { showSymbolicKeyDialog = true },
                                )
                                BoosterTab.FPS -> FpsAndModeScreen(
                                    uiState = uiState,
                                    onSelectFps = { fps -> viewModel.selectFpsTarget(fps, activity) },
                                    onSelectMode = { mode -> viewModel.selectPerformanceMode(mode, activity) },
                                    onUpdateSmoothSettings = { s -> viewModel.updateSmoothSettings(s, activity) },
                                    onOpenDisplaySettings = { viewModel.openDisplaySettings() },
                                    onOpenDndAccessSettings = { viewModel.openDndAccessSettings() },
                                )
                                BoosterTab.APPS -> BackgroundAppsScreen(
                                    uiState = uiState,
                                    onGrantUsageAccess = { viewModel.openUsageAccessSettings() },
                                    onRefreshApps = { viewModel.refreshBackgroundApps() },
                                    onToggleSelectApp = { pkg -> viewModel.toggleAppSelection(pkg) },
                                    onTrimSelectedApps = { viewModel.trimSelectedBackgroundApps() },
                                    onOpenAppDetails = { pkg -> viewModel.openAppDetails(pkg) },
                                )
                                BoosterTab.NETWORK -> NetworkAndSystemScreen(
                                    uiState = uiState,
                                    onSelectEndpoint = { ep -> viewModel.selectPingEndpoint(ep) },
                                    onRunPingTest = { viewModel.runPingDiagnostic() },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSymbolicKeyDialog) {
        SymbolicKeyUnlockDialog(
            isUnlocked = uiState.isSymbolicKeyUnlocked,
            currentKeyLabel = uiState.symbolicKeyLabel,
            usageAccessGranted = uiState.permissions.usageAccessGranted,
            dndAccessGranted = uiState.permissions.dndAccessGranted,
            onUnlock = { key -> viewModel.unlockSymbolicKey(key) },
            onLock = { viewModel.lockSymbolicKey() },
            onOpenUsageAccess = { viewModel.openUsageAccessSettings() },
            onOpenDndAccess = { viewModel.openDndAccessSettings() },
            onOpenDisplaySettings = { viewModel.openDisplaySettings() },
            onDismiss = { showSymbolicKeyDialog = false },
        )
    }
}
