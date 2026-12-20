package com.example.feature.library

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.common.FormatUtils
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.GenreItem
import com.example.domain.model.LibraryFolder
import com.example.domain.model.PlaybackState
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.domain.model.SortOrder
import com.example.ui.components.AlbumArtImage
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SongListRow
import com.example.ui.theme.LocalIMusicExtras

private val libraryCategories = listOf(
    "Songs", "Albums", "Artists", "Playlists", "Folders", "Genres", "Favorites", "Recent", "Added"
)

@Composable
fun LibraryScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    songs: List<Song>,
    favorites: List<Song>,
    recentlyPlayed: List<Song>,
    recentlyAdded: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    folders: List<LibraryFolder>,
    genres: List<GenreItem>,
    playbackState: PlaybackState,
    sortOrder: SortOrder,
    isScanning: Boolean,
    onChangeSort: (SortOrder) -> Unit,
    onRescan: () -> Unit,
    onImportAudio: () -> Unit,
    onOpenSearch: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onSongMore: (Song) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onCreatePlaylist: () -> Unit,
    onAddSelectedToPlaylist: (List<Long>) -> Unit
) {
    val ex = LocalIMusicExtras.current
    var sortMenuOpen by remember { mutableStateOf(false) }
    var multiSelectMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (multiSelectMode) {
                IconButton(onClick = {
                    multiSelectMode = false
                    selectedIds = emptySet()
                }) {
                    Icon(Icons.Filled.Close, contentDescription = "Exit multi-select")
                }
                Text(
                    "${selectedIds.size} selected",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    if (selectedIds.isNotEmpty()) {
                        onAddSelectedToPlaylist(selectedIds.toList())
                        multiSelectMode = false
                        selectedIds = emptySet()
                    }
                }) {
                    Icon(Icons.Filled.PlaylistAdd, contentDescription = "Add selected to playlist", tint = ex.accentPink)
                }
            } else {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onImportAudio, modifier = Modifier.testTag("lib_import_btn")) {
                    Icon(Icons.Filled.Add, contentDescription = "Import audio file", tint = ex.accentCyan)
                }
                IconButton(onClick = onRescan, modifier = Modifier.testTag("lib_rescan_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Rescan library", tint = MaterialTheme.colorScheme.onBackground)
                }
                Box {
                    IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.testTag("lib_sort_btn")) {
                        Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort order")
                    }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        order.label,
                                        fontWeight = if (order == sortOrder) FontWeight.Bold else FontWeight.Normal,
                                        color = if (order == sortOrder) ex.accentPink else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    onChangeSort(order)
                                    sortMenuOpen = false
                                }
                            )
                        }
                    }
                }
                IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("lib_search_btn")) {
                    Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search))
                }
            }
        }

        // Pill Category Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(libraryCategories) { idx, label ->
                val selected = idx == selectedTab
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (selected) ex.accentPink else ex.cardBg,
                    border = BorderStroke(1.dp, if (selected) ex.accentPink else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .clickable { onSelectTab(idx) }
                        .testTag("lib_tab_${label.lowercase()}")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Quick Multi-select toggle hint on Songs tab
        if (selectedTab in listOf(0, 6, 7, 8) && !multiSelectMode && songs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isScanning) "Scanning local storage…" else "${
                        when (selectedTab) {
                            6 -> favorites.size
                            7 -> recentlyPlayed.size
                            8 -> recentlyAdded.size
                            else -> songs.size
                        }
                    } tracks • ${sortOrder.label}",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Text(
                    "Multi-select",
                    style = MaterialTheme.typography.labelMedium.copy(color = ex.accentCyan),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { multiSelectMode = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Content List
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (selectedTab) {
                0 -> songItems(songs, playbackState, multiSelectMode, selectedIds,
                    onToggleSelect = { id -> selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id },
                    onPlay = { idx -> onPlaySongs(songs, idx) },
                    onMore = onSongMore,
                    emptyTitle = "No songs found",
                    emptySubtitle = "Import audio files or grant media permission to scan your device.",
                    onEmptyAction = onImportAudio
                )
                1 -> {
                    if (albums.isEmpty()) {
                        item { EmptyStateCard("No albums yet", "Scan local music to group albums automatically.") }
                    } else {
                        items(albums, key = { it.name }) { album ->
                            val albumSongs = songs.filter { it.album == album.name }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (albumSongs.isNotEmpty()) onPlaySongs(albumSongs, 0) },
                                shape = RoundedCornerShape(16.dp),
                                color = ex.cardBg
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    AlbumArtImage(album.artworkUri, album.name.hashCode().toLong(), Modifier.size(54.dp), 12.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(album.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${album.artist} • ${album.songCount} songs • ${FormatUtils.formatDurationHuman(album.totalDurationMs)}",
                                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                            maxLines = 1
                                        )
                                    }
                                    Icon(Icons.Filled.Album, contentDescription = null, tint = ex.accentCyan)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (artists.isEmpty()) {
                        item { EmptyStateCard("No artists yet", "Artists appear automatically from your local tracks.") }
                    } else {
                        items(artists, key = { it.name }) { artist ->
                            val artistSongs = songs.filter { it.artist == artist.name }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { if (artistSongs.isNotEmpty()) onPlaySongs(artistSongs, 0) },
                                shape = RoundedCornerShape(16.dp),
                                color = ex.cardBg
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(ex.accentPurple.copy(alpha = 0.25f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Person, contentDescription = null, tint = ex.accentPurple)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(artist.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                        Text(
                                            "${artist.songCount} songs • ${artist.albumCount} albums",
                                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable(onClick = onCreatePlaylist)
                                .testTag("create_playlist_btn"),
                            shape = RoundedCornerShape(16.dp),
                            color = ex.accentPink.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ex.accentPink.copy(alpha = 0.5f))
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(ex.accentPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Create playlist", tint = Color.White)
                                }
                                Spacer(Modifier.width(12.dp))
                                Text("Create New Playlist", style = MaterialTheme.typography.titleMedium.copy(color = Color.White))
                            }
                        }
                    }
                    items(playlists, key = { it.id }) { pl ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pl.id) },
                            shape = RoundedCornerShape(16.dp),
                            color = ex.cardBg
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ex.accentPurple.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = ex.accentPink)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(
                                        "${pl.songCount} songs • ${FormatUtils.formatDurationHuman(pl.totalDurationMs)}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    )
                                }
                            }
                        }
                    }
                }
                4 -> {
                    items(folders, key = { it.path }) { folder ->
                        val fSongs = songs.filter { it.folderPath == folder.path }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (fSongs.isNotEmpty()) onPlaySongs(fSongs, 0) },
                            shape = RoundedCornerShape(16.dp),
                            color = ex.cardBg
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Folder, contentDescription = null, tint = ex.accentCyan, modifier = Modifier.size(32.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(folder.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${folder.songCount} songs • ${folder.path}",
                                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                5 -> {
                    items(genres, key = { it.name }) { g ->
                        val gSongs = songs.filter { it.genre == g.name }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (gSongs.isNotEmpty()) onPlaySongs(gSongs, 0) },
                            shape = RoundedCornerShape(16.dp),
                            color = ex.cardBg
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = ex.accentPink)
                                Spacer(Modifier.width(12.dp))
                                Text(g.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    "${g.songCount} tracks",
                                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                                )
                            }
                        }
                    }
                }
                6 -> songItems(favorites, playbackState, multiSelectMode, selectedIds,
                    onToggleSelect = { id -> selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id },
                    onPlay = { idx -> onPlaySongs(favorites, idx) },
                    onMore = onSongMore,
                    emptyTitle = "No favorites yet",
                    emptySubtitle = "Tap the heart on any song to save it here."
                )
                7 -> songItems(recentlyPlayed, playbackState, multiSelectMode, selectedIds,
                    onToggleSelect = { id -> selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id },
                    onPlay = { idx -> onPlaySongs(recentlyPlayed, idx) },
                    onMore = onSongMore,
                    emptyTitle = "No listening history yet",
                    emptySubtitle = "Songs you play will appear here."
                )
                8 -> songItems(recentlyAdded, playbackState, multiSelectMode, selectedIds,
                    onToggleSelect = { id -> selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id },
                    onPlay = { idx -> onPlaySongs(recentlyAdded, idx) },
                    onMore = onSongMore,
                    emptyTitle = "Nothing added recently",
                    emptySubtitle = "Import audio files or rescan storage.",
                    onEmptyAction = onImportAudio
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.songItems(
    list: List<Song>,
    playbackState: PlaybackState,
    multiSelect: Boolean,
    selectedIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    onPlay: (Int) -> Unit,
    onMore: (Song) -> Unit,
    emptyTitle: String,
    emptySubtitle: String,
    onEmptyAction: (() -> Unit)? = null
) {
    if (list.isEmpty()) {
        item {
            EmptyStateCard(
                title = emptyTitle,
                subtitle = emptySubtitle,
                actionLabel = if (onEmptyAction != null) "Import Audio" else null,
                onAction = onEmptyAction,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
    } else {
        itemsIndexed(list, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
            val selected = song.id in selectedIds
            SongListRow(
                song = song,
                isCurrent = playbackState.currentSong?.id == song.id,
                isPlaying = playbackState.isPlaying,
                onClick = { if (multiSelect) onToggleSelect(song.id) else onPlay(idx) },
                onMoreClick = { onMore(song) },
                trailing = if (multiSelect) {
                    {
                        IconButton(onClick = { onToggleSelect(song.id) }) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = "Select",
                                tint = if (selected) Color(0xFFF000A8) else Color(0xFFA6AEC8)
                            )
                        }
                    }
                } else null
            )
        }
    }
}
