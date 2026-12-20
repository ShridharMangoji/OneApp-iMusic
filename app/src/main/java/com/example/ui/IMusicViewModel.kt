package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IMusicApplication
import com.example.core.database.AudioPresetEntity
import com.example.core.database.ListeningHistoryEntity
import com.example.core.database.LyricsEntity
import com.example.core.datastore.UserSettings
import com.example.domain.model.Album
import com.example.domain.model.Artist
import com.example.domain.model.AudioEngineState
import com.example.domain.model.AudioMode
import com.example.domain.model.DeviceAudioCapabilities
import com.example.domain.model.EqPreset
import com.example.domain.model.FourDPreset
import com.example.domain.model.GenreItem
import com.example.domain.model.LibraryFolder
import com.example.domain.model.ListeningStats
import com.example.domain.model.PlaybackState
import com.example.domain.model.Playlist
import com.example.domain.model.RotationTrajectory
import com.example.domain.model.Song
import com.example.domain.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class IMusicViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as IMusicApplication).container
    private val repository = container.repository
    private val prefs = container.preferencesManager
    val playbackManager = container.playbackManager
    val audioEngine = container.audioEngineManager
    val adMobManager = container.adMobManager

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _hasAudioPermission = MutableStateFlow(false)
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _rewardUnlockedPresets = MutableStateFlow(false)
    val rewardUnlockedPresets: StateFlow<Boolean> = _rewardUnlockedPresets.asStateFlow()

    val settings: StateFlow<UserSettings> = prefs.userSettings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserSettings()
    )

    val audioState: StateFlow<AudioEngineState> = audioEngine.state
    val playbackState: StateFlow<PlaybackState> = playbackManager.state
    val deviceCapabilities: StateFlow<DeviceAudioCapabilities> = audioEngine.deviceManager.capabilities

    val allSongs: StateFlow<List<Song>> = combine(repository.songs, settings) { list, st ->
        when (st.sortOrder) {
            SortOrder.TITLE -> list.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> list.sortedBy { it.artist.lowercase() }
            SortOrder.RECENTLY_ADDED -> list.sortedByDescending { it.dateAddedSec }
            SortOrder.DURATION -> list.sortedByDescending { it.durationMs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<Song>> = allSongs.map { list ->
        list.filter { it.isFavorite }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlists: StateFlow<List<Playlist>> = repository.playlists.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val historyEntities: StateFlow<List<ListeningHistoryEntity>> = repository.listeningHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val recentlyPlayed: StateFlow<List<Song>> = combine(historyEntities, allSongs) { hist, songs ->
        val songMap = songs.associateBy { it.id }
        hist.mapNotNull { songMap[it.songId] }.distinctBy { it.id }.take(16)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentlyAdded: StateFlow<List<Song>> = allSongs.map { list ->
        list.sortedByDescending { it.dateAddedSec }.take(16)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = allSongs.map { list ->
        list.groupBy { it.album }.map { (albumName, group) ->
            Album(
                name = albumName,
                artist = group.first().artist,
                artworkUri = group.firstOrNull { it.artworkUri != null }?.artworkUri,
                songCount = group.size,
                totalDurationMs = group.sumOf { it.durationMs }
            )
        }.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = allSongs.map { list ->
        list.groupBy { it.artist }.map { (artistName, group) ->
            Artist(
                name = artistName,
                songCount = group.size,
                albumCount = group.map { it.album }.distinct().size,
                artworkUri = group.firstOrNull { it.artworkUri != null }?.artworkUri
            )
        }.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<LibraryFolder>> = allSongs.map { list ->
        list.groupBy { it.folderPath }.map { (path, group) ->
            LibraryFolder(path = path, name = group.first().folderName, songCount = group.size)
        }.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreItem>> = allSongs.map { list ->
        list.groupBy { it.genre }.map { (genre, group) ->
            GenreItem(name = genre, songCount = group.size)
        }.sortedByDescending { it.songCount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<String>> = repository.searchHistory.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val customPresets: StateFlow<List<AudioPresetEntity>> = repository.customPresets.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val listeningStats: StateFlow<ListeningStats> = combine(
        allSongs,
        playlists,
        favorites,
        repository.totalListeningMs
    ) { songs, pls, favs, ms ->
        ListeningStats(
            totalSongs = songs.size,
            totalPlaylists = pls.size,
            totalFavorites = favs.size,
            totalListeningMs = ms
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ListeningStats())

    init {
        viewModelScope.launch {
            repository.favoriteIds.collect { favIds ->
                playbackManager.syncFavoriteFlag(favIds)
            }
        }
        viewModelScope.launch {
            settings.collect { st ->
                audioEngine.setVibrationMasterAllowed(st.vibrationEnabled)
            }
        }
        viewModelScope.launch {
            // Initial scan ensuring studio sample audio is ready if device has no local MP3s
            scanLibrary(silent = true)
            val st = prefs.userSettings.first()
            val songs = repository.songs.first()
            if (st.resumePlayback && songs.isNotEmpty()) {
                playbackManager.restoreLastQueueIfEmpty(songs, st.lastSongId, st.lastPositionMs)
            }
        }
    }

    fun onPermissionStatusChanged(granted: Boolean) {
        val wasGranted = _hasAudioPermission.value
        _hasAudioPermission.value = granted
        if (granted && !wasGranted) {
            scanLibrary(silent = false)
        }
    }

    fun scanLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            _isScanning.value = true
            val count = repository.scanAndSyncLibrary(includeDemoFallback = true)
            _isScanning.value = false
            if (!silent) {
                emitToast("Library synced: $count tracks available")
            }
        }
    }

    fun loadDemoStudioTracks() {
        viewModelScope.launch {
            repository.loadDemoStudioPack()
            emitToast("Studio spatial calibration tracks added")
        }
    }

    fun importAudioFile(uri: Uri) {
        viewModelScope.launch {
            val song = repository.importSafAudio(uri)
            if (song != null) {
                emitToast("Imported \"${song.title}\"")
                playSongs(listOf(song), 0)
            } else {
                emitToast("Could not read audio metadata")
            }
        }
    }

    fun playSongs(songs: List<Song>, startIndex: Int, shuffle: Boolean = false) {
        playbackManager.playSongList(songs, startIndex, shuffle)
    }

    fun playSongById(songId: Long) {
        val list = allSongs.value
        val idx = list.indexOfFirst { it.id == songId }
        if (idx >= 0) {
            playSongs(list, idx)
        }
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch { repository.toggleFavorite(songId) }
    }

    fun setAudioMode(mode: AudioMode) {
        audioEngine.setMode(mode)
        emitToast("Active Mode: ${mode.displayName}")
    }

    fun updateAudioState(transform: (AudioEngineState) -> AudioEngineState) {
        audioEngine.updateState(transform)
    }

    fun applyEqPreset(preset: EqPreset) {
        audioEngine.applyEqPreset(preset)
    }

    fun applyCustomEqPreset(preset: AudioPresetEntity) {
        val gains = preset.gainsCsv.split(",").mapNotNull { it.toFloatOrNull() }
        audioEngine.applyCustomEqPreset(preset.name, preset.is10Band, gains, preset.bassBoost, preset.trebleBoost)
        emitToast("Loaded preset: ${preset.name}")
    }

    fun saveCustomEqPreset(name: String) {
        if (name.isBlank()) return
        val st = audioState.value
        viewModelScope.launch {
            val gains = if (st.use10BandEq) st.eqGains10 else st.eqGains5
            repository.saveCustomPreset(name, st.use10BandEq, gains, st.bassBoostAmount, st.trebleBoost)
            emitToast("Saved EQ preset \"$name\"")
        }
    }

    fun deleteCustomEqPreset(id: Long) {
        viewModelScope.launch { repository.deleteCustomPreset(id) }
    }

    fun applyFourDPreset(preset: FourDPreset) {
        audioEngine.applyFourDPreset(preset)
        emitToast("4D Preset: ${preset.label}")
    }

    fun setTrajectory8D(trajectory: RotationTrajectory) {
        audioEngine.setTrajectory8D(trajectory)
    }

    fun resetAudioDefaults() {
        audioEngine.resetDefaults()
        emitToast("Audio DSP reset to defaults")
    }

    fun createPlaylist(name: String, desc: String = "") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, desc)
            emitToast("Created playlist \"$name\"")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(playlistId, newName)
            emitToast("Playlist renamed")
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            emitToast("Playlist deleted")
        }
    }

    fun addSongToPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repository.addSongToPlaylist(playlistId, songId)
            emitToast("Added to playlist")
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            repository.addSongsToPlaylist(playlistId, songIds)
            emitToast("Added ${songIds.size} songs to playlist")
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch { repository.removeSongFromPlaylist(playlistId, songId) }
    }

    fun reorderPlaylistSongs(playlistId: Long, orderedIds: List<Long>) {
        viewModelScope.launch { repository.reorderPlaylistSongs(playlistId, orderedIds) }
    }

    fun saveQueueAsPlaylist(name: String) {
        val q = playbackState.value.queue
        if (q.isEmpty() || name.isBlank()) return
        viewModelScope.launch {
            repository.saveQueueAsPlaylist(name, q)
            emitToast("Queue saved as \"$name\"")
        }
    }

    fun observePlaylistSongs(playlistId: Long): Flow<List<Song>> = repository.observePlaylistSongs(playlistId)
    fun observeLyrics(songId: Long): Flow<LyricsEntity?> = repository.observeLyrics(songId)

    fun saveLyrics(songId: Long, raw: String) {
        viewModelScope.launch {
            repository.saveLyrics(songId, raw)
            emitToast("Lyrics saved")
        }
    }

    fun deleteSong(songId: Long) {
        viewModelScope.launch {
            repository.deleteSongFromLibrary(songId)
            emitToast("Song removed from library")
        }
    }

    fun recordSearchQuery(query: String) {
        viewModelScope.launch { repository.addSearchQuery(query) }
    }

    fun deleteSearchQuery(query: String) {
        viewModelScope.launch { repository.deleteSearchQuery(query) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun clearListeningHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            emitToast("Listening history cleared")
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch { prefs.updateSettings(transform) }
    }

    fun unlockBonusPresets() {
        _rewardUnlockedPresets.value = true
        emitToast("Pro Spatial Presets unlocked for this session!")
    }

    fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }
}
