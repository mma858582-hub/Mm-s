package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BoostPhase
import com.example.data.InstalledGameInfo
import com.example.data.ThermalState
import com.example.ui.BoosterUiState
import com.example.ui.components.BoostReactorButton
import com.example.ui.components.FreeFireLaunchBar
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.SymbolicKeyChip
import com.example.ui.components.TelemetryGaugeRing
import com.example.ui.components.TelemetrySparkline
import com.example.ui.theme.AmberThermal
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SteelGray
import com.example.ui.theme.TacticalWhite
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HudDashboardScreen(
    uiState: BoosterUiState,
    onBoostNow: () -> Unit,
    onLaunchPreferred: () -> Unit,
    onLaunchSpecific: (InstalledGameInfo) -> Unit,
    onOpenFpsTab: () -> Unit,
    onOpenPingTab: () -> Unit,
    onOpenBatterySaverSettings: () -> Unit,
    onOpenSymbolicKey: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HeroCockpitHeader(
                uiState = uiState,
                onOpenFpsTab = onOpenFpsTab,
                onOpenSymbolicKey = onOpenSymbolicKey,
            )
        }

        item {
            HudCard(
                isHighlighted = uiState.boostPhase == BoostPhase.ACTIVE,
                accentColor = if (uiState.boostPhase == BoostPhase.ACTIVE) CyberEmerald else CrimsonNeon,
            ) {
                BoostReactorButton(
                    boostPhase = uiState.boostPhase,
                    progress = uiState.boostProgress,
                    statusText = uiState.boostStatusText,
                    onClick = onBoostNow,
                )

                AnimatedVisibility(visible = uiState.lastBoostSummary != null) {
                    val summary = uiState.lastBoostSummary
                    if (summary != null) {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CarbonElevated,
                                border = BorderStroke(1.dp, CarbonBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "LAST BOOST TELEMETRY",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = EmberGlow,
                                        )
                                        Text(
                                            text = "${summary.appliedRefreshRateHz.safeRound()} Hz • ${summary.performanceMode.tag}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CyberEmerald,
                                        )
                                    }
                                    summary.actionsTaken.forEach { action ->
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = CyberEmerald,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = action,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TacticalWhite,
                                            )
                                        }
                                    }
                                    if (summary.ramReclaimedMb > 0) {
                                        Text(
                                            text = "Available RAM delta: +${summary.ramReclaimedMb} MB",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CyberEmerald,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.batteryStats.isPowerSaveMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberThermal.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberThermal.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenBatterySaverSettings() },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Battery saver warning",
                            tint = AmberThermal,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "BATTERY SAVER IS ON",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberThermal,
                            )
                            Text(
                                text = "Android throttles CPU & caps 60Hz while Battery Saver is active. Tap to adjust.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TacticalWhite,
                            )
                        }
                    }
                }
            }
        }

        item {
            FreeFireLaunchBar(
                installedGames = uiState.installedGames,
                onLaunchPreferred = onLaunchPreferred,
                onLaunchSpecific = onLaunchSpecific,
            )
        }

        item {
            Text(
                text = "LIVE SYSTEM MONITORS",
                style = MaterialTheme.typography.labelMedium,
                color = SteelGray,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RamMonitorTile(
                    uiState = uiState,
                    modifier = Modifier.weight(1f),
                )
                CpuMonitorTile(
                    uiState = uiState,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PingMonitorTile(
                    uiState = uiState,
                    onClick = onOpenPingTab,
                    modifier = Modifier.weight(1f),
                )
                BatteryTempTile(
                    uiState = uiState,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun HeroCockpitHeader(
    uiState: BoosterUiState,
    onOpenFpsTab: () -> Unit,
    onOpenSymbolicKey: () -> Unit,
) {
    val display = uiState.displayCapabilities
    val deviceTitle = if (display.isVivoV40e5G) {
        "VIVO V40e 5G • CALIBRATED"
    } else if (display.manufacturer.isNotBlank()) {
        "${display.manufacturer.uppercase(Locale.US)} ${display.model} • TARGET: VIVO V40e 5G"
    } else {
        "TARGET PROFILE: VIVO V40e 5G"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CarbonSurface,
        border = BorderStroke(1.dp, CrimsonNeon.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(146.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_banner_1796901815835),
                contentDescription = "Futuristic red and black gaming cockpit",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.94f),
                                ObsidianVoid.copy(alpha = 0.72f),
                                ObsidianVoid.copy(alpha = 0.45f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusBadge(
                        text = deviceTitle,
                        color = if (display.isVivoV40e5G) CyberEmerald else EmberGlow,
                    )
                    StatusBadge(
                        text = "${uiState.liveRenderedFps} FPS LIVE",
                        color = CyanTelemetry,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenFpsTab() }
                            .testTag("live_fps_badge"),
                    )
                }

                Column {
                    Text(
                        text = "FF MAX BOOSTER",
                        style = MaterialTheme.typography.displayMedium,
                        color = TacticalWhite,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusBadge(
                            text = "MODE: ${uiState.performanceMode.tag}",
                            color = CrimsonNeon,
                        )
                        StatusBadge(
                            text = "${display.maxHardwareRefreshRateHz.safeRound(60)} HZ MAX",
                            color = if (display.maxHardwareRefreshRateHz >= 119f) {
                                CyberEmerald
                            } else {
                                SteelGray
                            },
                        )
                        SymbolicKeyChip(
                            isUnlocked = uiState.isSymbolicKeyUnlocked,
                            keyLabel = uiState.symbolicKeyLabel,
                            onClick = onOpenSymbolicKey,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RamMonitorTile(
    uiState: BoosterUiState,
    modifier: Modifier = Modifier,
) {
    val ram = uiState.ramStats
    val pct = ram.usagePercent.takeIf { it.isFinite() }?.coerceIn(0f, 100f) ?: 0f
    val accent = when {
        pct >= 85f -> DangerRed
        pct >= 70f -> AmberThermal
        else -> CrimsonNeon
    }

    HudCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Memory,
                    contentDescription = "RAM monitor",
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "RAM",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelGray,
                )
            }
            TelemetryGaugeRing(
                progress = pct / 100f,
                color = accent,
                centerLabel = "${pct.safeRound()}%",
                size = 44.dp,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = String.format(Locale.US, "%.1f / %.1f GB", ram.usedGb, ram.totalGb),
            style = MaterialTheme.typography.titleMedium,
            color = TacticalWhite,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "${ram.availMb} MB free",
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray,
        )
        Spacer(modifier = Modifier.height(6.dp))
        TelemetrySparkline(
            values = ram.history,
            color = accent,
        )
    }
}

@Composable
private fun CpuMonitorTile(
    uiState: BoosterUiState,
    modifier: Modifier = Modifier,
) {
    val cpu = uiState.cpuStats
    val pct = cpu.loadPercent.takeIf { it.isFinite() }?.coerceIn(0f, 100f) ?: 0f
    val accent = when (cpu.thermalState) {
        ThermalState.SEVERE, ThermalState.CRITICAL -> DangerRed
        ThermalState.MODERATE -> AmberThermal
        else -> EmberGlow
    }

    HudCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = "CPU monitor",
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "CPU",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelGray,
                )
            }
            TelemetryGaugeRing(
                progress = pct / 100f,
                color = accent,
                centerLabel = "${pct.safeRound()}%",
                size = 44.dp,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "${cpu.coreCount} Cores • ${cpu.thermalState.label}",
            style = MaterialTheme.typography.titleMedium,
            color = TacticalWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = cpu.sourceLabel,
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(6.dp))
        TelemetrySparkline(
            values = cpu.history,
            color = accent,
        )
    }
}

@Composable
private fun PingMonitorTile(
    uiState: BoosterUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val net = uiState.networkPingStats
    val pingColor = when {
        net.pingMs == null -> SteelGray
        net.pingMs <= 55 -> CyberEmerald
        net.pingMs <= 110 -> AmberThermal
        else -> DangerRed
    }

    HudCard(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("hud_ping_tile"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NetworkPing,
                    contentDescription = "Network ping monitor",
                    tint = pingColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "PING",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelGray,
                )
            }
            StatusBadge(text = net.transportType, color = pingColor)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (net.pingMs != null) "${net.pingMs} ms" else "— ms",
            style = MaterialTheme.typography.displayMedium,
            color = pingColor,
        )
        Text(
            text = if (net.jitterMs != null) {
                "Jitter ${net.jitterMs}ms • Loss ${net.packetLossPercent}%"
            } else {
                net.lastError ?: "Measuring latency…"
            },
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun BatteryTempTile(
    uiState: BoosterUiState,
    modifier: Modifier = Modifier,
) {
    val bat = uiState.batteryStats
    val tempColor = when {
        bat.temperatureC >= 43f -> DangerRed
        bat.temperatureC >= 38f -> AmberThermal
        else -> CyberEmerald
    }

    HudCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Thermostat,
                    contentDescription = "Battery and temperature monitor",
                    tint = tempColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "TEMP / BAT",
                    style = MaterialTheme.typography.labelMedium,
                    color = SteelGray,
                )
            }
            Icon(
                imageVector = Icons.Rounded.BatteryChargingFull,
                contentDescription = null,
                tint = if (bat.isCharging) CyberEmerald else SteelGray,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = String.format(Locale.US, "%.1f°C", bat.temperatureC),
            style = MaterialTheme.typography.displayMedium,
            color = tempColor,
        )
        Text(
            text = "${bat.levelPercent}% • ${bat.chargeSource}",
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Float.safeRound(fallback: Int = 0): Int =
    if (isFinite()) roundToInt() else fallback
