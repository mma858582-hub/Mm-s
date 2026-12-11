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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiLock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FpsOption
import com.example.data.PerformanceMode
import com.example.data.SmoothGameplaySettings
import com.example.ui.BoosterUiState
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberThermal
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ScarletCore
import com.example.ui.theme.SteelGray
import com.example.ui.theme.TacticalWhite
import kotlin.math.roundToInt

@Composable
fun FpsAndModeScreen(
    uiState: BoosterUiState,
    onSelectFps: (Int) -> Unit,
    onSelectMode: (PerformanceMode) -> Unit,
    onUpdateSmoothSettings: (SmoothGameplaySettings) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenDndAccessSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val display = uiState.displayCapabilities
    val hasFfInstalled = uiState.installedGames.any { it.isInstalled }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            HudCard(
                isHighlighted = true,
                accentColor = CrimsonNeon,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "120 FPS HARDWARE VERIFIER",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberGlow,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val maxHzInt = if (display.maxHardwareRefreshRateHz.isFinite()) {
                            display.maxHardwareRefreshRateHz.roundToInt()
                        } else {
                            60
                        }
                        Text(
                            text = "Panel Max: $maxHzInt Hz • Live: ${uiState.liveRenderedFps} FPS",
                            style = MaterialTheme.typography.titleLarge,
                            color = TacticalWhite,
                        )
                    }
                    StatusBadge(
                        text = if (hasFfInstalled) "FF DETECTED" else "FF NOT FOUND",
                        color = if (hasFfInstalled) CyberEmerald else AmberThermal,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "FPS targets up to 120 FPS are enabled strictly where supported by your display hardware (`Display.supportedModes`). Game files are never modified.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray,
                )

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onOpenDisplaySettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_display_settings_button"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DisplaySettings,
                        contentDescription = null,
                        tint = EmberGlow,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "OPEN SYSTEM REFRESH RATE SETTINGS",
                        style = MaterialTheme.typography.labelMedium,
                        color = TacticalWhite,
                    )
                }
            }
        }

        item {
            Text(
                text = "SELECT SUPPORTED FPS TARGET",
                style = MaterialTheme.typography.labelMedium,
                color = SteelGray,
            )
        }

        items(display.fpsOptions, key = { it.targetFps }) { option ->
            FpsOptionCard(
                option = option,
                isSelected = uiState.selectedFpsTarget == option.targetFps && option.isHardwareSupported,
                onClick = { onSelectFps(option.targetFps) },
            )
        }

        item {
            Text(
                text = "GAMING PERFORMANCE MODE",
                style = MaterialTheme.typography.labelMedium,
                color = SteelGray,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        items(PerformanceMode.entries, key = { it.name }) { mode ->
            val selected = uiState.performanceMode == mode
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) CrimsonDim.copy(alpha = 0.45f) else CarbonElevated,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) CrimsonNeon else CarbonBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectMode(mode) }
                    .testTag("mode_card_${mode.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = if (selected) CrimsonNeon else SteelGray,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalWhite,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadge(
                                text = mode.tag,
                                color = if (selected) CrimsonNeon else SteelGray,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mode.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelGray,
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected mode",
                            tint = CrimsonNeon,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "SMOOTH GAMEPLAY OPTIMIZATION",
                style = MaterialTheme.typography.labelMedium,
                color = SteelGray,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        item {
            val smooth = uiState.smoothSettings
            HudCard {
                SmoothToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Keep Screen Awake",
                    subtitle = "Applies FLAG_KEEP_SCREEN_ON during telemetry & prep",
                    checked = smooth.keepScreenAwake,
                    onCheckedChange = {
                        onUpdateSmoothSettings(smooth.copy(keepScreenAwake = it))
                    },
                    testTag = "toggle_keep_awake",
                )

                Spacer(modifier = Modifier.height(10.dp))

                SmoothToggleRow(
                    icon = Icons.Rounded.WifiLock,
                    title = "Wi-Fi Low-Latency Lock",
                    subtitle = "Acquires Android WIFI_MODE_FULL_LOW_LATENCY during boost",
                    checked = smooth.wifiLowLatencyLock,
                    onCheckedChange = {
                        onUpdateSmoothSettings(smooth.copy(wifiLowLatencyLock = it))
                    },
                    testTag = "toggle_wifi_lock",
                )

                Spacer(modifier = Modifier.height(10.dp))

                SmoothToggleRow(
                    icon = Icons.Rounded.Tune,
                    title = "Auto-Trim Background Apps",
                    subtitle = "Trims selected cached background apps on One-Tap Boost",
                    checked = smooth.autoTrimOnBoost,
                    onCheckedChange = {
                        onUpdateSmoothSettings(smooth.copy(autoTrimOnBoost = it))
                    },
                    testTag = "toggle_auto_trim",
                )

                Spacer(modifier = Modifier.height(10.dp))

                SmoothToggleRow(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "DND Gaming Focus",
                    subtitle = if (uiState.permissions.dndAccessGranted) {
                        "Permission granted • Silences interruptions while Boost Active"
                    } else {
                        "Requires Notification Policy permission to toggle DND"
                    },
                    checked = smooth.enableDndDuringBoost,
                    onCheckedChange = {
                        onUpdateSmoothSettings(smooth.copy(enableDndDuringBoost = it))
                    },
                    testTag = "toggle_dnd_focus",
                )

                if (!uiState.permissions.dndAccessGranted) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onOpenDndAccessSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grant_dnd_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScarletCore,
                            contentColor = TacticalWhite,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ENABLE DND ACCESS PERMISSION",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FpsOptionCard(
    option: FpsOption,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val enabled = option.isHardwareSupported
    val borderColor = when {
        isSelected -> CyberEmerald
        enabled -> CarbonBorder
        else -> CarbonBorder.copy(alpha = 0.5f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) CyberEmerald.copy(alpha = 0.12f) else CarbonElevated,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag("fps_option_${option.targetFps}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${option.targetFps} FPS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (enabled) TacticalWhite else MutedSlate,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    StatusBadge(
                        text = option.statusBadge,
                        color = when {
                            !enabled -> MutedSlate
                            isSelected -> CyberEmerald
                            else -> CrimsonNeon
                        },
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = option.detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) SteelGray else MutedSlate,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = if (enabled) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                contentDescription = if (enabled) "Supported" else "Unsupported on panel",
                tint = when {
                    !enabled -> MutedSlate
                    isSelected -> CyberEmerald
                    else -> CarbonBorder
                },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SmoothToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) CrimsonNeon else SteelGray,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TacticalWhite,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray,
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = TacticalWhite,
                checkedTrackColor = CrimsonNeon,
                uncheckedThumbColor = SteelGray,
                uncheckedTrackColor = CarbonElevated,
                uncheckedBorderColor = CarbonBorder,
            ),
        )
    }
}
