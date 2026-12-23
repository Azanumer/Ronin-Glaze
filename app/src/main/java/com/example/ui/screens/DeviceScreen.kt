package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HeadsetMic
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SettingsBluetooth
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppTab
import com.example.model.AudioFxStatus
import com.example.ui.components.DevicePickerSheet
import com.example.ui.components.GlazeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatTimer
import com.example.ui.theme.ChargeAmber
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SignalEmerald
import com.example.viewmodel.GlazeUiState
import kotlin.math.roundToInt

@Composable
fun DeviceScreen(
    uiState: GlazeUiState,
    onRequestBtPermission: () -> Unit,
    onOpenBtSettings: () -> Unit,
    onRefresh: () -> Unit,
    onSelectDevice: (String?) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    onStartQuickChargeTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDevicePicker by remember { mutableStateOf(false) }
    val bt = uiState.bluetooth
    val activeDevice = bt.activeDevice

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_bt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.cd_refresh),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onOpenBtSettings,
                        modifier = Modifier.testTag("open_bt_settings_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SettingsBluetooth,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Hero Earbuds Showcase Card with Real Connection Overlay
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = ObsidianBg,
                border = BorderStroke(
                    1.dp,
                    if (activeDevice?.isConnected == true) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_glaze_hero),
                        contentDescription = stringResource(R.string.cd_hero_earbuds),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Left readability scrim so text stays crystal clear
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ObsidianBg.copy(alpha = 0.94f),
                                        ObsidianBg.copy(alpha = 0.66f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        val isConnected = activeDevice?.isConnected == true
                        StatusPill(
                            text = when {
                                !bt.hasPermission -> "PERMISSION NEEDED"
                                !bt.isEnabled -> "BLUETOOTH OFF"
                                isConnected -> "CONNECTED • BT 5.4"
                                activeDevice != null -> "PAIRED • STANDBY"
                                else -> "NOT CONNECTED"
                            },
                            dotColor = when {
                                isConnected -> SignalEmerald
                                !bt.hasPermission || !bt.isEnabled -> ChargeAmber
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )

                        Column {
                            Text(
                                text = activeDevice?.name ?: "Glaze R-7145",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "10mm Dynamic • Quad-Mic ENC",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (!bt.hasPermission) onRequestBtPermission()
                                        else showDevicePicker = true
                                    },
                                    modifier = Modifier.testTag("hero_primary_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = ObsidianBg
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isConnected) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            !bt.hasPermission -> "Allow Bluetooth"
                                            activeDevice == null -> "Pick Device"
                                            else -> "Switch Device"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bluetooth Permission or Disabled Callout
        if (!bt.hasPermission || !bt.isEnabled) {
            item {
                GlazeCard(highlighted = true) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(ChargeAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bluetooth,
                                contentDescription = stringResource(R.string.cd_bluetooth_icon),
                                tint = ChargeAmber
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (!bt.hasPermission) "Enable Live Bluetooth Status" else "Bluetooth Is Turned Off",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (!bt.hasPermission) {
                                    "Allow Bluetooth access to detect Ronin Glaze R-7145, read reported battery, and monitor audio routing."
                                } else {
                                    "Turn on Bluetooth to connect your R-7145 earbuds and monitor audio."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = if (!bt.hasPermission) onRequestBtPermission else onOpenBtSettings,
                            modifier = Modifier.testTag("bt_banner_action_button")
                        ) {
                            Text(
                                text = if (!bt.hasPermission) stringResource(R.string.action_grant_bt)
                                else stringResource(R.string.action_open_bt_settings)
                            )
                        }
                    }
                }
            }
        }

        // Real Battery & Route Telemetry Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlazeCard(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryStd,
                            contentDescription = stringResource(R.string.cd_battery_icon),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Battery",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val battery = activeDevice?.batteryLevel
                    Text(
                        text = if (battery != null) "$battery%" else "—",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (battery != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { battery / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (battery <= 20) ChargeAmber else SignalEmerald,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeCap = StrokeCap.Round
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            battery != null -> "Reported by headset"
                            activeDevice?.isConnected == true -> "Not broadcast by firmware"
                            else -> "Buds 40mAh • Case 380mAh"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                GlazeCard(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Audio output route",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Audio Route",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = bt.audioRouteLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusPill(
                        text = if (bt.isBluetoothAudioActive) "BT ACTIVE" else "SPEAKER",
                        dotColor = if (bt.isBluetoothAudioActive) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Live Media Volume Control Card
        item {
            GlazeCard {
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
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Media volume",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Media Volume",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "${(uiState.volumeFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                    value = uiState.volumeFraction,
                    onValueChange = onVolumeChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        }

        // Quick Controls Grid
        item {
            SectionHeader(
                title = "Companion Controls",
                subtitle = "Real tools tailored for Glaze R-7145"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    title = "Sound EQ",
                    subtitle = "${uiState.activePresetName} • " +
                        if (uiState.fxStatus == AudioFxStatus.ACTIVE_GLOBAL) "Live" else "Ready",
                    icon = Icons.Rounded.GraphicEq,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_eq_tile"),
                    onClick = { onNavigateTab(AppTab.SOUND) }
                )
                QuickActionTile(
                    title = "Find Buds",
                    subtitle = "L / R stereo ping",
                    icon = Icons.Rounded.Radar,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_finder_tile"),
                    onClick = { onNavigateTab(AppTab.TOOLS) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickActionTile(
                    title = "Quad-Mic ENC",
                    subtitle = "Call clarity (No ANC)",
                    icon = Icons.Rounded.HeadsetMic,
                    accent = ChargeAmber,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_enc_tile"),
                    onClick = { onNavigateTab(AppTab.CONTROLS) }
                )
                QuickActionTile(
                    title = "Touch Guide",
                    subtitle = "Taps & dual pairing",
                    icon = Icons.Rounded.TouchApp,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_touch_tile"),
                    onClick = { onNavigateTab(AppTab.CONTROLS) }
                )
            }
        }

        // Smart Charging Case Button Reminder + Live Timer Status
        item {
            val timerRunning = uiState.chargeTimerRemainingSec > 0L
            GlazeCard(highlighted = timerRunning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (timerRunning) Icons.Rounded.Timer else Icons.Rounded.BatteryChargingFull,
                            contentDescription = "Smart charging case",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (timerRunning) "Charging Timer Active" else "Smart Case Blue-LED Tip",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (timerRunning) {
                                "${uiState.chargeTimerLabel} • ${formatTimer(uiState.chargeTimerRemainingSec)} left"
                            } else {
                                "R-7145 doesn't auto-charge when docked. Press the button under the case (blue LED lights up) to start charging earbuds."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (timerRunning) onNavigateTab(AppTab.TOOLS)
                            else onStartQuickChargeTimer()
                        },
                        modifier = Modifier.testTag("smart_case_timer_button")
                    ) {
                        Text(if (timerRunning) "Open Timer" else "Start 1.5h Buds Timer")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showDevicePicker) {
        DevicePickerSheet(
            devices = bt.pairedDevices,
            selectedAddress = activeDevice?.address,
            onSelect = { dev ->
                onSelectDevice(dev.address)
                showDevicePicker = false
            },
            onOpenSettings = {
                showDevicePicker = false
                onOpenBtSettings()
            },
            onDismiss = { showDevicePicker = false }
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlazeCard(
        modifier = modifier,
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(MaterialTheme.shapes.small)
                .background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
