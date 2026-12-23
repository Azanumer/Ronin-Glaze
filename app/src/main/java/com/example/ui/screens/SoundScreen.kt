package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AudioFxStatus
import com.example.model.DefaultEqPresets
import com.example.model.EqPreset
import com.example.ui.components.GlazeCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatFrequencyHz
import com.example.ui.theme.ChargeAmber
import com.example.ui.theme.SignalEmerald
import com.example.viewmodel.GlazeUiState
import kotlin.math.roundToInt

@Composable
fun SoundScreen(
    uiState: GlazeUiState,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onUpdateBass: (Int) -> Unit,
    onUpdateVirtualizer: (Int) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (String) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sound Studio",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "10mm Dynamic Driver Tuning",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.eqEnabled,
                    onCheckedChange = onToggleEq,
                    modifier = Modifier.testTag("eq_master_switch")
                )
            }
        }

        // Engine Status Pill + Visualizer Curve Card
        item {
            GlazeCard(highlighted = uiState.eqEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = when (uiState.fxStatus) {
                            AudioFxStatus.ACTIVE_GLOBAL -> "SYSTEM EQ ACTIVE"
                            AudioFxStatus.DISABLED_BY_USER -> "EQ BYPASSED"
                            AudioFxStatus.RESTRICTED_FALLBACK -> "PRESET SAVED • GLOBAL LOCKED"
                        },
                        dotColor = when (uiState.fxStatus) {
                            AudioFxStatus.ACTIVE_GLOBAL -> SignalEmerald
                            AudioFxStatus.DISABLED_BY_USER -> MaterialTheme.colorScheme.onSurfaceVariant
                            AudioFxStatus.RESTRICTED_FALLBACK -> ChargeAmber
                        }
                    )
                    Text(
                        text = uiState.activePresetName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                EqCurveCanvas(
                    gainsDb = if (uiState.eqEnabled) uiState.bandGainsDb else List(5) { 0f },
                    enabled = uiState.eqEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    uiState.bandFrequenciesHz.forEach { hz ->
                        Text(
                            text = formatFrequencyHz(hz),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Acoustic Preset Chips
        item {
            SectionHeader(
                title = "Presets",
                subtitle = "Swipe to switch tuning instantly",
                trailing = {
                    TextButton(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier.testTag("save_preset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save custom preset",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save")
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                uiState.allPresets.forEach { preset ->
                    val selected = uiState.activePresetId == preset.id
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectPreset(preset) },
                        label = {
                            Text(
                                text = preset.name,
                                maxLines = 1
                            )
                        },
                        trailingIcon = if (preset.isCustom) {
                            {
                                IconButton(
                                    onClick = { onDeleteCustomPreset(preset.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Delete ${preset.name}",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.testTag("preset_chip_${preset.id}")
                    )
                }
            }
        }

        // 5-Band EQ Sliders
        item {
            GlazeCard {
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
                            imageVector = Icons.Rounded.Equalizer,
                            contentDescription = stringResource(R.string.cd_eq_icon),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "5-Band Equalizer",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    TextButton(
                        onClick = { onSelectPreset(DefaultEqPresets.Flat) },
                        modifier = Modifier.testTag("reset_eq_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset EQ",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Flat")
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))

                uiState.bandGainsDb.forEachIndexed { idx, gainDb ->
                    val freq = uiState.bandFrequenciesHz.getOrElse(idx) { 1000 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatFrequencyHz(freq),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(48.dp)
                        )
                        Slider(
                            value = gainDb,
                            onValueChange = { onUpdateBand(idx, it) },
                            valueRange = -10f..10f,
                            enabled = uiState.eqEnabled,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("eq_band_slider_$idx"),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                        Text(
                            text = "%+.1f dB".format(gainDb),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (gainDb == 0f) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(58.dp)
                        )
                    }
                }
            }
        }

        // Bass Boost & 3D Virtualizer Card
        item {
            GlazeCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SurroundSound,
                        contentDescription = "Spatial and bass controls",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Bass Boost & 3D Stage",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Bass Boost",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${uiState.bassBoost / 10}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = uiState.bassBoost.toFloat(),
                    onValueChange = { onUpdateBass(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = uiState.eqEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bass_boost_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "3D Virtualizer",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "${uiState.virtualizer / 10}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = uiState.virtualizer.toFloat(),
                    onValueChange = { onUpdateVirtualizer(it.roundToInt()) },
                    valueRange = 0f..1000f,
                    enabled = uiState.eqEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("virtualizer_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.secondary,
                        activeTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }

        // System Output Volume Card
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
                            imageVector = Icons.Rounded.VolumeDown,
                            contentDescription = "System output volume",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Output Volume",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "${(uiState.volumeFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = uiState.volumeFraction,
                    onValueChange = onVolumeChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sound_volume_slider")
                )
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Preset") },
            text = {
                Column {
                    Text(
                        text = "Store your current 5-band EQ, bass boost, and 3D stage settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = presetNameInput,
                        onValueChange = { presetNameInput = it.take(22) },
                        label = { Text("Preset Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preset_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (presetNameInput.isNotBlank()) {
                            onSaveCustomPreset(presetNameInput)
                            presetNameInput = ""
                            showSaveDialog = false
                        }
                    },
                    modifier = Modifier.testTag("confirm_save_preset_button")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun EqCurveCanvas(
    gainsDb: List<Float>,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val dotCenterColor = MaterialTheme.colorScheme.surface

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 14.dp.toPx()
        val padY = 14.dp.toPx()
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        // Subtle horizontal dB reference lines (+10, 0, -10)
        listOf(0f, 0.5f, 1f).forEach { frac ->
            val y = padY + frac * usableH
            drawLine(
                color = if (frac == 0.5f) gridColor.copy(alpha = 0.85f) else gridColor.copy(alpha = 0.45f),
                start = Offset(padX, y),
                end = Offset(w - padX, y),
                strokeWidth = if (frac == 0.5f) 1.5.dp.toPx() else 1.dp.toPx()
            )
        }

        if (gainsDb.size < 2) return@Canvas
        val points = gainsDb.mapIndexed { idx, db ->
            val x = padX + (idx.toFloat() / (gainsDb.size - 1)) * usableW
            val norm = ((10f - db.coerceIn(-10f, 10f)) / 20f)
            val y = padY + norm * usableH
            Offset(x, y)
        }

        val curvePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(curvePath)
            lineTo(points.last().x, h - padY)
            lineTo(points.first().x, h - padY)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = if (enabled) 0.34f else 0.12f),
                    lineColor.copy(alpha = 0.0f)
                ),
                startY = padY,
                endY = h - padY
            )
        )

        drawPath(
            path = curvePath,
            color = lineColor,
            style = Stroke(
                width = 3.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        points.forEach { pt ->
            drawCircle(color = lineColor, radius = 6.dp.toPx(), center = pt)
            drawCircle(color = dotCenterColor, radius = 3.dp.toPx(), center = pt)
        }
    }
}
