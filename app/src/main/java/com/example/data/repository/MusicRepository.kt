package com.example.data.repository

import android.net.Uri
import com.example.core.database.AudioPresetEntity
import com.example.core.database.FavoriteEntity
import com.example.core.database.IMusicDao
import com.example.core.database.ListeningHistoryEntity
import com.example.core.database.LyricsEntity
import com.example.core.database.PlaylistEntity
import com.example.core.database.PlaylistSongCrossRef
import com.example.core.database.SearchHistoryEntity
import com.example.core.database.SongEntity
import com.example.core.datastore.PreferencesManager
import com.example.core.media.DemoAudioSynthesizer
import com.example.core.media.LocalMusicScanner
import com.example.core.media.LrcParser
import com.example.domain.model.Playlist
import com.example.domain.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MusicRepository(
    private val dao: IMusicDao,
    private val scanner: LocalMusicScanner,
    private val demoSynthesizer: DemoAudioSynthesizer,
    private val preferencesManager: PreferencesManager
) {

    val favoriteIds: Flow<Set<Long>> = dao.observeFavoriteIds().map { it.toSet() }

    val songs: Flow<List<Song>> = combine(dao.observeAllSongs(), favoriteIds) { entities, favs ->
        entities.map { it.toDomain(it.id in favs) }
    }

    val playlists: Flow<List<Playlist>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistRefs(),
        dao.observeAllSongs()
    ) { entities, refs, songEntities ->
        val songMap = songEntities.associateBy { it.id }
        val grouped = refs.groupBy { it.playlistId }
        entities.map { p ->
            val pRefs = grouped[p.id].orEmpty()
            val pSongs = pRefs.mapNotNull { songMap[it.songId] }
            Playlist(
                id = p.id,
                name = p.name,
                description = p.description,
                songCount = pSongs.size,
                totalDurationMs = pSongs.sumOf { it.durationMs },
                artworkUri = p.artworkUri ?: pSongs.firstOrNull { it.artworkUri != null }?.artworkUri,
                createdAt = p.createdAt
            )
        }
    }

    val listeningHistory: Flow<List<ListeningHistoryEntity>> = dao.observeListeningHistory()
    val totalListeningMs: Flow<Long> = dao.observeTotalListeningMs()
    val searchHistory: Flow<List<String>> = dao.observeSearchHistory()
    val customPresets: Flow<List<AudioPresetEntity>> = dao.observeCustomPresets()

    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> = combine(
        dao.observePlaylistSongIds(playlistId),
        songs
    ) { ids, allSongs ->
        val map = allSongs.associateBy { it.id }
        ids.mapNotNull { map[it] }
    }

    fun observeLyrics(songId: Long): Flow<LyricsEntity?> = dao.observeLyrics(songId)

    suspend fun scanAndSyncLibrary(includeDemoFallback: Boolean = true): Int = withContext(Dispatchers.IO) {
        val settings = preferencesManager.userSettings.first()
        val localSongs = scanner.scanDeviceAudio(settings.excludedFolders)
        if (localSongs.isNotEmpty()) {
            dao.upsertSongs(localSongs)
            dao.removeMissingLocalSongs(localSongs.map { it.id })
        } else {
            dao.clearAllLocalSongs()
        }
        val currentCount = dao.getAllSongsOnce().size
        if (includeDemoFallback && currentCount == 0) {
            val demoTracks = demoSynthesizer.ensureDemoTracks()
            dao.upsertSongs(demoTracks)
        }
        // Seed a default "My Favorites" playlist on very first run if none exist
        if (dao.observePlaylists().first().isEmpty()) {
            dao.insertPlaylist(
                PlaylistEntity(
                    name = "Spatial Favorites",
                    description = "Handpicked tracks for 3D, 4D & 8D listening"
                )
            )
        }
        dao.getAllSongsOnce().size
    }

    suspend fun loadDemoStudioPack() = withContext(Dispatchers.IO) {
        val demoTracks = demoSynthesizer.ensureDemoTracks()
        dao.upsertSongs(demoTracks)
        // Add demo tracks to first playlist if empty
        val existingPlaylists = dao.observePlaylists().first()
        val firstPlaylist = existingPlaylists.firstOrNull()
        if (firstPlaylist != null && dao.observePlaylistSongIds(firstPlaylist.id).first().isEmpty()) {
            demoTracks.forEachIndexed { idx, s ->
                dao.addSongToPlaylist(PlaylistSongCrossRef(firstPlaylist.id, s.id, idx))
            }
        }
    }

    suspend fun importSafAudio(uri: Uri): Song? = withContext(Dispatchers.IO) {
        val entity = scanner.importFromSafUri(uri) ?: return@withContext null
        dao.upsertSongs(listOf(entity))
        entity.toDomain(dao.isFavorite(entity.id))
    }

    suspend fun toggleFavorite(songId: Long) {
        if (dao.isFavorite(songId)) dao.removeFavorite(songId)
        else dao.addFavorite(FavoriteEntity(songId))
    }

    suspend fun createPlaylist(name: String, description: String = ""): Long {
        return dao.insertPlaylist(PlaylistEntity(name = name.trim(), description = description.trim()))
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        val existing = dao.observePlaylist(playlistId).first() ?: return
        dao.updatePlaylist(existing.copy(name = newName.trim()))
    }

    suspend fun deletePlaylist(playlistId: Long) = dao.deletePlaylist(playlistId)

    suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val pos = dao.getNextPlaylistPosition(playlistId)
        dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, songId, pos))
    }

    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        var pos = dao.getNextPlaylistPosition(playlistId)
        songIds.forEach { id ->
            dao.addSongToPlaylist(PlaylistSongCrossRef(playlistId, id, pos++))
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        dao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        dao.clearPlaylistSongs(playlistId)
        dao.replacePlaylistSongs(
            orderedSongIds.mapIndexed { idx, id ->
                PlaylistSongCrossRef(playlistId, id, idx)
            }
        )
    }

    suspend fun saveQueueAsPlaylist(name: String, songs: List<Song>): Long {
        val pid = createPlaylist(name, "Saved playback queue")
        addSongsToPlaylist(pid, songs.map { it.id })
        return pid
    }

    suspend fun deleteSongFromLibrary(songId: Long) = dao.deleteSongById(songId)

    suspend fun recordHistory(songId: Long, listenedMs: Long) {
        dao.insertHistory(ListeningHistoryEntity(songId = songId, listenedMs = listenedMs))
    }

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun addSearchQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) dao.upsertSearchQuery(SearchHistoryEntity(trimmed))
    }

    suspend fun deleteSearchQuery(query: String) = dao.deleteSearchQuery(query)
    suspend fun clearSearchHistory() = dao.clearSearchHistory()

    suspend fun saveCustomPreset(name: String, is10Band: Boolean, gains: List<Float>, bass: Float, treble: Float) {
        dao.insertCustomPreset(
            AudioPresetEntity(
                name = name.trim(),
                is10Band = is10Band,
                gainsCsv = gains.joinToString(","),
                bassBoost = bass,
                trebleBoost = treble
            )
        )
    }

    suspend fun deleteCustomPreset(id: Long) = dao.deleteCustomPreset(id)

    suspend fun saveLyrics(songId: Long, rawContent: String) {
        dao.upsertLyrics(
            LyricsEntity(
                songId = songId,
                content = rawContent.trim(),
                isSyncedLrc = LrcParser.looksLikeLrc(rawContent)
            )
        )
    }

    private fun SongEntity.toDomain(isFav: Boolean) = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumArtist = albumArtist,
        genre = genre,
        durationMs = durationMs,
        uri = uri,
        artworkUri = artworkUri,
        folderPath = folderPath,
        folderName = folderName,
        trackNumber = trackNumber,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        isDemoSample = isDemoSample,
        isFavorite = isFav
    )
}
