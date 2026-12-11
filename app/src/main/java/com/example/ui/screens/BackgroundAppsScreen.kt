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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.BoosterUiState
import com.example.ui.components.HudCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberThermal
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ScarletCore
import com.example.ui.theme.SteelGray
import com.example.ui.theme.TacticalWhite
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackgroundAppsScreen(
    uiState: BoosterUiState,
    onGrantUsageAccess: () -> Unit,
    onRefreshApps: () -> Unit,
    onToggleSelectApp: (String) -> Unit,
    onTrimSelectedApps: () -> Unit,
    onOpenAppDetails: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasPermission = uiState.permissions.usageAccessGranted
    val selectedCount = uiState.backgroundApps.count { it.isSelected }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            HudCard(
                isHighlighted = true,
                accentColor = if (hasPermission) CrimsonNeon else AmberThermal,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BACKGROUND APP MANAGER",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmberGlow,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (hasPermission) {
                                "${uiState.backgroundApps.size} recent apps detected"
                            } else {
                                "Usage Access Permission Required"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = TacticalWhite,
                        )
                    }
                    if (hasPermission) {
                        IconButton(
                            onClick = onRefreshApps,
                            modifier = Modifier.testTag("refresh_apps_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh running apps",
                                tint = CrimsonNeon,
                            )
                        }
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = "Permission required",
                            tint = AmberThermal,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (hasPermission) {
                        "Trim cached background processes with Android's ActivityManager, or tap the info icon on any heavy app to Force Stop it directly in Android Settings."
                    } else {
                        "Android protects user privacy by requiring explicit Usage Access permission before listing recently active background apps."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray,
                )

                Spacer(modifier = Modifier.height(12.dp))
                if (!hasPermission) {
                    Button(
                        onClick = onGrantUsageAccess,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_usage_access_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScarletCore,
                            contentColor = TacticalWhite,
                        ),
                    ) {
                        Text(
                            text = "GRANT USAGE ACCESS",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Button(
                        onClick = onTrimSelectedApps,
                        enabled = selectedCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("trim_apps_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ScarletCore,
                            contentColor = TacticalWhite,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TRIM SELECTED ($selectedCount)",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        if (hasPermission && uiState.backgroundApps.isEmpty()) {
            item {
                HudCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = CyberEmerald,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NO RECENT BACKGROUND APPS",
                            style = MaterialTheme.typography.titleMedium,
                            color = TacticalWhite,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No third-party launcher apps were active in the last 6 hours.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelGray,
                        )
                    }
                }
            }
        }

        items(uiState.backgroundApps, key = { it.packageName }) { app ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CarbonElevated,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (app.wasTrimmed) CyberEmerald.copy(alpha = 0.5f) else CarbonBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleSelectApp(app.packageName) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = app.isSelected,
                        onCheckedChange = { onToggleSelectApp(app.packageName) },
                        colors = CheckboxDefaults.colors(
                            checkedColor = CrimsonNeon,
                            uncheckedColor = SteelGray,
                            checkmarkColor = TacticalWhite,
                        ),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = app.appName,
                                style = MaterialTheme.typography.titleMedium,
                                color = TacticalWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (app.wasTrimmed) {
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusBadge(text = "TRIMMED", color = CyberEmerald)
                            }
                        }
                        Text(
                            text = "Last active ${formatClock(app.lastUsedTimestamp)} • FG ${formatMinutes(app.totalTimeInForegroundMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = SteelGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = { onOpenAppDetails(app.packageName) },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Open App Info to Force Stop",
                            tint = EmberGlow,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun formatClock(timestampMs: Long): String {
    return runCatching {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMs))
    }.getOrDefault("Recently")
}

private fun formatMinutes(durationMs: Long): String {
    val mins = (durationMs / 60_000L).coerceAtLeast(0L)
    return if (mins < 1L) "<1m" else "${mins}m"
}
