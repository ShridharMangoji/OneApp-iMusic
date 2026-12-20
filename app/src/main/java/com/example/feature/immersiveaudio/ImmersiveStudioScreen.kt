package com.example.feature.immersiveaudio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.AudioVisualizerManager
import com.example.domain.model.AudioEngineState
import com.example.domain.model.AudioMode
import com.example.domain.model.DeviceAudioCapabilities
import com.example.domain.model.FourDPreset
import com.example.domain.model.RotationTrajectory
import com.example.ui.components.LiveSpectrumVisualizer
import com.example.ui.components.NeonSliderRow
import com.example.ui.components.SpatialRadarVisualizer
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.LocalIMusicExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImmersiveStudioScreen(
    audioState: AudioEngineState,
    isPlaying: Boolean,
    capabilities: DeviceAudioCapabilities,
    visualizerManager: AudioVisualizerManager,
    rewardUnlocked: Boolean,
    onSelectMode: (AudioMode) -> Unit,
    onUpdateState: ((AudioEngineState) -> AudioEngineState) -> Unit,
    onApplyFourDPreset: (FourDPreset) -> Unit,
    onSelectTrajectory: (RotationTrajectory) -> Unit,
    onOpenDevices: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onWatchRewardAd: () -> Unit
) {
    val ex = LocalIMusicExtras.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Immersive Audio Studio", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Real-Time HRTF Binaural DSP Engine",
                        style = MaterialTheme.typography.bodySmall.copy(color = ex.accentCyan)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, ex.accentPurple.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable(onClick = onOpenDevices)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Headphones, contentDescription = "Audio output", tint = ex.accentCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            capabilities.activeDevice?.typeLabel?.take(10) ?: "Speaker",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }

        // Headphone Recommendation Banner (for genuine binaural 3D/4D/8D)
        if (capabilities.headphoneRecommended && audioState.mode != AudioMode.STEREO_2D) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ex.accentPurple.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, ex.accentPurple.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Headphones, contentDescription = null, tint = ex.accentCyan)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Headphones recommended for authentic ${audioState.mode.displayName} binaural immersion.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White)
                        )
                    }
                }
            }
        }

        // 2x2 Signature Mode Cards (Matches Reference Design!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeCard(
                        mode = AudioMode.STEREO_2D,
                        icon = Icons.Filled.Headphones,
                        gradient = listOf(Color(0xFF1A3A7A), Color(0xFF13224A)),
                        selected = audioState.mode == AudioMode.STEREO_2D,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(AudioMode.STEREO_2D) }
                    )
                    ModeCard(
                        mode = AudioMode.SPATIAL_3D,
                        icon = Icons.Filled.GraphicEq,
                        gradient = listOf(AccentPurple, AccentCyan),
                        selected = audioState.mode == AudioMode.SPATIAL_3D,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(AudioMode.SPATIAL_3D) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ModeCard(
                        mode = AudioMode.IMMERSIVE_4D,
                        icon = Icons.Filled.SurroundSound,
                        gradient = listOf(Color(0xFF6B21A8), AccentPink),
                        selected = audioState.mode == AudioMode.IMMERSIVE_4D,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(AudioMode.IMMERSIVE_4D) }
                    )
                    ModeCard(
                        mode = AudioMode.BINAURAL_8D,
                        icon = Icons.Filled.ViewInAr,
                        gradient = listOf(Color(0xFF1E3A8A), AccentPurple),
                        selected = audioState.mode == AudioMode.BINAURAL_8D,
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(AudioMode.BINAURAL_8D) }
                    )
                }
            }
        }

        // Selected Mode Hero Banner + Real-time Radar & Spectrum
        item {
            val activeIntensity = when (audioState.mode) {
                AudioMode.STEREO_2D -> 0.5f
                AudioMode.SPATIAL_3D -> audioState.spatialIntensity3D
                AudioMode.IMMERSIVE_4D -> audioState.spatialIntensity4D
                AudioMode.BINAURAL_8D -> audioState.spatialIntensity8D
            }
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ex.cardBg,
                border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(ex.accentPink, ex.accentCyan))),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Selected Mode: ${audioState.mode.displayName}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = audioState.mode.description,
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Spacer(Modifier.height(10.dp))
                    SpatialRadarVisualizer(
                        activeMode = audioState.mode,
                        azimuthDeg = audioState.activeAzimuthDeg,
                        intensity = activeIntensity,
                        modifier = Modifier.size(168.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LiveSpectrumVisualizer(
                        visualizerManager = visualizerManager,
                        isPlaying = isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        TelemetryChip("Azimuth", "${audioState.activeAzimuthDeg.toInt()}°")
                        TelemetryChip("Latency", "%.2f ms".format(audioState.processingLatencyMs))
                        TelemetryChip("Limiter", if (audioState.isClippingGuardActive) "Active" else "Safe")
                    }
                }
            }
        }

        // Dynamic Mode-Specific Real-Time DSP Controls
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ex.cardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (audioState.mode) {
                        AudioMode.STEREO_2D -> {
                            Text("2D Stereo Controls", style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Direct Processing Bypass", style = MaterialTheme.typography.bodyMedium)
                                    Text("Pure bit-faithful original stereo signal", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                }
                                Switch(
                                    checked = audioState.stereoBypass,
                                    onCheckedChange = { b -> onUpdateState { it.copy(stereoBypass = b) } },
                                    colors = SwitchDefaults.colors(checkedTrackColor = ex.accentCyan)
                                )
                            }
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
                            NeonSliderRow(
                                label = "Treble Adjustment",
                                value = audioState.trebleBoost,
                                valueText = "%+.1f dB".format(audioState.trebleBoost * 6f),
                                valueRange = -1f..1f,
                                onValueChange = { v -> onUpdateState { it.copy(trebleBoost = v) } }
                            )
                        }
                        AudioMode.SPATIAL_3D -> {
                            Text("3D Spatial Binaural Controls", style = MaterialTheme.typography.titleMedium)
                            NeonSliderRow("Spatial Intensity", audioState.spatialIntensity3D, "${(audioState.spatialIntensity3D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(spatialIntensity3D = v) } })
                            NeonSliderRow("Soundstage Width", audioState.soundstageWidth3D, "${(audioState.soundstageWidth3D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(soundstageWidth3D = v) } })
                            NeonSliderRow("Depth", audioState.depth3D, "${(audioState.depth3D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(depth3D = v) } })
                            NeonSliderRow("Virtual Distance", audioState.virtualDistance3D, "${(audioState.virtualDistance3D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(virtualDistance3D = v) } })
                            HeadTrackingRow(audioState.headTrackingEnabled, capabilities.headTrackerSupported) { en ->
                                onUpdateState { it.copy(headTrackingEnabled = en) }
                            }
                        }
                        AudioMode.IMMERSIVE_4D -> {
                            Text("4D Immersive Presets", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FourDPreset.entries.forEach { preset ->
                                    val active = audioState.fourDPreset == preset
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (active) ex.accentPink else ex.cardElevated,
                                        modifier = Modifier.clickable { onApplyFourDPreset(preset) }
                                    ) {
                                        Text(
                                            preset.label,
                                            style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                            NeonSliderRow("Spatial Intensity", audioState.spatialIntensity4D, "${(audioState.spatialIntensity4D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(spatialIntensity4D = v) } })
                            NeonSliderRow("Bass Intensity", audioState.bassIntensity4D, "${(audioState.bassIntensity4D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(bassIntensity4D = v) } })
                            NeonSliderRow("Movement Intensity", audioState.movementIntensity4D, "${(audioState.movementIntensity4D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(movementIntensity4D = v) } })
                            NeonSliderRow("Effect Speed", audioState.effectSpeed4D, "${(audioState.effectSpeed4D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(effectSpeed4D = v) } })
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Filled.Vibration, contentDescription = null, tint = ex.accentPink)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text("Synchronized Haptic Bass", style = MaterialTheme.typography.bodyMedium)
                                        Text("Optional pulse on heavy bass drops", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                                    }
                                }
                                Switch(
                                    checked = audioState.hapticSyncEnabled,
                                    onCheckedChange = { en -> onUpdateState { it.copy(hapticSyncEnabled = en) } },
                                    colors = SwitchDefaults.colors(checkedTrackColor = ex.accentPink)
                                )
                            }
                            if (audioState.hapticSyncEnabled) {
                                NeonSliderRow("Haptic Intensity", audioState.hapticIntensity, "${(audioState.hapticIntensity * 100).toInt()}%",
                                    { v -> onUpdateState { it.copy(hapticIntensity = v) } })
                            }
                        }
                        AudioMode.BINAURAL_8D -> {
                            Text("8D Binaural Trajectory", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RotationTrajectory.entries.forEach { t ->
                                    val active = audioState.trajectory8D == t
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (active) ex.accentCyan else ex.cardElevated,
                                        modifier = Modifier.clickable { onSelectTrajectory(t) }
                                    ) {
                                        Text(
                                            t.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (active) Color(0xFF080B1C) else Color.White,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                            NeonSliderRow("Rotation Speed", audioState.rotationSpeed8D, "${(audioState.rotationSpeed8D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(rotationSpeed8D = v) } })
                            NeonSliderRow("Spatial Intensity", audioState.spatialIntensity8D, "${(audioState.spatialIntensity8D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(spatialIntensity8D = v) } })
                            NeonSliderRow("Movement Depth", audioState.movementDepth8D, "${(audioState.movementDepth8D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(movementDepth8D = v) } })
                            NeonSliderRow("Smoothness", audioState.smoothness8D, "${(audioState.smoothness8D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(smoothness8D = v) } })
                            NeonSliderRow("Bass Enhancement", audioState.bassEnhancement8D, "${(audioState.bassEnhancement8D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(bassEnhancement8D = v) } })
                            NeonSliderRow("Stereo Width", audioState.stereoWidth8D, "${(audioState.stereoWidth8D * 100).toInt()}%",
                                { v -> onUpdateState { it.copy(stereoWidth8D = v) } })
                            HeadTrackingRow(audioState.headTrackingEnabled, capabilities.headTrackerSupported) { en ->
                                onUpdateState { it.copy(headTrackingEnabled = en) }
                            }
                        }
                    }
                }
            }
        }

        // Open Equalizer + Optional Rewarded Ad Bonus Presets Card
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, ex.accentCyan.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenEqualizer)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Equalizer", style = MaterialTheme.typography.titleSmall)
                        Text("Preset: ${audioState.eqPresetName}", style = MaterialTheme.typography.bodySmall.copy(color = ex.accentCyan))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (rewardUnlocked) ex.success.copy(alpha = 0.16f) else ex.accentPink.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, if (rewardUnlocked) ex.success else ex.accentPink),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = !rewardUnlocked, onClick = onWatchRewardAd)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text(if (rewardUnlocked) "Studio Pack Unlocked" else "Pro Spatial Boost", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (rewardUnlocked) "All presets active" else "Watch short ad",
                            style = MaterialTheme.typography.bodySmall.copy(color = if (rewardUnlocked) ex.success else ex.accentPink)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeCard(
    mode: AudioMode,
    icon: ImageVector,
    gradient: List<Color>,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(gradient))
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color.White else Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .testTag("studio_card_${mode.shortLabel.lowercase()}")
            .padding(14.dp)
    ) {
        if (selected) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = "Active",
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
            )
        }
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = mode.displayName, tint = Color.White, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text(
                text = mode.shortLabel,
                style = MaterialTheme.typography.titleLarge.copy(color = Color.White, fontWeight = FontWeight.ExtraBold)
            )
            Text(
                text = mode.displayName.substringAfter(" "),
                style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.9f))
            )
            Text(
                text = mode.subtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.72f))
            )
        }
    }
}

@Composable
private fun HeadTrackingRow(
    enabled: Boolean,
    supported: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val ex = LocalIMusicExtras.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Head Tracking (Beta)", style = MaterialTheme.typography.bodyMedium)
            Text(
                if (supported) "Rotates virtual soundstage with device sensors" else "Required rotation sensor unavailable on this device",
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
        Switch(
            checked = enabled && supported,
            onCheckedChange = onToggle,
            enabled = supported,
            colors = SwitchDefaults.colors(checkedTrackColor = ex.accentCyan)
        )
    }
}

@Composable
private fun TelemetryChip(label: String, value: String) {
    val ex = LocalIMusicExtras.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        Text(value, style = MaterialTheme.typography.labelLarge.copy(color = ex.accentCyan))
    }
}
