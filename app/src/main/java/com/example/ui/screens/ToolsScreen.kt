package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GlazeReferenceData
import com.example.model.StereoTestMode
import com.example.ui.components.GlazeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimer
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.ChargeAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalEmerald
import com.example.viewmodel.GlazeUiState

@Composable
fun ToolsScreen(
    uiState: GlazeUiState,
    onToggleLoudMode: (Boolean) -> Unit,
    onTogglePing: (StereoTestMode) -> Unit,
    onPlayStereoTest: (StereoTestMode) -> Unit,
    onStopAudio: () -> Unit,
    onStartChargeTimer: (Int, String) -> Unit,
    onCancelChargeTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePing = uiState.stereoTestMode in listOf(
        StereoTestMode.PING_LEFT,
        StereoTestMode.PING_RIGHT,
        StereoTestMode.PING_BOTH
    )
    val anyAudioPlaying = uiState.stereoTestMode != StereoTestMode.IDLE

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Finder & Case Tools",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Real stereo chime & smart charging timer",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (anyAudioPlaying) {
                    Button(
                        onClick = onStopAudio,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AlertCoral,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("top_stop_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.cd_stop_audio),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.action_stop))
                    }
                }
            }
        }

        // Radar Find My Earbuds Card
        item {
            GlazeCard(highlighted = activePing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radar,
                            contentDescription = stringResource(R.string.cd_finder_icon),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Find My Earbuds",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    StatusPill(
                        text = when (uiState.stereoTestMode) {
                            StereoTestMode.PING_LEFT -> "PINGING LEFT"
                            StereoTestMode.PING_RIGHT -> "PINGING RIGHT"
                            StereoTestMode.PING_BOTH -> "PINGING BOTH"
                            else -> "READY"
                        },
                        dotColor = if (activePing) AlertCoral else MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    contentAlignment = Alignment.Center
                ) {
                    RadarPulseCanvas(
                        isActive = activePing,
                        color = if (uiState.finderLoudMode && activePing) AlertCoral else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(148.dp)
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when (uiState.stereoTestMode) {
                                StereoTestMode.PING_LEFT -> "L"
                                StereoTestMode.PING_RIGHT -> "R"
                                StereoTestMode.PING_BOTH -> "L + R"
                                else -> "R-7145"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (activePing) "Playing chime..." else "Select earbud",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Channel ping buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChannelPingButton(
                        label = "Left",
                        isActive = uiState.stereoTestMode == StereoTestMode.PING_LEFT,
                        onClick = { onTogglePing(StereoTestMode.PING_LEFT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ping_left_button")
                    )
                    ChannelPingButton(
                        label = "Both",
                        isActive = uiState.stereoTestMode == StereoTestMode.PING_BOTH,
                        onClick = { onTogglePing(StereoTestMode.PING_BOTH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ping_both_button")
                    )
                    ChannelPingButton(
                        label = "Right",
                        isActive = uiState.stereoTestMode == StereoTestMode.PING_RIGHT,
                        onClick = { onTogglePing(StereoTestMode.PING_RIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ping_right_button")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Safety warning + Loud Ping switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(ChargeAmber.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = "Safety warning",
                        tint = ChargeAmber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.finder_safety_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "High-Volume Ping",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Boost chime amplitude when searching across a room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.finderLoudMode,
                        onCheckedChange = onToggleLoudMode,
                        modifier = Modifier.testTag("loud_ping_switch")
                    )
                }
            }
        }

        // 10mm Driver Stereo Channel Check
        item {
            GlazeCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = "Stereo channel check",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "10mm Driver Stereo Check",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Verify Left and Right earbuds produce balanced, clean output.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val leftTesting = uiState.stereoTestMode == StereoTestMode.TEST_LEFT
                    val rightTesting = uiState.stereoTestMode == StereoTestMode.TEST_RIGHT
                    val sweepTesting = uiState.stereoTestMode == StereoTestMode.TEST_SWEEP

                    OutlinedButton(
                        onClick = { onPlayStereoTest(StereoTestMode.TEST_LEFT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_left_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(if (leftTesting) "Stop L" else "Test L")
                    }
                    OutlinedButton(
                        onClick = { onPlayStereoTest(StereoTestMode.TEST_SWEEP) },
                        modifier = Modifier
                            .weight(1.2f)
                            .testTag("test_sweep_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(if (sweepTesting) "Stop" else "L → R Sweep")
                    }
                    OutlinedButton(
                        onClick = { onPlayStereoTest(StereoTestMode.TEST_RIGHT) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_right_button"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        Text(if (rightTesting) "Stop R" else "Test R")
                    }
                }
            }
        }

        // Smart Charging Case Timer
        item {
            val running = uiState.chargeTimerRemainingSec > 0L
            GlazeCard(highlighted = running || uiState.chargeTimerComplete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.chargeTimerComplete) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Smart charging case timer",
                            tint = if (uiState.chargeTimerComplete) SignalEmerald else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Smart Case Charge Timer",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    if (running) {
                        StatusPill(text = "COUNTING", dotColor = ChargeAmber)
                    } else if (uiState.chargeTimerComplete) {
                        StatusPill(text = "COMPLETE", dotColor = SignalEmerald)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Press the button underneath the R-7145 case until the blue LED lights up, then start a matching timer to avoid over-draining.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (running || uiState.chargeTimerComplete) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (uiState.chargeTimerComplete) "00:00"
                                else formatTimer(uiState.chargeTimerRemainingSec),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (uiState.chargeTimerComplete) SignalEmerald else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (uiState.chargeTimerComplete) "${uiState.chargeTimerLabel} finished — ready to unplug!"
                                else uiState.chargeTimerLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCancelChargeTimer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cancel_charge_timer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (uiState.chargeTimerComplete) "Clear Reminder" else "Cancel Timer")
                    }
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onStartChargeTimer(90, "Earbuds Full Charge (1.5h)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_buds_timer_button")
                        ) {
                            Text("Buds • 1.5h")
                        }
                        OutlinedButton(
                            onClick = { onStartChargeTimer(150, "Type-C Case Charge (2.5h)") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("start_case_timer_button")
                        ) {
                            Text("Case • 2.5h")
                        }
                    }
                }
            }
        }

        // Dual-Device Pairing Step Guide
        item {
            SectionHeader(
                title = "Dual-Device Pairing",
                subtitle = "Connect your Phone + Laptop at the same time"
            )
            Spacer(modifier = Modifier.height(8.dp))
            GlazeCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = "Dual device connection",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "How to Pair 2 Devices",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlazeReferenceData.dualDeviceSteps.forEachIndexed { idx, step ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun ChannelPingButton(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isActive) {
        Button(
            onClick = onClick,
            modifier = modifier,
            colors = ButtonDefaults.buttonColors(
                containerColor = AlertCoral,
                contentColor = ObsidianBg
            ),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text("Stop $label", maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(label, maxLines = 1)
        }
    }
}

@Composable
private fun RadarPulseCanvas(
    isActive: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val pulse1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse1"
    )
    val pulse2 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, delayMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse2"
    )

    Canvas(modifier = modifier) {
        val maxRadius = size.minDimension / 2f
        // Static base rings
        drawCircle(
            color = color.copy(alpha = 0.16f),
            radius = maxRadius * 0.92f,
            style = Stroke(width = 1.dp.toPx())
        )
        drawCircle(
            color = color.copy(alpha = 0.24f),
            radius = maxRadius * 0.62f,
            style = Stroke(width = 1.dp.toPx())
        )
        if (isActive) {
            drawCircle(
                color = color.copy(alpha = (1f - pulse1) * 0.65f),
                radius = maxRadius * pulse1,
                style = Stroke(width = 2.5.dp.toPx())
            )
            drawCircle(
                color = color.copy(alpha = (1f - pulse2) * 0.65f),
                radius = maxRadius * pulse2,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
        drawCircle(
            color = color.copy(alpha = if (isActive) 0.20f else 0.08f),
            radius = maxRadius * 0.42f
        )
    }
}
