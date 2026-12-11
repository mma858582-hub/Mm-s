package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.NetworkPingStats
import com.example.data.PingEndpoint
import com.example.ui.BoosterUiState
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.TelemetrySparkline
import com.example.ui.theme.AmberThermal
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ScarletCore
import com.example.ui.theme.SteelGray
import com.example.ui.theme.TacticalWhite
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun NetworkAndSystemScreen(
    uiState: BoosterUiState,
    onSelectEndpoint: (PingEndpoint) -> Unit,
    onRunPingTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val net = uiState.networkPingStats
    val pingColor = when {
        net.pingMs == null -> SteelGray
        net.pingMs <= 55 -> CyberEmerald
        net.pingMs <= 110 -> AmberThermal
        else -> DangerRed
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HudCard(
                isHighlighted = true,
                accentColor = pingColor,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.NetworkCheck,
                            contentDescription = "Network Ping Monitor",
                            tint = pingColor,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "NETWORK PING MONITOR",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberGlow,
                        )
                    }
                    StatusBadge(text = net.transportType, color = pingColor)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column {
                        Text(
                            text = if (net.pingMs != null) "${net.pingMs} ms" else "— ms",
                            style = MaterialTheme.typography.displayLarge,
                            color = pingColor,
                        )
                        Text(
                            text = net.signalDetail.ifBlank { net.selectedEndpoint.host },
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelGray,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "JITTER: ${net.jitterMs ?: 0} ms",
                            style = MaterialTheme.typography.labelMedium,
                            color = TacticalWhite,
                        )
                        Text(
                            text = "LOSS: ${net.packetLossPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (net.packetLossPercent == 0) CyberEmerald else DangerRed,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                TelemetrySparkline(
                    values = net.history,
                    color = pingColor,
                    minValue = 0f,
                    maxValue = (net.history.maxOrNull() ?: 120f).coerceAtLeast(100f),
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "TEST SERVER REGION",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelGray,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NetworkPingStats.DEFAULT_ENDPOINTS.forEach { endpoint ->
                        val selected = endpoint.host == net.selectedEndpoint.host
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) CrimsonDim else CarbonElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CrimsonNeon else CarbonBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectEndpoint(endpoint) },
                        ) {
                            Text(
                                text = endpoint.label.substringBefore(" /"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) TacticalWhite else SteelGray,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onRunPingTest,
                    enabled = !net.isTesting,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("run_ping_test_button"),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ScarletCore,
                        contentColor = TacticalWhite,
                    ),
                ) {
                    Text(
                        text = if (net.isTesting) "TESTING TCP LATENCY…" else "RUN PING DIAGNOSTIC",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        item {
            val bat = uiState.batteryStats
            HudCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = CyberEmerald,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "BATTERY & THERMAL TELEMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberGlow,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                DetailRow("Charge Level", "${bat.levelPercent}% (${bat.chargeSource})")
                DetailRow(
                    "Battery Temperature",
                    String.format(Locale.US, "%.1f °C", bat.temperatureC),
                )
                DetailRow("Voltage", "${bat.voltageMv} mV")
                DetailRow("Battery Health", bat.healthLabel)
                DetailRow(
                    "Thermal Status",
                    uiState.cpuStats.thermalState.label +
                        (uiState.cpuStats.thermalHeadroom?.let {
                            String.format(Locale.US, " (Headroom %.2f)", it)
                        } ?: ""),
                )
                DetailRow(
                    "OS Power Saver",
                    if (bat.isPowerSaveMode) "ON (Limits Performance)" else "OFF",
                )
            }
        }

        item {
            val cpu = uiState.cpuStats
            HudCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Speed,
                        contentDescription = null,
                        tint = CrimsonNeon,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CPU & CLOCK TELEMETRY",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberGlow,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Source: ${cpu.sourceLabel} • ${cpu.coreCount} Logical Cores",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray,
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (cpu.isPerCoreSysfsReadable) {
                    cpu.currentFreqsMhz.zip(cpu.maxFreqsMhz).forEachIndexed { idx, (cur, max) ->
                        val ratio = (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
                        Column(modifier = Modifier.padding(vertical = 3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Core $idx",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SteelGray,
                                )
                                Text(
                                    text = "$cur / $max MHz",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TacticalWhite,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = CrimsonNeon,
                                trackColor = CarbonBorder,
                            )
                        }
                    }
                } else {
                    val cpuPctInt = if (cpu.loadPercent.isFinite()) cpu.loadPercent.roundToInt() else 0
                    DetailRow("Estimated CPU Pressure", "$cpuPctInt%")
                    Text(
                        text = "Note: Android SELinux blocks direct /sys/devices/system/cpu frequency files on some builds; live thermal headroom & scheduler telemetry are shown instead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelGray,
                    )
                }
            }
        }

        item {
            val disp = uiState.displayCapabilities
            HudCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.PhoneAndroid,
                        contentDescription = null,
                        tint = CyanTelemetry,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "DEVICE & GAME PROFILE",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmberGlow,
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                DetailRow("Hardware", "${disp.manufacturer} ${disp.model}".trim())
                DetailRow("SoC / Platform", disp.socLabel)
                DetailRow("OS Version", disp.androidVersionLabel)
                val maxHzInt = if (disp.maxHardwareRefreshRateHz.isFinite()) {
                    disp.maxHardwareRefreshRateHz.roundToInt()
                } else {
                    60
                }
                DetailRow(
                    "Display Modes",
                    "${disp.supportedModes.size} mode(s), max $maxHzInt Hz",
                )
                DetailRow(
                    "Vivo V40e 5G Profile",
                    if (disp.isVivoV40e5G) "Native Match Active" else "Tuned Compatibility Mode",
                )
                uiState.installedGames.forEach { game ->
                    DetailRow(
                        game.displayName,
                        if (game.isInstalled) "v${game.versionName ?: "Installed"}" else "Not Installed",
                    )
                }
                Row(
                    modifier = Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Memory,
                        contentDescription = null,
                        tint = SteelGray,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Package ID: com.ffmax.booster • Total Boosts: ${uiState.totalBoostsCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SteelGray,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = SteelGray,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TacticalWhite,
        )
    }
}
