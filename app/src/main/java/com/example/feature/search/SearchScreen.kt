package com.example.feature.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.GenreItem
import com.example.domain.model.LibraryFolder
import com.example.domain.model.PlaybackState
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SongListRow
import com.example.ui.theme.LocalIMusicExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    songs: List<Song>,
    albums: List<Album>,
    artists: List<Artist>,
    playlists: List<Playlist>,
    folders: List<LibraryFolder>,
    genres: List<GenreItem>,
    searchHistory: List<String>,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onRecordQuery: (String) -> Unit,
    onDeleteHistoryQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPlaySongs: (List<Song>, Int) -> Unit,
    onAddToQueue: (Song) -> Unit,
    onOpenPlaylist: (Long) -> Unit
) {
    val ex = LocalIMusicExtras.current
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matchedSongs = remember(q, songs) {
        if (q.isEmpty()) emptyList() else songs.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q) ||
                it.genre.lowercase().contains(q) ||
                it.folderName.lowercase().contains(q)
        }
    }
    val matchedAlbums = remember(q, albums) {
        if (q.isEmpty()) emptyList() else albums.filter { it.name.lowercase().contains(q) || it.artist.lowercase().contains(q) }
    }
    val matchedArtists = remember(q, artists) {
        if (q.isEmpty()) emptyList() else artists.filter { it.name.lowercase().contains(q) }
    }
    val matchedPlaylists = remember(q, playlists) {
        if (q.isEmpty()) emptyList() else playlists.filter { it.name.lowercase().contains(q) }
    }
    val matchedFolders = remember(q, folders) {
        if (q.isEmpty()) emptyList() else folders.filter { it.name.lowercase().contains(q) }
    }
    val suggestedTags = remember(artists, genres) {
        (genres.map { it.name } + artists.map { it.name }).distinct().take(8)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Header + search bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
            Text("Search", style = MaterialTheme.typography.headlineMedium)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search songs, artists, albums, folders…") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ex.accentCyan) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = ex.cardBg,
                unfocusedContainerColor = ex.cardBg,
                focusedBorderColor = ex.accentPink,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input")
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 148.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (q.isEmpty()) {
                if (suggestedTags.isNotEmpty()) {
                    item {
                        Text("Suggested from Library", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            suggestedTags.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = ex.cardBg,
                                    border = BorderStroke(1.dp, ex.accentPurple.copy(alpha = 0.45f)),
                                    modifier = Modifier.clickable {
                                        query = tag
                                        onRecordQuery(tag)
                                    }
                                ) {
                                    Text(
                                        tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (searchHistory.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Searches", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = onClearHistory) { Text("Clear", color = ex.accentPink) }
                        }
                    }
                    itemsIndexed(searchHistory) { _, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { query = item }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(10.dp))
                            Text(item, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeleteHistoryQuery(item) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove history item", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                if (songs.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Top Library Tracks", style = MaterialTheme.typography.titleMedium)
                    }
                    itemsIndexed(songs.take(8), key = { _, s -> "top_${s.id}" }) { idx, song ->
                        SongListRow(
                            song = song,
                            isCurrent = playbackState.currentSong?.id == song.id,
                            isPlaying = playbackState.isPlaying,
                            onClick = { onPlaySongs(songs, idx) },
                            onMoreClick = {},
                            trailing = {
                                IconButton(onClick = { onAddToQueue(song) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "Add to queue", tint = ex.accentCyan)
                                }
                            }
                        )
                    }
                }
            } else {
                val total = matchedSongs.size + matchedAlbums.size + matchedArtists.size + matchedPlaylists.size + matchedFolders.size
                if (total == 0) {
                    item {
                        EmptyStateCard(
                            title = "No matches for \"$query\"",
                            subtitle = "Try another song title, artist, album, genre, or folder name."
                        )
                    }
                } else {
                    if (matchedSongs.isNotEmpty()) {
                        item { Text("Songs (${matchedSongs.size})", style = MaterialTheme.typography.titleMedium) }
                        itemsIndexed(matchedSongs, key = { _, s -> "ms_${s.id}" }) { idx, song ->
                            SongListRow(
                                song = song,
                                isCurrent = playbackState.currentSong?.id == song.id,
                                isPlaying = playbackState.isPlaying,
                                onClick = {
                                    onRecordQuery(query)
                                    onPlaySongs(matchedSongs, idx)
                                },
                                onMoreClick = {},
                                trailing = {
                                    IconButton(onClick = { onAddToQueue(song) }) {
                                        Icon(Icons.Filled.Add, contentDescription = "Add to queue", tint = ex.accentCyan)
                                    }
                                }
                            )
                        }
                    }
                    if (matchedArtists.isNotEmpty()) {
                        item { Text("Artists (${matchedArtists.size})", style = MaterialTheme.typography.titleMedium) }
                        itemsIndexed(matchedArtists) { _, a ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ex.cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val list = songs.filter { it.artist == a.name }
                                        if (list.isNotEmpty()) { onRecordQuery(query); onPlaySongs(list, 0) }
                                    }
                            ) {
                                Text(
                                    "${a.name} • ${a.songCount} songs",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    if (matchedAlbums.isNotEmpty()) {
                        item { Text("Albums (${matchedAlbums.size})", style = MaterialTheme.typography.titleMedium) }
                        itemsIndexed(matchedAlbums) { _, al ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ex.cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val list = songs.filter { it.album == al.name }
                                        if (list.isNotEmpty()) { onRecordQuery(query); onPlaySongs(list, 0) }
                                    }
                            ) {
                                Text(
                                    "${al.name} • ${al.artist}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    if (matchedPlaylists.isNotEmpty()) {
                        item { Text("Playlists (${matchedPlaylists.size})", style = MaterialTheme.typography.titleMedium) }
                        itemsIndexed(matchedPlaylists) { _, pl ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ex.cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onRecordQuery(query); onOpenPlaylist(pl.id) }
                            ) {
                                Text(
                                    "${pl.name} • ${pl.songCount} songs",
                                    style = MaterialTheme.typography.titleSmall.copy(color = Color.White),
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                    if (matchedFolders.isNotEmpty()) {
                        item { Text("Folders (${matchedFolders.size})", style = MaterialTheme.typography.titleMedium) }
                        itemsIndexed(matchedFolders) { _, f ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ex.cardBg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val list = songs.filter { it.folderPath == f.path }
                                        if (list.isNotEmpty()) onPlaySongs(list, 0)
                                    }
                            ) {
                                Text(
                                    "${f.name} • ${f.songCount} tracks",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
