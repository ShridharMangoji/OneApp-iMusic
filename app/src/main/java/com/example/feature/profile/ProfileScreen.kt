package com.example.feature.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.domain.model.ListeningStats
import com.example.ui.theme.LocalIMusicExtras

@Composable
fun ProfileScreen(
    displayName: String,
    stats: ListeningStats,
    rewardUnlocked: Boolean,
    onUpdateName: (String) -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    onShareApp: () -> Unit,
    onWatchRewardedInterstitial: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    var showEditName by remember { mutableStateOf(false) }
    var nameInput by remember(displayName) { mutableStateOf(displayName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Profile", style = MaterialTheme.typography.headlineLarge)
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
            }
        }

        // Glowing avatar + name + edit
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .border(3.dp, Brush.sweepGradient(listOf(ex.accentPink, ex.accentPurple, ex.accentCyan, ex.accentPink)), CircleShape)
                        .padding(4.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_profile_avatar),
                        contentDescription = "User avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(displayName, style = MaterialTheme.typography.headlineMedium)
                    IconButton(onClick = { showEditName = true }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit display name", modifier = Modifier.size(18.dp), tint = ex.accentCyan)
                    }
                }
                Text(
                    "OneApp: iMusic Spatial Listener",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }

        // Stats card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = ex.cardBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn("${stats.totalSongs}", "Songs")
                    StatColumn("${stats.totalPlaylists}", "Playlists")
                    StatColumn(FormatUtils.formatDurationHuman(stats.totalListeningMs), "Listening")
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ProfileRow("My Playlists", "${stats.totalPlaylists} collections", Icons.AutoMirrored.Filled.QueueMusic, ex.accentPurple, onOpenPlaylists)
                ProfileRow("Favorite Songs", "${stats.totalFavorites} saved tracks", Icons.Filled.Favorite, ex.accentPink, onOpenFavorites)
                ProfileRow("Downloads & Studio Files", "Local imported & sample audio", Icons.Filled.Download, ex.accentCyan, onOpenDownloads)
                ProfileRow("Listening History", "Recently played sessions", Icons.Filled.History, ex.accentPurple, onOpenHistory)
                ProfileRow("Sleep Timer", "Auto-pause with smooth fade", Icons.Filled.Timer, ex.accentCyan, onOpenSleepTimer)
                ProfileRow("Share OneApp: iMusic", "Invite friends to spatial audio", Icons.Filled.Share, ex.accentPink, onShareApp)
                ProfileRow(
                    title = "Pro Studio Boost",
                    subtitle = if (rewardUnlocked) "Active for this session" else "Watch a rewarded ad to unlock bonus presets",
                    icon = Icons.Filled.WorkspacePremium,
                    tint = ex.success,
                    trailingBadge = if (rewardUnlocked) "Active" else "Free",
                    onClick = { if (!rewardUnlocked) onWatchRewardedInterstitial() }
                )
            }
        }
    }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Edit Display Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Display Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (nameInput.isNotBlank()) onUpdateName(nameInput.trim())
                    showEditName = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditName = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold))
        Text(label, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
    }
}

@Composable
private fun ProfileRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    trailingBadge: String? = null
) {
    val ex = LocalIMusicExtras.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ex.cardBg,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            if (trailingBadge != null) {
                Text(
                    trailingBadge,
                    style = MaterialTheme.typography.labelSmall.copy(color = tint, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
