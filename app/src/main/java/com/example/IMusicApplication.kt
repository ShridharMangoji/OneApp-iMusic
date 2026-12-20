package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.core.ads.AdMobManager
import com.example.core.audio.AudioEngineManager
import com.example.core.database.IMusicDatabase
import com.example.core.datastore.PreferencesManager
import com.example.core.media.DemoAudioSynthesizer
import com.example.core.media.LocalMusicScanner
import com.example.core.playback.PlaybackManager
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Lightweight Clean Architecture dependency graph injected from Application.
 */
class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val preferencesManager = PreferencesManager(context)
    val database = IMusicDatabase.getInstance(context)
    val scanner = LocalMusicScanner(context)
    val demoSynthesizer = DemoAudioSynthesizer(context)
    val repository = MusicRepository(database.dao(), scanner, demoSynthesizer, preferencesManager)
    val audioEngineManager = AudioEngineManager(context, preferencesManager)
    val adMobManager = AdMobManager(context)

    val playbackManager = PlaybackManager(
        context = context,
        preferencesManager = preferencesManager,
        onSongPlayed = { song, elapsedMs ->
            appScope.launch {
                repository.recordHistory(song.id, elapsedMs)
            }
        }
    )
}

class IMusicApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        container = AppContainer(this)
        container.adMobManager.initialize()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "imusic_playback",
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }
}
