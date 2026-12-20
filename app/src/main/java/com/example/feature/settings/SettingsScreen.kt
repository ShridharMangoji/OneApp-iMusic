package com.example.feature.settings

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.datastore.UserSettings
import com.example.domain.model.AudioMode
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemePreference
import com.example.ui.components.NeonSliderRow
import com.example.ui.theme.AccentThemeOption
import com.example.ui.theme.LocalIMusicExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    playbackSpeed: Float,
    onBack: () -> Unit,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onChangeSpeed: (Float) -> Unit,
    onRescan: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val ex = LocalIMusicExtras.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Audio & Studio Shortcuts
            item {
                SettingsLinkCard("Audio Settings", "Equalizer, Bass Boost, Treble", Icons.Filled.Tune, ex.accentCyan, onOpenEqualizer)
                Spacer(Modifier.height(8.dp))
                SettingsLinkCard("Immersive Audio Studio", "2D / 3D / 4D / 8D Real-Time DSP", Icons.Filled.SurroundSound, ex.accentPink, onOpenStudio)
            }

            // Playback section
            item {
                SettingsSectionCard("Playback", Icons.Filled.PlayCircle, ex.accentPurple) {
                    SettingsToggleRow("Resume Playback", "Restore last track and position on launch", settings.resumePlayback) { v ->
                        onUpdateSettings { it.copy(resumePlayback = v) }
                    }
                    SettingsToggleRow("Auto Play Next", "Continue queue automatically", settings.autoPlayNext) { v ->
                        onUpdateSettings { it.copy(autoPlayNext = v) }
                    }
                    SettingsToggleRow("Gapless Playback", "Seamless track transitions when supported", settings.gaplessPlayback) { v ->
                        onUpdateSettings { it.copy(gaplessPlayback = v) }
                    }
                    SettingsToggleRow("Smooth Mode Crossfade", "Zero-click transition between 2D/3D/4D/8D", settings.crossfadeEnabled) { v ->
                        onUpdateSettings { it.copy(crossfadeEnabled = v) }
                    }
                    NeonSliderRow(
                        label = "Playback Speed",
                        value = playbackSpeed,
                        valueText = "%.2fx".format(playbackSpeed),
                        valueRange = 0.5f..2.0f,
                        onValueChange = onChangeSpeed
                    )
                }
            }

            // Default audio mode
            item {
                SettingsSectionCard("Immersive Audio Defaults", Icons.Filled.SurroundSound, ex.accentPink) {
                    SettingsToggleRow("Remember Last Mode", "Restore your last active spatial mode", settings.rememberLastMode) { v ->
                        onUpdateSettings { it.copy(rememberLastMode = v) }
                    }
                    Text("Default Mode", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AudioMode.entries.forEach { m ->
                            val selected = settings.defaultAudioMode == m
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) ex.accentPink else ex.cardElevated,
                                modifier = Modifier.clickable { onUpdateSettings { it.copy(defaultAudioMode = m) } }
                            ) {
                                Text(
                                    m.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Appearance
            item {
                SettingsSectionCard("Appearance", Icons.Filled.Palette, ex.accentCyan) {
                    Text("Theme Mode", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { tp ->
                            val sel = settings.themePreference == tp
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (sel) ex.accentCyan else ex.cardElevated,
                                modifier = Modifier.clickable { onUpdateSettings { it.copy(themePreference = tp) } }
                            ) {
                                Text(
                                    tp.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (sel) Color(0xFF080B1C) else Color.White,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }
                    Text("Accent Glow", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AccentThemeOption.entries.forEach { acc ->
                            val sel = settings.accentOption == acc
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = acc.primary.copy(alpha = if (sel) 0.35f else 0.14f),
                                border = BorderStroke(if (sel) 2.dp else 1.dp, acc.primary),
                                modifier = Modifier.clickable { onUpdateSettings { it.copy(accentOption = acc) } }
                            ) {
                                Text(
                                    acc.label,
                                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    SettingsToggleRow("Album Art Backdrop", "Soft tinted background in Now Playing", settings.albumArtBackdrop) { v ->
                        onUpdateSettings { it.copy(albumArtBackdrop = v) }
                    }
                    SettingsToggleRow("Live Visualizer Animations", "Smooth neon bars and radar motion", settings.animationsEnabled) { v ->
                        onUpdateSettings { it.copy(animationsEnabled = v) }
                    }
                }
            }

            // Library
            item {
                SettingsSectionCard("Library", Icons.Filled.Folder, Color(0xFFFFB020)) {
                    Text("Default Sorting", style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SortOrder.entries.forEach { s ->
                            val sel = settings.sortOrder == s
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (sel) ex.accentPurple else ex.cardElevated,
                                modifier = Modifier.clickable { onUpdateSettings { it.copy(sortOrder = s) } }
                            ) {
                                Text(
                                    s.label,
                                    style = MaterialTheme.typography.labelMedium.copy(color = Color.White),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ex.accentCyan.copy(alpha = 0.2f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onRescan)
                        ) {
                            Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text("Rescan Music", style = MaterialTheme.typography.labelLarge.copy(color = ex.accentCyan))
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ex.cardElevated,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onClearHistory)
                        ) {
                            Box(Modifier.padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                                Text("Clear History", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Notifications & Vibration
            item {
                SettingsSectionCard("Other", Icons.Filled.Notifications, ex.accentPink) {
                    SettingsToggleRow("Playback Notifications", "Show lock-screen & notification controls", settings.notificationsEnabled) { v ->
                        onUpdateSettings { it.copy(notificationsEnabled = v) }
                    }
                    SettingsToggleRow("Vibration & 4D Haptics", "Master toggle for haptic feedback", settings.vibrationEnabled) { v ->
                        onUpdateSettings { it.copy(vibrationEnabled = v) }
                    }
                }
            }

            // About & Privacy
            item {
                SettingsLinkCard("Privacy Policy", "Local storage, ads & permissions info", Icons.Filled.PrivacyTip, ex.success, onOpenPrivacy)
                Spacer(Modifier.height(8.dp))
                SettingsLinkCard("About iMusic", "Version 1.0.0 • com.minutetoplay.allInOneApp", Icons.Filled.Info, ex.accentCyan, onOpenAbout)
            }
        }
    }
}

@Composable
private fun SettingsLinkCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ex.cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    tint: Color,
    content: @Composable () -> Unit
) {
    val ex = LocalIMusicExtras.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ex.cardBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val ex = LocalIMusicExtras.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = ex.accentPink)
        )
    }
}
