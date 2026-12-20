package com.example.core.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.core.datastore.PreferencesManager
import com.example.domain.model.PlaybackState
import com.example.domain.model.RepeatModeState
import com.example.domain.model.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * UI-lifecycle-independent playback manager wrapping Media3 MediaController,
 * queue operations, sleep timer (with gradual fade-out), and listening history callbacks.
 */
class PlaybackManager(
    private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val onSongPlayed: (Song, Long) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controller: MediaController? = null
    private var sleepTimerJob: Job? = null
    private var lastSavedSongId = -1L
    private var lastTrackStartMs = 0L

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var queueSongs: MutableList<Song> = mutableListOf()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(
                isPlaying = isPlaying,
                isMiniPlayerDismissed = if (isPlaying) false else _state.value.isMiniPlayerDismissed
            )
            if (isPlaying) {
                lastTrackStartMs = System.currentTimeMillis()
            } else {
                recordElapsedListening()
                persistCurrentPosition()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            recordElapsedListening()
            syncCurrentIndexFromPlayer()
            lastTrackStartMs = System.currentTimeMillis()
            persistCurrentPosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                val dur = controller?.duration?.takeIf { it > 0 } ?: _state.value.currentSong?.durationMs ?: 0L
                _state.value = _state.value.copy(durationMs = dur)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.value = _state.value.copy(isShuffleEnabled = shuffleModeEnabled)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            val mapped = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> RepeatModeState.ONE
                Player.REPEAT_MODE_ALL -> RepeatModeState.ALL
                else -> RepeatModeState.OFF
            }
            _state.value = _state.value.copy(repeatMode = mapped)
        }
    }

    init {
        connectController()
        // Smooth progress ticker on Main thread while playing
        scope.launch {
            while (true) {
                delay(250L)
                val c = controller ?: continue
                if (c.isPlaying || c.playbackState == Player.STATE_READY) {
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    val dur = c.duration.takeIf { it > 0 } ?: _state.value.durationMs
                    if (pos != _state.value.positionMs || dur != _state.value.durationMs) {
                        _state.value = _state.value.copy(positionMs = pos, durationMs = dur)
                    }
                }
            }
        }
    }

    private fun connectController() {
        val token = SessionToken(context, ComponentName(context, IMusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                try {
                    val mc = future.get()
                    controller = mc
                    mc.addListener(playerListener)
                    syncCurrentIndexFromPlayer()
                    // Apply pending queue if user tapped Play before service connected
                    if (queueSongs.isNotEmpty() && mc.mediaItemCount == 0) {
                        val idx = _state.value.queueIndex.coerceIn(0, queueSongs.lastIndex)
                        mc.setMediaItems(queueSongs.map { it.toMediaItem() }, idx, _state.value.positionMs)
                        mc.prepare()
                        if (_state.value.isPlaying) mc.play()
                    }
                } catch (_: Exception) {
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playSongList(songs: List<Song>, startIndex: Int, shuffle: Boolean = false) {
        if (songs.isEmpty()) return
        queueSongs = songs.toMutableList()
        val safeIdx = startIndex.coerceIn(0, songs.lastIndex)
        val song = songs[safeIdx]
        _state.value = _state.value.copy(
            queue = queueSongs.toList(),
            queueIndex = safeIdx,
            currentSong = song,
            durationMs = song.durationMs,
            positionMs = 0L,
            isPlaying = true,
            isMiniPlayerDismissed = false,
            isShuffleEnabled = shuffle
        )
        val c = controller
        if (c != null) {
            c.volume = 1f
            c.shuffleModeEnabled = shuffle
            c.setMediaItems(queueSongs.map { it.toMediaItem() }, safeIdx, 0L)
            c.prepare()
            c.play()
        }
        lastSavedSongId = song.id
        lastTrackStartMs = System.currentTimeMillis()
        onSongPlayed(song, 1000L)
        persistCurrentPosition()
    }

    fun restoreLastQueueIfEmpty(songs: List<Song>, lastSongId: Long, lastPosMs: Long) {
        if (queueSongs.isNotEmpty() || songs.isEmpty()) return
        val idx = songs.indexOfFirst { it.id == lastSongId }.takeIf { it >= 0 } ?: 0
        queueSongs = songs.toMutableList()
        val song = songs[idx]
        _state.value = _state.value.copy(
            queue = queueSongs.toList(),
            queueIndex = idx,
            currentSong = song,
            durationMs = song.durationMs,
            positionMs = lastPosMs.coerceIn(0L, song.durationMs.coerceAtLeast(0L)),
            isPlaying = false
        )
        controller?.let { c ->
            c.setMediaItems(queueSongs.map { it.toMediaItem() }, idx, lastPosMs.coerceAtLeast(0L))
            c.prepare()
        }
    }

    fun togglePlayPause() {
        val c = controller
        if (c == null) {
            if (_state.value.queue.isNotEmpty()) {
                _state.value = _state.value.copy(isPlaying = !_state.value.isPlaying)
            }
            return
        }
        c.volume = 1f
        if (c.isPlaying) {
            c.pause()
        } else {
            if (c.mediaItemCount == 0 && queueSongs.isNotEmpty()) {
                val idx = _state.value.queueIndex.coerceIn(0, queueSongs.lastIndex)
                c.setMediaItems(queueSongs.map { it.toMediaItem() }, idx, _state.value.positionMs)
                c.prepare()
            }
            c.play()
        }
    }

    fun next() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) {
            c.seekToNextMediaItem()
            c.play()
        } else if (queueSongs.isNotEmpty()) {
            c.seekTo(0, 0L)
            c.play()
        }
    }

    fun previous() {
        val c = controller ?: return
        if (c.currentPosition > 3500L) {
            c.seekTo(0L)
        } else if (c.hasPreviousMediaItem()) {
            c.seekToPreviousMediaItem()
            c.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = _state.value.durationMs.coerceAtLeast(1L)
        val clamped = positionMs.coerceIn(0L, dur)
        controller?.seekTo(clamped)
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun toggleShuffle() {
        val next = !_state.value.isShuffleEnabled
        controller?.shuffleModeEnabled = next
        _state.value = _state.value.copy(isShuffleEnabled = next)
        scope.launch { preferencesManager.updateSettings { it.copy(isShuffleEnabled = next) } }
    }

    fun cycleRepeatMode() {
        val next = when (_state.value.repeatMode) {
            RepeatModeState.OFF -> RepeatModeState.ALL
            RepeatModeState.ALL -> RepeatModeState.ONE
            RepeatModeState.ONE -> RepeatModeState.OFF
        }
        controller?.repeatMode = when (next) {
            RepeatModeState.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeState.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeState.ONE -> Player.REPEAT_MODE_ONE
        }
        _state.value = _state.value.copy(repeatMode = next)
        scope.launch { preferencesManager.updateSettings { it.copy(repeatMode = next) } }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        controller?.setPlaybackSpeed(safe)
        _state.value = _state.value.copy(playbackSpeed = safe)
        scope.launch { preferencesManager.updateSettings { it.copy(playbackSpeed = safe) } }
    }

    fun addToQueueEnd(song: Song) {
        if (queueSongs.isEmpty()) {
            playSongList(listOf(song), 0)
            return
        }
        queueSongs.add(song)
        controller?.addMediaItem(song.toMediaItem())
        _state.value = _state.value.copy(queue = queueSongs.toList())
    }

    fun playNext(song: Song) {
        if (queueSongs.isEmpty()) {
            playSongList(listOf(song), 0)
            return
        }
        val insertIdx = (_state.value.queueIndex + 1).coerceIn(0, queueSongs.size)
        queueSongs.add(insertIdx, song)
        controller?.addMediaItem(insertIdx, song.toMediaItem())
        _state.value = _state.value.copy(queue = queueSongs.toList())
    }

    fun removeFromQueue(index: Int) {
        if (index !in queueSongs.indices) return
        queueSongs.removeAt(index)
        controller?.removeMediaItem(index)
        syncCurrentIndexFromPlayer()
        _state.value = _state.value.copy(queue = queueSongs.toList())
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in queueSongs.indices || toIndex !in queueSongs.indices || fromIndex == toIndex) return
        val item = queueSongs.removeAt(fromIndex)
        queueSongs.add(toIndex, item)
        controller?.moveMediaItem(fromIndex, toIndex)
        syncCurrentIndexFromPlayer()
        _state.value = _state.value.copy(queue = queueSongs.toList())
    }

    fun clearQueue() {
        queueSongs.clear()
        controller?.clearMediaItems()
        _state.value = _state.value.copy(queue = emptyList(), queueIndex = -1, currentSong = null, isPlaying = false)
    }

    fun dismissMiniPlayer() {
        controller?.pause()
        _state.value = _state.value.copy(isMiniPlayerDismissed = true, isPlaying = false)
    }

    fun startSleepTimer(minutes: Int, fadeOut: Boolean) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            controller?.volume = 1f
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0, sleepTimerFadeOut = fadeOut)
            return
        }
        val totalSec = minutes * 60
        _state.value = _state.value.copy(sleepTimerRemainingSec = totalSec, sleepTimerFadeOut = fadeOut)
        sleepTimerJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0) {
                delay(1000L)
                remaining--
                if (fadeOut && remaining in 1..20) {
                    controller?.volume = (remaining / 20f).coerceIn(0.05f, 1f)
                }
                _state.value = _state.value.copy(sleepTimerRemainingSec = remaining)
            }
            controller?.pause()
            controller?.volume = 1f
            _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
        }
    }

    fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        controller?.volume = 1f
        _state.value = _state.value.copy(sleepTimerRemainingSec = 0)
    }

    fun syncFavoriteFlag(favoriteIds: Set<Long>) {
        val curr = _state.value.currentSong?.let { it.copy(isFavorite = it.id in favoriteIds) }
        val q = _state.value.queue.map { it.copy(isFavorite = it.id in favoriteIds) }
        queueSongs = q.toMutableList()
        _state.value = _state.value.copy(currentSong = curr, queue = q)
    }

    private fun syncCurrentIndexFromPlayer() {
        val c = controller ?: return
        val idx = c.currentMediaItemIndex
        val song = queueSongs.getOrNull(idx)
        _state.value = _state.value.copy(
            queue = queueSongs.toList(),
            queueIndex = if (song != null) idx else -1,
            currentSong = song,
            durationMs = c.duration.takeIf { it > 0 } ?: song?.durationMs ?: 0L,
            positionMs = c.currentPosition.coerceAtLeast(0L)
        )
        if (song != null) {
            lastSavedSongId = song.id
        }
    }

    private fun recordElapsedListening() {
        val song = _state.value.currentSong ?: return
        if (lastTrackStartMs > 0L) {
            val delta = (System.currentTimeMillis() - lastTrackStartMs).coerceIn(0L, 600_000L)
            if (delta > 3000L) onSongPlayed(song, delta)
            lastTrackStartMs = 0L
        }
    }

    private fun persistCurrentPosition() {
        val songId = _state.value.currentSong?.id ?: return
        val pos = controller?.currentPosition ?: _state.value.positionMs
        scope.launch { preferencesManager.saveLastPlayback(songId, pos) }
    }

    private fun Song.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri?.let { Uri.parse(it) })
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun release() {
        sleepTimerJob?.cancel()
        persistCurrentPosition()
        controller?.release()
        controller = null
    }
}
