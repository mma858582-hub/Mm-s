package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BoostPhase
import com.example.data.InstalledGameInfo
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CrimsonNeon
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.EmberGlow
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ScarletCore
import com.example.ui.theme.SteelGray
import com.example.ui.theme.TacticalWhite

@Composable
fun CyberGridBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, ObsidianDeep, ObsidianVoid),
                ),
            )
            .drawBehind {
                // Top crimson ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CrimsonNeon.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                )
                // Subtle cyber tactical grid
                val step = 42.dp.toPx()
                val gridColor = Color.White.copy(alpha = 0.025f)
                var x = 0f
                while (x < size.width) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += step
                }
                var y = 0f
                while (y < size.height) {
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += step
                }
            },
    ) {
        content()
    }
}

@Composable
fun HudCard(
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    accentColor: Color = CrimsonNeon,
    content: @Composable ColumnScope.() -> Unit,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isHighlighted) accentColor.copy(alpha = 0.8f) else CarbonBorder,
        animationSpec = tween(250),
        label = "card_border",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface.copy(alpha = 0.94f),
        border = BorderStroke(if (isHighlighted) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun BoostReactorButton(
    boostPhase: BoostPhase,
    progress: Float,
    statusText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val infiniteTransition = rememberInfiniteTransition(label = "reactor")
    val outerRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (boostPhase) {
                    BoostPhase.SCANNING, BoostPhase.OPTIMIZING -> 1600
                    BoostPhase.ACTIVE -> 6000
                    BoostPhase.IDLE -> 12000
                },
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "outer_rot",
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = 220f),
        label = "progress_arc",
    )

    val coreColor by animateColorAsState(
        targetValue = when (boostPhase) {
            BoostPhase.ACTIVE -> CyberEmerald
            BoostPhase.SCANNING, BoostPhase.OPTIMIZING -> EmberGlow
            BoostPhase.IDLE -> CrimsonNeon
        },
        animationSpec = tween(300),
        label = "core_color",
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(214.dp)
                .testTag("boost_now_button")
                .clip(CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                },
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f

                // Outer neon aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            coreColor.copy(alpha = 0.32f),
                            coreColor.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius * pulseScale,
                    ),
                    radius = radius,
                    center = center,
                )

                // Rotating tactical dashed ring
                rotate(degrees = outerRotation, pivot = center) {
                    drawCircle(
                        color = coreColor.copy(alpha = 0.65f),
                        radius = radius * 0.88f,
                        center = center,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f), 0f),
                            cap = StrokeCap.Round,
                        ),
                    )
                }

                // Track ring
                drawCircle(
                    color = CarbonBorder,
                    radius = radius * 0.78f,
                    center = center,
                    style = Stroke(width = 7.dp.toPx()),
                )

                // Progress / Active sweep arc
                val sweep = when (boostPhase) {
                    BoostPhase.IDLE -> 360f
                    BoostPhase.ACTIVE -> 360f
                    else -> (animatedProgress * 360f).coerceIn(20f, 360f)
                }
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            coreColor.copy(alpha = if (boostPhase == BoostPhase.IDLE) 0.25f else 0.9f),
                            coreColor,
                            EmberGlow,
                            coreColor.copy(alpha = if (boostPhase == BoostPhase.IDLE) 0.25f else 0.9f),
                        ),
                        center = center,
                    ),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.78f, center.y - radius * 0.78f),
                    size = Size(radius * 1.56f, radius * 1.56f),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                )

                // Inner core disc
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            if (boostPhase == BoostPhase.ACTIVE) {
                                Color(0xFF0A2A1B)
                            } else {
                                CrimsonDim
                            },
                            CarbonSurface,
                        ),
                        center = center,
                        radius = radius * 0.68f,
                    ),
                    radius = radius * 0.68f,
                    center = center,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = when (boostPhase) {
                        BoostPhase.ACTIVE -> Icons.Rounded.CheckCircle
                        else -> Icons.Rounded.Bolt
                    },
                    contentDescription = "Boost reactor icon",
                    tint = coreColor,
                    modifier = Modifier.size(34.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = when (boostPhase) {
                        BoostPhase.IDLE -> "BOOST NOW"
                        BoostPhase.SCANNING -> "SCANNING"
                        BoostPhase.OPTIMIZING -> "BOOSTING"
                        BoostPhase.ACTIVE -> "ACTIVE"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 19.sp,
                        letterSpacing = 1.6.sp,
                    ),
                    color = TacticalWhite,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when (boostPhase) {
                        BoostPhase.IDLE -> "ONE-TAP PREP"
                        BoostPhase.ACTIVE -> "TAP TO RELEASE"
                        else -> "${(animatedProgress * 100).toInt()}%"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = coreColor,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        StatusBadge(text = statusText, color = coreColor)
    }
}

@Composable
fun TelemetryGaugeRing(
    progress: Float,
    color: Color,
    centerLabel: String,
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
) {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(
        targetValue = safeProgress,
        animationSpec = tween(450),
        label = "gauge_ring",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 5.dp.toPx()
            drawArc(
                color = CarbonBorder,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = animated * 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(
            text = centerLabel,
            style = MaterialTheme.typography.labelMedium,
            color = TacticalWhite,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun TelemetrySparkline(
    values: List<Float>,
    color: Color,
    minValue: Float = 0f,
    maxValue: Float = 100f,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp),
    ) {
        if (values.size < 2) {
            drawLine(
                color = color.copy(alpha = 0.35f),
                start = Offset(0f, size.height * 0.6f),
                end = Offset(size.width, size.height * 0.6f),
                strokeWidth = 2.dp.toPx(),
            )
            return@Canvas
        }

        val range = (maxValue - minValue).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()

        values.forEachIndexed { index, rawValue ->
            val raw = if (rawValue.isFinite()) rawValue else minValue
            val x = index * stepX
            val normalized = ((raw - minValue) / range).takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
            val y = size.height - (normalized * (size.height - 6f)) - 3f
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(color.copy(alpha = 0.32f), Color.Transparent),
            ),
        )
        drawPath(
            path = linePath,
            color = color,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun FreeFireLaunchBar(
    installedGames: List<InstalledGameInfo>,
    onLaunchPreferred: () -> Unit,
    onLaunchSpecific: (InstalledGameInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ffMax = installedGames.firstOrNull { it.packageName == "com.dts.freefiremax" }
    val ffStandard = installedGames.firstOrNull { it.packageName == "com.dts.freefireth" }
    val primaryGame = when {
        ffMax?.isInstalled == true -> ffMax
        ffStandard?.isInstalled == true -> ffStandard
        else -> ffMax
    }
    val anyInstalled = installedGames.any { it.isInstalled }

    HudCard(
        modifier = modifier,
        isHighlighted = anyInstalled,
        accentColor = CrimsonNeon,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GAME LAUNCHER",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmberGlow,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = primaryGame?.displayName ?: "Free Fire MAX",
                    style = MaterialTheme.typography.titleLarge,
                    color = TacticalWhite,
                )
                Text(
                    text = when {
                        primaryGame?.isInstalled == true ->
                            "Installed • v${primaryGame.versionName ?: "Ready"}"
                        else -> "Not detected on device • Tap to open Play Store"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            StatusBadge(
                text = if (anyInstalled) "READY" else "STORE",
                color = if (anyInstalled) CyberEmerald else SteelGray,
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onLaunchPreferred,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("launch_free_fire_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ScarletCore,
                contentColor = TacticalWhite,
            ),
        ) {
            Icon(
                imageVector = if (anyInstalled) Icons.Rounded.RocketLaunch else Icons.Rounded.PlayArrow,
                contentDescription = "Launch Free Fire",
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    ffMax?.isInstalled == true -> "LAUNCH FREE FIRE MAX"
                    ffStandard?.isInstalled == true -> "LAUNCH FREE FIRE"
                    else -> "GET FREE FIRE MAX"
                },
                style = MaterialTheme.typography.labelLarge,
            )
        }

        if (ffMax?.isInstalled == true && ffStandard?.isInstalled == true) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onLaunchSpecific(ffStandard) },
                    color = CarbonElevated,
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Text(
                        text = "Open Free Fire (Standard)",
                        style = MaterialTheme.typography.labelMedium,
                        color = SteelGray,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun SymbolicKeyChip(
    isUnlocked: Boolean,
    keyLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (isUnlocked) CyberEmerald else EmberGlow
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .testTag("symbolic_key_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.VpnKey,
                contentDescription = if (isUnlocked) "Symbolic key unlocked" else "Unlock symbolic key",
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = if (isUnlocked) keyLabel.take(12) else "KEY UNLOCK",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SymbolicKeyUnlockDialog(
    isUnlocked: Boolean,
    currentKeyLabel: String,
    usageAccessGranted: Boolean,
    dndAccessGranted: Boolean,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenDndAccess: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    var keyInput by remember(currentKeyLabel) { mutableStateOf(currentKeyLabel) }
    val presets = listOf("V40E-PRO-KEY", "FFMAX-TURBO", "RED-REACTOR")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        titleContentColor = TacticalWhite,
        textContentColor = SteelGray,
        icon = {
            Icon(
                imageVector = if (isUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.VpnKey,
                contentDescription = null,
                tint = if (isUnlocked) CyberEmerald else CrimsonNeon,
                modifier = Modifier.size(32.dp),
            )
        },
        title = {
            Text(
                text = if (isUnlocked) "SYMBOLIC KEY UNLOCKED" else "SYMBOLIC KEY UNLOCK",
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isUnlocked) {
                        "Pro Tactical Key \"$currentKeyLabel\" is active. You can update the symbolic key or lock it below."
                    } else {
                        "Enter or tap a symbolic key to unlock your personalized Pro Tactical Key badge and quick OS permission unlocks."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SteelGray,
                )

                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it.take(24) },
                    singleLine = true,
                    label = { Text("Symbolic Key") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.VpnKey,
                            contentDescription = null,
                            tint = CrimsonNeon,
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonNeon,
                        unfocusedBorderColor = CarbonBorder,
                        focusedTextColor = TacticalWhite,
                        unfocusedTextColor = TacticalWhite,
                        focusedLabelColor = EmberGlow,
                        unfocusedLabelColor = SteelGray,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("symbolic_key_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    presets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CarbonElevated,
                            border = BorderStroke(1.dp, CarbonBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { keyInput = preset },
                        ) {
                            Text(
                                text = preset.substringBefore("-"),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmberGlow,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }

                Text(
                    text = "SYSTEM ACCESS UNLOCKS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SteelGray,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onOpenUsageAccess,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (usageAccessGranted) CyberEmerald else CarbonBorder,
                        ),
                    ) {
                        Text(
                            text = if (usageAccessGranted) "Usage OK" else "Usage Access",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (usageAccessGranted) CyberEmerald else TacticalWhite,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenDndAccess,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(
                            1.dp,
                            if (dndAccessGranted) CyberEmerald else CarbonBorder,
                        ),
                    ) {
                        Text(
                            text = if (dndAccessGranted) "DND OK" else "DND Access",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (dndAccessGranted) CyberEmerald else TacticalWhite,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenDisplaySettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CarbonBorder),
                ) {
                    Text(
                        text = "DISPLAY 120 HZ SETTINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = TacticalWhite,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onUnlock(keyInput)
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_symbolic_unlock_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ScarletCore,
                    contentColor = TacticalWhite,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockOpen,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isUnlocked) "UPDATE KEY" else "UNLOCK",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (isUnlocked) {
                    TextButton(
                        onClick = {
                            onLock()
                            onDismiss()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = SteelGray,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("LOCK", color = SteelGray)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = SteelGray)
                }
            }
        },
    )
}
