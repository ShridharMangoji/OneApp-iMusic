package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AudioEngineState
import com.example.domain.model.AudioMode
import com.example.domain.model.EqPreset
import com.example.domain.model.FourDPreset
import com.example.domain.model.RepeatModeState
import com.example.domain.model.RotationTrajectory
import com.example.domain.model.SortOrder
import com.example.domain.model.ThemePreference
import com.example.ui.theme.AccentThemeOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "imusic_prefs")

data class UserSettings(
    val displayName: String = "Music Lover",
    val themePreference: ThemePreference = ThemePreference.DARK,
    val accentOption: AccentThemeOption = AccentThemeOption.NEON_PINK,
    val albumArtBackdrop: Boolean = true,
    val animationsEnabled: Boolean = true,
    val rememberLastMode: Boolean = true,
    val defaultAudioMode: AudioMode = AudioMode.STEREO_2D,
    val resumePlayback: Boolean = true,
    val autoPlayNext: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val crossfadeEnabled: Boolean = true,
    val playbackSpeed: Float = 1.0f,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val excludedFolders: Set<String> = emptySet(),
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val sleepTimerFadeOut: Boolean = true,
    val language: String = "English",
    val lastSongId: Long = -1L,
    val lastPositionMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF
)

class PreferencesManager(private val context: Context) {

    private object Keys {
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val THEME = stringPreferencesKey("theme")
        val ACCENT = stringPreferencesKey("accent")
        val ALBUM_ART_BACKDROP = booleanPreferencesKey("album_art_backdrop")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val REMEMBER_LAST_MODE = booleanPreferencesKey("remember_last_mode")
        val DEFAULT_AUDIO_MODE = stringPreferencesKey("default_audio_mode")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val GAPLESS = booleanPreferencesKey("gapless")
        val CROSSFADE = booleanPreferencesKey("crossfade")
        val SPEED = floatPreferencesKey("speed")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SLEEP_FADE = booleanPreferencesKey("sleep_fade")
        val LANGUAGE = stringPreferencesKey("language")
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION = longPreferencesKey("last_position")
        val SHUFFLE = booleanPreferencesKey("shuffle")
        val REPEAT = stringPreferencesKey("repeat")

        // Audio DSP keys
        val AUDIO_MODE = stringPreferencesKey("audio_mode")
        val STEREO_BYPASS = booleanPreferencesKey("stereo_bypass")
        val STEREO_BALANCE = floatPreferencesKey("stereo_balance")
        val TREBLE_BOOST = floatPreferencesKey("treble_boost")
        val SPATIAL_3D = floatPreferencesKey("spatial_3d")
        val WIDTH_3D = floatPreferencesKey("width_3d")
        val DEPTH_3D = floatPreferencesKey("depth_3d")
        val DIST_3D = floatPreferencesKey("dist_3d")
        val HEAD_TRACK = booleanPreferencesKey("head_track")
        val FOUR_D_PRESET = stringPreferencesKey("four_d_preset")
        val SPATIAL_4D = floatPreferencesKey("spatial_4d")
        val BASS_4D = floatPreferencesKey("bass_4d")
        val MOVE_4D = floatPreferencesKey("move_4d")
        val SPEED_4D = floatPreferencesKey("speed_4d")
        val HAPTIC_SYNC = booleanPreferencesKey("haptic_sync")
        val HAPTIC_INTENSITY = floatPreferencesKey("haptic_intensity")
        val SPEED_8D = floatPreferencesKey("speed_8d")
        val SPATIAL_8D = floatPreferencesKey("spatial_8d")
        val DEPTH_8D = floatPreferencesKey("depth_8d")
        val SMOOTH_8D = floatPreferencesKey("smooth_8d")
        val BASS_8D = floatPreferencesKey("bass_8d")
        val WIDTH_8D = floatPreferencesKey("width_8d")
        val TRAJECTORY_8D = stringPreferencesKey("trajectory_8d")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_10_BAND = booleanPreferencesKey("eq_10_band")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_GAINS_5 = stringPreferencesKey("eq_gains_5")
        val EQ_GAINS_10 = stringPreferencesKey("eq_gains_10")
        val BASS_ENABLED = booleanPreferencesKey("bass_enabled")
        val BASS_AMOUNT = floatPreferencesKey("bass_amount")
        val VIRTUALIZER = floatPreferencesKey("virtualizer")
    }

    val userSettings: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            displayName = p[Keys.DISPLAY_NAME] ?: "Music Lover",
            themePreference = p[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                ?: ThemePreference.DARK,
            accentOption = p[Keys.ACCENT]?.let { runCatching { AccentThemeOption.valueOf(it) }.getOrNull() }
                ?: AccentThemeOption.NEON_PINK,
            albumArtBackdrop = p[Keys.ALBUM_ART_BACKDROP] ?: true,
            animationsEnabled = p[Keys.ANIMATIONS] ?: true,
            rememberLastMode = p[Keys.REMEMBER_LAST_MODE] ?: true,
            defaultAudioMode = p[Keys.DEFAULT_AUDIO_MODE]?.let { runCatching { AudioMode.valueOf(it) }.getOrNull() }
                ?: AudioMode.STEREO_2D,
            resumePlayback = p[Keys.RESUME_PLAYBACK] ?: true,
            autoPlayNext = p[Keys.AUTO_PLAY_NEXT] ?: true,
            gaplessPlayback = p[Keys.GAPLESS] ?: true,
            crossfadeEnabled = p[Keys.CROSSFADE] ?: true,
            playbackSpeed = p[Keys.SPEED] ?: 1.0f,
            sortOrder = p[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.TITLE,
            excludedFolders = p[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
            vibrationEnabled = p[Keys.VIBRATION] ?: true,
            sleepTimerFadeOut = p[Keys.SLEEP_FADE] ?: true,
            language = p[Keys.LANGUAGE] ?: "English",
            lastSongId = p[Keys.LAST_SONG_ID] ?: -1L,
            lastPositionMs = p[Keys.LAST_POSITION] ?: 0L,
            isShuffleEnabled = p[Keys.SHUFFLE] ?: false,
            repeatMode = p[Keys.REPEAT]?.let { runCatching { RepeatModeState.valueOf(it) }.getOrNull() }
                ?: RepeatModeState.OFF
        )
    }

    val audioEngineState: Flow<AudioEngineState> = context.dataStore.data.map { p ->
        val remember = p[Keys.REMEMBER_LAST_MODE] ?: true
        val fallbackMode = p[Keys.DEFAULT_AUDIO_MODE]?.let { runCatching { AudioMode.valueOf(it) }.getOrNull() }
            ?: AudioMode.STEREO_2D
        val mode = if (remember) {
            p[Keys.AUDIO_MODE]?.let { runCatching { AudioMode.valueOf(it) }.getOrNull() } ?: fallbackMode
        } else fallbackMode

        AudioEngineState(
            mode = mode,
            stereoBypass = p[Keys.STEREO_BYPASS] ?: false,
            stereoBalance = p[Keys.STEREO_BALANCE] ?: 0f,
            trebleBoost = p[Keys.TREBLE_BOOST] ?: 0f,
            spatialIntensity3D = p[Keys.SPATIAL_3D] ?: 0.70f,
            soundstageWidth3D = p[Keys.WIDTH_3D] ?: 0.75f,
            depth3D = p[Keys.DEPTH_3D] ?: 0.55f,
            virtualDistance3D = p[Keys.DIST_3D] ?: 0.45f,
            headTrackingEnabled = p[Keys.HEAD_TRACK] ?: false,
            fourDPreset = p[Keys.FOUR_D_PRESET]?.let { runCatching { FourDPreset.valueOf(it) }.getOrNull() }
                ?: FourDPreset.CINEMA,
            spatialIntensity4D = p[Keys.SPATIAL_4D] ?: 0.80f,
            bassIntensity4D = p[Keys.BASS_4D] ?: 0.72f,
            movementIntensity4D = p[Keys.MOVE_4D] ?: 0.60f,
            effectSpeed4D = p[Keys.SPEED_4D] ?: 0.45f,
            hapticSyncEnabled = p[Keys.HAPTIC_SYNC] ?: false,
            hapticIntensity = p[Keys.HAPTIC_INTENSITY] ?: 0.55f,
            rotationSpeed8D = p[Keys.SPEED_8D] ?: 0.40f,
            spatialIntensity8D = p[Keys.SPATIAL_8D] ?: 0.82f,
            movementDepth8D = p[Keys.DEPTH_8D] ?: 0.72f,
            smoothness8D = p[Keys.SMOOTH_8D] ?: 0.80f,
            bassEnhancement8D = p[Keys.BASS_8D] ?: 0.50f,
            stereoWidth8D = p[Keys.WIDTH_8D] ?: 0.85f,
            trajectory8D = p[Keys.TRAJECTORY_8D]?.let { runCatching { RotationTrajectory.valueOf(it) }.getOrNull() }
                ?: RotationTrajectory.CLOCKWISE,
            eqEnabled = p[Keys.EQ_ENABLED] ?: true,
            use10BandEq = p[Keys.EQ_10_BAND] ?: false,
            eqPresetName = p[Keys.EQ_PRESET] ?: EqPreset.NORMAL.label,
            eqGains5 = parseFloatList(p[Keys.EQ_GAINS_5], EqPreset.NORMAL.gains5),
            eqGains10 = parseFloatList(p[Keys.EQ_GAINS_10], EqPreset.NORMAL.gains10),
            bassBoostEnabled = p[Keys.BASS_ENABLED] ?: true,
            bassBoostAmount = p[Keys.BASS_AMOUNT] ?: 0.45f,
            virtualizerAmount = p[Keys.VIRTUALIZER] ?: 0.35f
        )
    }

    suspend fun saveAudioEngineState(state: AudioEngineState) {
        context.dataStore.edit { p ->
            p[Keys.AUDIO_MODE] = state.mode.name
            p[Keys.STEREO_BYPASS] = state.stereoBypass
            p[Keys.STEREO_BALANCE] = state.stereoBalance
            p[Keys.TREBLE_BOOST] = state.trebleBoost
            p[Keys.SPATIAL_3D] = state.spatialIntensity3D
            p[Keys.WIDTH_3D] = state.soundstageWidth3D
            p[Keys.DEPTH_3D] = state.depth3D
            p[Keys.DIST_3D] = state.virtualDistance3D
            p[Keys.HEAD_TRACK] = state.headTrackingEnabled
            p[Keys.FOUR_D_PRESET] = state.fourDPreset.name
            p[Keys.SPATIAL_4D] = state.spatialIntensity4D
            p[Keys.BASS_4D] = state.bassIntensity4D
            p[Keys.MOVE_4D] = state.movementIntensity4D
            p[Keys.SPEED_4D] = state.effectSpeed4D
            p[Keys.HAPTIC_SYNC] = state.hapticSyncEnabled
            p[Keys.HAPTIC_INTENSITY] = state.hapticIntensity
            p[Keys.SPEED_8D] = state.rotationSpeed8D
            p[Keys.SPATIAL_8D] = state.spatialIntensity8D
            p[Keys.DEPTH_8D] = state.movementDepth8D
            p[Keys.SMOOTH_8D] = state.smoothness8D
            p[Keys.BASS_8D] = state.bassEnhancement8D
            p[Keys.WIDTH_8D] = state.stereoWidth8D
            p[Keys.TRAJECTORY_8D] = state.trajectory8D.name
            p[Keys.EQ_ENABLED] = state.eqEnabled
            p[Keys.EQ_10_BAND] = state.use10BandEq
            p[Keys.EQ_PRESET] = state.eqPresetName
            p[Keys.EQ_GAINS_5] = state.eqGains5.joinToString(",")
            p[Keys.EQ_GAINS_10] = state.eqGains10.joinToString(",")
            p[Keys.BASS_ENABLED] = state.bassBoostEnabled
            p[Keys.BASS_AMOUNT] = state.bassBoostAmount
            p[Keys.VIRTUALIZER] = state.virtualizerAmount
        }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        context.dataStore.edit { p ->
            val current = UserSettings(
                displayName = p[Keys.DISPLAY_NAME] ?: "Music Lover",
                themePreference = p[Keys.THEME]?.let { runCatching { ThemePreference.valueOf(it) }.getOrNull() }
                    ?: ThemePreference.DARK,
                accentOption = p[Keys.ACCENT]?.let { runCatching { AccentThemeOption.valueOf(it) }.getOrNull() }
                    ?: AccentThemeOption.NEON_PINK,
                albumArtBackdrop = p[Keys.ALBUM_ART_BACKDROP] ?: true,
                animationsEnabled = p[Keys.ANIMATIONS] ?: true,
                rememberLastMode = p[Keys.REMEMBER_LAST_MODE] ?: true,
                defaultAudioMode = p[Keys.DEFAULT_AUDIO_MODE]?.let { runCatching { AudioMode.valueOf(it) }.getOrNull() }
                    ?: AudioMode.STEREO_2D,
                resumePlayback = p[Keys.RESUME_PLAYBACK] ?: true,
                autoPlayNext = p[Keys.AUTO_PLAY_NEXT] ?: true,
                gaplessPlayback = p[Keys.GAPLESS] ?: true,
                crossfadeEnabled = p[Keys.CROSSFADE] ?: true,
                playbackSpeed = p[Keys.SPEED] ?: 1.0f,
                sortOrder = p[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                    ?: SortOrder.TITLE,
                excludedFolders = p[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
                notificationsEnabled = p[Keys.NOTIFICATIONS] ?: true,
                vibrationEnabled = p[Keys.VIBRATION] ?: true,
                sleepTimerFadeOut = p[Keys.SLEEP_FADE] ?: true,
                language = p[Keys.LANGUAGE] ?: "English",
                lastSongId = p[Keys.LAST_SONG_ID] ?: -1L,
                lastPositionMs = p[Keys.LAST_POSITION] ?: 0L,
                isShuffleEnabled = p[Keys.SHUFFLE] ?: false,
                repeatMode = p[Keys.REPEAT]?.let { runCatching { RepeatModeState.valueOf(it) }.getOrNull() }
                    ?: RepeatModeState.OFF
            )
            val updated = transform(current)
            p[Keys.DISPLAY_NAME] = updated.displayName
            p[Keys.THEME] = updated.themePreference.name
            p[Keys.ACCENT] = updated.accentOption.name
            p[Keys.ALBUM_ART_BACKDROP] = updated.albumArtBackdrop
            p[Keys.ANIMATIONS] = updated.animationsEnabled
            p[Keys.REMEMBER_LAST_MODE] = updated.rememberLastMode
            p[Keys.DEFAULT_AUDIO_MODE] = updated.defaultAudioMode.name
            p[Keys.RESUME_PLAYBACK] = updated.resumePlayback
            p[Keys.AUTO_PLAY_NEXT] = updated.autoPlayNext
            p[Keys.GAPLESS] = updated.gaplessPlayback
            p[Keys.CROSSFADE] = updated.crossfadeEnabled
            p[Keys.SPEED] = updated.playbackSpeed
            p[Keys.SORT_ORDER] = updated.sortOrder.name
            p[Keys.EXCLUDED_FOLDERS] = updated.excludedFolders
            p[Keys.NOTIFICATIONS] = updated.notificationsEnabled
            p[Keys.VIBRATION] = updated.vibrationEnabled
            p[Keys.SLEEP_FADE] = updated.sleepTimerFadeOut
            p[Keys.LANGUAGE] = updated.language
            p[Keys.LAST_SONG_ID] = updated.lastSongId
            p[Keys.LAST_POSITION] = updated.lastPositionMs
            p[Keys.SHUFFLE] = updated.isShuffleEnabled
            p[Keys.REPEAT] = updated.repeatMode.name
        }
    }

    suspend fun saveLastPlayback(songId: Long, positionMs: Long) {
        context.dataStore.edit { p ->
            p[Keys.LAST_SONG_ID] = songId
            p[Keys.LAST_POSITION] = positionMs
        }
    }

    private fun parseFloatList(raw: String?, fallback: List<Float>): List<Float> {
        if (raw.isNullOrBlank()) return fallback
        val parsed = raw.split(",").mapNotNull { it.toFloatOrNull() }
        return if (parsed.size == fallback.size) parsed else fallback
    }
}
