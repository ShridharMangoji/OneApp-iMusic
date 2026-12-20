package com.example.feature.secondary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.core.media.LrcParser
import com.example.domain.model.DeviceAudioCapabilities
import com.example.domain.model.PlaybackState
import com.example.domain.model.Song
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.NeonSliderRow
import com.example.ui.components.SongListRow
import com.example.ui.theme.LocalIMusicExtras

@Composable
private fun SecondaryScaffold(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
    content: @Composable () -> Unit
) {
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
            Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            actions()
        }
        content()
    }
}

@Composable
fun QueueScreen(
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onClearQueue: () -> Unit,
    onSaveQueueAsPlaylist: (String) -> Unit
) {
    var showSave by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }

    SecondaryScaffold(
        title = "Playback Queue",
        onBack = onBack,
        actions = {
            if (playbackState.queue.isNotEmpty()) {
                IconButton(onClick = { showSave = true }) {
                    Icon(Icons.Filled.Save, contentDescription = "Save queue as playlist")
                }
                IconButton(onClick = onClearQueue) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear queue")
                }
            }
        }
    ) {
        if (playbackState.queue.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                EmptyStateCard("Queue is empty", "Play any song or album to fill your queue.")
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 148.dp)) {
                itemsIndexed(playbackState.queue, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                    SongListRow(
                        song = song,
                        isCurrent = idx == playbackState.queueIndex,
                        isPlaying = playbackState.isPlaying,
                        onClick = { onPlayAt(idx) },
                        onMoreClick = {},
                        trailing = {
                            Row {
                                if (idx > 0) {
                                    IconButton(onClick = { onMoveItem(idx, idx - 1) }) {
                                        Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (idx < playbackState.queue.lastIndex) {
                                    IconButton(onClick = { onMoveItem(idx, idx + 1) }) {
                                        Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(onClick = { onRemoveAt(idx) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove from queue", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    if (showSave) {
        AlertDialog(
            onDismissRequest = { showSave = false },
            title = { Text("Save Queue as Playlist") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Playlist name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onSaveQueueAsPlaylist(name)
                    showSave = false
                    name = ""
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSave = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun LyricsScreen(
    song: Song?,
    positionMs: Long,
    rawLyrics: String,
    onBack: () -> Unit,
    onSaveLyrics: (Long, String) -> Unit
) {
    val ex = LocalIMusicExtras.current
    var editing by remember { mutableStateOf(false) }
    var draft by remember(rawLyrics) { mutableStateOf(rawLyrics) }
    val lines = remember(rawLyrics) { LrcParser.parse(rawLyrics) }
    val activeIdx = remember(lines, positionMs) {
        lines.indexOfLast { it.timeMs <= positionMs }.coerceAtLeast(0)
    }

    SecondaryScaffold(
        title = "Lyrics",
        onBack = onBack,
        actions = {
            if (song != null) {
                IconButton(onClick = { editing = !editing }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit lyrics", tint = ex.accentCyan)
                }
            }
        }
    ) {
        if (song == null) {
            Box(Modifier.padding(16.dp)) {
                EmptyStateCard("No track playing", "Select a song to view or attach local LRC lyrics.")
            }
        } else if (editing) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Paste plain text or synchronized [mm:ss.xx] LRC lyrics for \"${song.title}\":",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    placeholder = { Text("[00:05.00] First lyric line\n[00:12.00] Second lyric line") }
                )
                NeonGradientButton("Save Lyrics", {
                    onSaveLyrics(song.id, draft)
                    editing = false
                }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(96.dp))
            }
        } else if (lines.isEmpty()) {
            Box(Modifier.padding(16.dp)) {
                EmptyStateCard(
                    title = "No lyrics added yet",
                    subtitle = "Tap Edit to paste plain or synchronized local LRC lyrics for \"${song.title}\".",
                    actionLabel = "Add Lyrics",
                    onAction = { editing = true }
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(lines) { idx, line ->
                    val isCurrent = idx == activeIdx
                    Text(
                        text = line.text,
                        style = if (isCurrent) {
                            MaterialTheme.typography.headlineMedium.copy(
                                color = ex.accentPink,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            )
                        }
                    )
                }
                item { Spacer(Modifier.height(140.dp)) }
            }
        }
    }
}

@Composable
fun SleepTimerScreen(
    remainingSec: Int,
    fadeOut: Boolean,
    onBack: () -> Unit,
    onStartTimer: (Int, Boolean) -> Unit,
    onCancelTimer: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    var customMinutes by remember { mutableStateOf(20f) }
    var useFade by remember(fadeOut) { mutableStateOf(fadeOut) }

    SecondaryScaffold("Sleep Timer", onBack) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, if (remainingSec > 0) ex.accentCyan else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = ex.accentCyan, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (remainingSec > 0) FormatUtils.formatTimer(remainingSec) else "Off",
                            style = MaterialTheme.typography.displayLarge.copy(
                                color = if (remainingSec > 0) ex.accentCyan else MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Text(
                            if (remainingSec > 0) "Playback will pause automatically" else "Choose a timer duration below",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        if (remainingSec > 0) {
                            Spacer(Modifier.height(12.dp))
                            TextButton(onClick = onCancelTimer) {
                                Text("Cancel Timer", color = ex.accentPink)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(15, 30, 45, 60).forEach { mins ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ex.cardBg,
                            border = BorderStroke(1.dp, ex.accentPurple.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onStartTimer(mins, useFade) }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("$mins", style = MaterialTheme.typography.titleLarge.copy(color = Color.White))
                                Text("min", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ex.cardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeonSliderRow(
                            label = "Custom Duration",
                            value = customMinutes,
                            valueText = "${customMinutes.toInt()} min",
                            valueRange = 5f..120f,
                            onValueChange = { customMinutes = it }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Gradual Volume Fade-Out", style = MaterialTheme.typography.bodyMedium)
                                Text("Gently lowers volume in the last 20 seconds", style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                            }
                            Switch(
                                checked = useFade,
                                onCheckedChange = { useFade = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = ex.accentPink)
                            )
                        }
                        NeonGradientButton(
                            text = "Start ${customMinutes.toInt()} Min Timer",
                            onClick = { onStartTimer(customMinutes.toInt(), useFade) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AudioDevicesScreen(
    capabilities: DeviceAudioCapabilities,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    SecondaryScaffold("Audio Output Devices", onBack, actions = {
        TextButton(onClick = onRefresh) { Text("Refresh", color = ex.accentCyan) }
    }) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, ex.accentCyan.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hardware Spatial Capabilities", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Android Native Spatializer: ${if (capabilities.nativeSpatializerSupported) "Supported" else "Using Custom HRTF Fallback"}",
                            style = MaterialTheme.typography.bodySmall.copy(color = ex.accentCyan)
                        )
                        Text(
                            "Head-Tracker Sensor: ${if (capabilities.headTrackerSupported) "Available" else "Not detected on device"}",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                    }
                }
            }
            itemsIndexed(capabilities.availableDevices) { _, dev ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (dev.isActive) ex.cardElevated else ex.cardBg,
                    border = if (dev.isActive) BorderStroke(1.dp, ex.accentPink) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ex.accentPurple.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when {
                                    dev.isBluetooth -> Icons.Filled.Bluetooth
                                    dev.isHeadphones -> Icons.Filled.Headphones
                                    else -> Icons.Filled.Speaker
                                },
                                contentDescription = dev.typeLabel,
                                tint = ex.accentCyan
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(dev.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${dev.typeLabel} • ${if (dev.isSpatialCompatible) "Binaural Optimal" else "Stereo Speaker"}",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                        if (dev.isActive) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = "Active output", tint = ex.success)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DownloadsScreen(
    songs: List<Song>,
    playbackState: PlaybackState,
    onImportAudio: () -> Unit,
    onLoadStudioSamples: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onBack: () -> Unit
) {
    val importedOrDemo = songs.filter { it.isDemoSample || it.folderName == "Imported" || it.folderName.equals("Download", true) }
    SecondaryScaffold("Downloads & Samples", onBack) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NeonGradientButton("Import File", onImportAudio, Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(25.dp),
                        color = LocalIMusicExtras.current.cardBg,
                        border = BorderStroke(1.dp, LocalIMusicExtras.current.accentCyan),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clickable(onClick = onLoadStudioSamples)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("Studio Samples", style = MaterialTheme.typography.labelLarge.copy(color = LocalIMusicExtras.current.accentCyan))
                        }
                    }
                }
            }
            if (importedOrDemo.isEmpty()) {
                item {
                    EmptyStateCard("No downloads or imported files", "Use Import File to add MP3/FLAC/WAV tracks safely via Android Storage Access Framework.")
                }
            } else {
                itemsIndexed(importedOrDemo) { idx, song ->
                    SongListRow(
                        song = song,
                        isCurrent = playbackState.currentSong?.id == song.id,
                        isPlaying = playbackState.isPlaying,
                        onClick = { onPlaySongs(importedOrDemo, idx) },
                        onMoreClick = {}
                    )
                }
            }
        }
    }
}

@Composable
fun InfoDocumentScreen(
    title: String,
    sections: List<Pair<String, String>>,
    onBack: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    SecondaryScaffold(title, onBack) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(sections) { _, (heading, body) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ex.cardBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleMedium.copy(color = ex.accentCyan))
                        Text(body, style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
                    }
                }
            }
        }
    }
}
