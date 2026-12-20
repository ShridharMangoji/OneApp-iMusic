package com.example.feature.equalizer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.audio.EqualizerProcessor
import com.example.core.database.AudioPresetEntity
import com.example.domain.model.AudioEngineState
import com.example.domain.model.EqPreset
import com.example.ui.components.NeonSliderRow
import com.example.ui.theme.LocalIMusicExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerScreen(
    audioState: AudioEngineState,
    customPresets: List<AudioPresetEntity>,
    onBack: () -> Unit,
    onUpdateState: ((AudioEngineState) -> AudioEngineState) -> Unit,
    onApplyPreset: (EqPreset) -> Unit,
    onApplyCustomPreset: (AudioPresetEntity) -> Unit,
    onSaveCustomPreset: (String) -> Unit,
    onDeleteCustomPreset: (Long) -> Unit,
    onReset: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }

    val labels = if (audioState.use10BandEq) EqualizerProcessor.LABELS_10 else EqualizerProcessor.LABELS_5
    val gains = if (audioState.use10BandEq) audioState.eqGains10 else audioState.eqGains5

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text("Equalizer", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            IconButton(onClick = { showSaveDialog = true }) {
                Icon(Icons.Filled.Save, contentDescription = "Save custom preset", tint = ex.accentCyan)
            }
            IconButton(onClick = onReset) {
                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset defaults")
            }
            Switch(
                checked = audioState.eqEnabled,
                onCheckedChange = { enabled -> onUpdateState { it.copy(eqEnabled = enabled) } },
                colors = SwitchDefaults.colors(checkedTrackColor = ex.accentPink),
                modifier = Modifier
                    .padding(end = 8.dp)
                    .testTag("eq_master_switch")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 5-band vs 10-band toggle
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ex.cardBg)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(false to "5-Band EQ", true to "10-Band Pro EQ").forEach { (is10, text) ->
                        val active = audioState.use10BandEq == is10
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) Brush.horizontalGradient(listOf(ex.accentPink, ex.accentPurple))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable { onUpdateState { it.copy(use10BandEq = is10) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = text,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }

            // Preset chips
            item {
                Text("Presets", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        val selected = audioState.eqPresetName == preset.label
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) ex.accentPink else ex.cardBg,
                            border = BorderStroke(1.dp, if (selected) ex.accentPink else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .clickable { onApplyPreset(preset) }
                                .testTag("eq_preset_${preset.label.lowercase()}")
                        ) {
                            Text(
                                preset.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            // Frequency Sliders
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Frequency Bands", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (audioState.eqEnabled) "LIVE DSP" else "BYPASSED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (audioState.eqEnabled) ex.success else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            labels.forEachIndexed { idx, freqLabel ->
                                val db = gains.getOrElse(idx) { 0f }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "%+.0f".format(db),
                                        style = MaterialTheme.typography.labelSmall.copy(color = ex.accentCyan)
                                    )
                                    Slider(
                                        value = db,
                                        onValueChange = { newVal ->
                                            onUpdateState { st ->
                                                if (st.use10BandEq) {
                                                    val next = st.eqGains10.toMutableList()
                                                    if (idx in next.indices) next[idx] = newVal
                                                    st.copy(eqGains10 = next, eqPresetName = "Custom", eqEnabled = true)
                                                } else {
                                                    val next = st.eqGains5.toMutableList()
                                                    if (idx in next.indices) next[idx] = newVal
                                                    st.copy(eqGains5 = next, eqPresetName = "Custom", eqEnabled = true)
                                                }
                                            }
                                        },
                                        valueRange = -12f..12f,
                                        enabled = audioState.eqEnabled,
                                        colors = SliderDefaults.colors(
                                            thumbColor = Color.White,
                                            activeTrackColor = ex.accentPink,
                                            inactiveTrackColor = MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .graphicsLayer {
                                                rotationZ = 270f
                                                transformOrigin = TransformOrigin(0.5f, 0.5f)
                                            }
                                            .layout { measurable, constraints ->
                                                val placeable = measurable.measure(
                                                    Constraints(
                                                        minWidth = constraints.minHeight,
                                                        maxWidth = constraints.maxHeight,
                                                        minHeight = constraints.minWidth,
                                                        maxHeight = constraints.maxWidth
                                                    )
                                                )
                                                layout(placeable.height, placeable.width) {
                                                    placeable.place(
                                                        -(placeable.width - placeable.height) / 2,
                                                        -(placeable.height - placeable.width) / 2
                                                    )
                                                }
                                            }
                                            .width(150.dp)
                                            .height(36.dp)
                                    )
                                    Text(
                                        text = freqLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bass Boost, Treble, Virtualizer & Stereo Balance
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Bass Boost", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = audioState.bassBoostEnabled,
                                onCheckedChange = { en -> onUpdateState { it.copy(bassBoostEnabled = en) } },
                                colors = SwitchDefaults.colors(checkedTrackColor = ex.accentPink)
                            )
                        }
                        NeonSliderRow(
                            label = "Low-Shelf Sub Punch",
                            value = audioState.bassBoostAmount,
                            valueText = "${(audioState.bassBoostAmount * 100).toInt()}%",
                            onValueChange = { v -> onUpdateState { it.copy(bassBoostAmount = v, bassBoostEnabled = true) } }
                        )
                        NeonSliderRow(
                            label = "Treble Clarity",
                            value = audioState.trebleBoost,
                            valueText = "%+.1f dB".format(audioState.trebleBoost * 6f),
                            valueRange = -1f..1f,
                            onValueChange = { v -> onUpdateState { it.copy(trebleBoost = v) } }
                        )
                        NeonSliderRow(
                            label = "Virtualizer Width",
                            value = audioState.virtualizerAmount,
                            valueText = "${(audioState.virtualizerAmount * 100).toInt()}%",
                            onValueChange = { v -> onUpdateState { it.copy(virtualizerAmount = v) } }
                        )
                        NeonSliderRow(
                            label = "Stereo Balance (L ↔ R)",
                            value = audioState.stereoBalance,
                            valueText = when {
                                audioState.stereoBalance < -0.05f -> "L ${(-audioState.stereoBalance * 100).toInt()}%"
                                audioState.stereoBalance > 0.05f -> "R ${(audioState.stereoBalance * 100).toInt()}%"
                                else -> "Center"
                            },
                            valueRange = -1f..1f,
                            onValueChange = { v -> onUpdateState { it.copy(stereoBalance = v) } }
                        )
                    }
                }
            }

            // Custom Saved Presets
            if (customPresets.isNotEmpty()) {
                item {
                    Text("Saved Custom Presets", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    customPresets.forEach { preset ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ex.cardBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onApplyCustomPreset(preset) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (preset.is10Band) "10-Band EQ" else "5-Band EQ",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomPreset(preset.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete preset", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom EQ Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (presetName.isNotBlank()) {
                        onSaveCustomPreset(presetName)
                        presetName = ""
                    }
                    showSaveDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") } }
        )
    }
}
