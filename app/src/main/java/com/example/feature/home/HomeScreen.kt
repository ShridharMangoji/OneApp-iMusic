package com.example.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SpatialAudioOff
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ads.AdMobBannerSlot
import com.example.core.ads.AdMobNativeCard
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.AudioMode
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.AudioModeSelectorStrip
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.LocalIMusicExtras

@Composable
fun HomeScreen(
    songs: List<Song>,
    recentlyPlayed: List<Song>,
    recentlyAdded: List<Song>,
    favorites: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    activeMode: AudioMode,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onImportAudio: () -> Unit,
    onSelectMode: (AudioMode) -> Unit,
    onPlaySongList: (List<Song>, Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLibraryTab: (Int) -> Unit,
    onOpenStudio: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    val ex = LocalIMusicExtras.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(bottom = 148.dp)
    ) {
        // Top Header Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_imusic_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "iMusic",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.ExtraBold,
                        brush = Brush.horizontalGradient(listOf(ex.accentPink, ex.accentPurple, ex.accentCyan))
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("home_search_btn")) {
                    Icon(
                        Icons.Filled.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("home_settings_btn")) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Featured Hero Banner ("Good Vibes • Your Music • Your Mood")
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(178.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        if (songs.isNotEmpty()) {
                            onPlaySongList(songs, 0)
                            onOpenNowPlaying()
                        } else onImportAudio()
                    }
                    .testTag("home_hero_banner")
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_good_vibes),
                    contentDescription = "Featured music banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xE6080B1C),
                                    Color(0x88111832),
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
                    Column {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ex.accentPink.copy(alpha = 0.85f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "SPATIAL ${activeMode.shortLabel} ACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Good Vibes",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                        )
                        Text(
                            text = "Your Music • Your Mood",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.PlayArrow,
                                contentDescription = stringResource(R.string.cd_play),
                                tint = Color(0xFF080B1C),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (songs.isNotEmpty()) "${songs.size} tracks ready" else "Tap to import music",
                            style = MaterialTheme.typography.labelMedium.copy(color = Color.White.copy(alpha = 0.9f))
                        )
                    }
                }
            }
        }

        // Permission rationale card (if not granted yet)
        if (!hasAudioPermission) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = ex.cardBg,
                    border = BorderStroke(1.dp, ex.accentCyan.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(ex.accentCyan.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = ex.accentCyan)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Scan Device Music", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Allow audio permission to load your local MP3, FLAC & WAV songs.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ex.accentCyan,
                            modifier = Modifier
                                .clickable(onClick = onRequestPermission)
                                .testTag("grant_audio_perm_btn")
                        ) {
                            Text(
                                "Allow",
                                style = MaterialTheme.typography.labelLarge.copy(color = Color(0xFF080B1C)),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Live Spatial Audio Mode Strip right on Home Dashboard
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                AudioModeSelectorStrip(
                    activeMode = activeMode,
                    onSelectMode = onSelectMode,
                    showLabel = true
                )
            }
        }

        // Quick Access 4 Colorful Tiles
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickTile("Favorites", "${favorites.size}", Icons.Filled.Favorite, AccentPink, Modifier.weight(1f)) {
                        onOpenLibraryTab(6)
                    }
                    QuickTile("Playlists", "${playlists.size}", Icons.AutoMirrored.Filled.QueueMusic, AccentPurple, Modifier.weight(1f)) {
                        onOpenLibraryTab(3)
                    }
                    QuickTile("Artists", "${artists.size}", Icons.Filled.Person, AccentEmerald, Modifier.weight(1f)) {
                        onOpenLibraryTab(2)
                    }
                    QuickTile("Albums", "${albums.size}", Icons.Filled.Album, AccentCyan, Modifier.weight(1f)) {
                        onOpenLibraryTab(1)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioShortcutPill("Audio Studio", "2D • 3D • 4D • 8D", Icons.Filled.GraphicEq, ex.accentPink, Modifier.weight(1f), onOpenStudio)
                    StudioShortcutPill("Equalizer", "EQ & Bass Boost", Icons.Filled.Tune, ex.accentCyan, Modifier.weight(1f), onOpenEqualizer)
                }
            }
        }

        // Recently Played Section
        item {
            SectionHeader("Recently Played", "See All") { onOpenLibraryTab(7) }
            val displayRecent = recentlyPlayed.ifEmpty { songs.take(8) }
            if (displayRecent.isEmpty()) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    EmptyStateCard(
                        title = "Your library is quiet",
                        subtitle = "Grant audio permission or import a track to begin.",
                        actionLabel = "Import Audio",
                        onAction = onImportAudio
                    )
                }
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(displayRecent, key = { "recent_${it.id}" }) { song ->
                        SongHorizontalCard(song = song) {
                            val idx = displayRecent.indexOf(song)
                            onPlaySongList(displayRecent, idx)
                        }
                    }
                }
            }
        }

        // AdMob Banner Slot (collapses cleanly offline)
        item {
            AdMobBannerSlot(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }

        // Recently Added Section
        if (recentlyAdded.isNotEmpty()) {
            item {
                SectionHeader("Recently Added", "See All") { onOpenLibraryTab(8) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(recentlyAdded.take(10), key = { "added_${it.id}" }) { song ->
                        SongHorizontalCard(song = song) {
                            val idx = recentlyAdded.indexOf(song)
                            onPlaySongList(recentlyAdded, idx)
                        }
                    }
                }
            }
        }

        // Playlists Shelf
        if (playlists.isNotEmpty()) {
            item {
                SectionHeader("Your Playlists", "Manage") { onOpenLibraryTab(3) }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(playlists, key = { "pl_${it.id}" }) { pl ->
                        Surface(
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onOpenPlaylist(pl.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = ex.cardBg,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.img_playlist_headphones),
                                        contentDescription = pl.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${pl.songCount} songs",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Native Advanced Ad Card
        item {
            AdMobNativeCard(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
        }
    }
}

@Composable
private fun QuickTile(
    title: String,
    count: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(90.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(listOf(color, color.copy(alpha = 0.72f)))
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(26.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = count,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White.copy(alpha = 0.85f)
                    )
                )
            }
        }
    }
}

@Composable
private fun StudioShortcutPill(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ex = LocalIMusicExtras.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = ex.cardBg,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, actionText: String, onAction: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
            text = "$actionText ›",
            style = MaterialTheme.typography.labelLarge.copy(color = LocalIMusicExtras.current.accentCyan),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun SongHorizontalCard(song: Song, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .clickable(onClick = onClick)
    ) {
        AlbumArtImage(
            artworkUri = song.artworkUri,
            seedId = song.id,
            modifier = Modifier.size(120.dp),
            cornerRadius = 16.dp
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = song.title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
