package com.example.domain.model

enum class AudioMode(
    val shortLabel: String,
    val displayName: String,
    val subtitle: String,
    val description: String
) {
    STEREO_2D(
        shortLabel = "2D",
        displayName = "2D Stereo",
        subtitle = "Original Sound",
        description = "Pure stereo imaging with equalizer, bass, treble, and balance controls."
    ),
    SPATIAL_3D(
        shortLabel = "3D",
        displayName = "3D Spatial",
        subtitle = "3D Sound",
        description = "HRTF-based binaural virtualization creating width, depth, and external soundstage."
    ),
    IMMERSIVE_4D(
        shortLabel = "4D",
        displayName = "4D Immersive",
        subtitle = "Dynamic Effects",
        description = "Dynamic surround motion, bass-reactive immersion, and optional synchronized haptics."
    ),
    BINAURAL_8D(
        shortLabel = "8D",
        displayName = "8D Binaural",
        subtitle = "360° Sound",
        description = "Smooth automated binaural trajectory rotating music around your head."
    )
}

enum class FourDPreset(
    val label: String,
    val spatialIntensity: Float,
    val bassIntensity: Float,
    val movementIntensity: Float,
    val effectSpeed: Float,
    val hapticIntensity: Float
) {
    CINEMA("Cinema", 0.85f, 0.72f, 0.50f, 0.30f, 0.55f),
    CONCERT("Concert", 0.90f, 0.58f, 0.42f, 0.36f, 0.40f),
    CLUB("Club", 0.70f, 0.92f, 0.80f, 0.72f, 0.85f),
    DEEP_BASS("Deep Bass", 0.60f, 1.00f, 0.35f, 0.25f, 0.90f),
    IMMERSIVE_SURROUND("Immersive Surround", 0.95f, 0.65f, 0.75f, 0.45f, 0.60f)
}

enum class RotationTrajectory(val label: String) {
    CLOCKWISE("Clockwise"),
    COUNTERCLOCKWISE("Counterclockwise"),
    LEFT_TO_RIGHT("Left ↔ Right"),
    RIGHT_TO_LEFT("Right ↔ Left"),
    FRONT_TO_BACK("Front ↔ Back")
}

enum class EqPreset(val label: String, val gains5: List<Float>, val gains10: List<Float>) {
    NORMAL("Normal", listOf(0f, 0f, 0f, 0f, 0f), listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    ROCK("Rock", listOf(4f, 2f, -1f, 3f, 4f), listOf(4f, 3f, 2f, 0f, -1f, 0f, 2f, 3.5f, 4f, 4f)),
    POP("Pop", listOf(-1f, 2f, 4f, 2f, -1f), listOf(-1f, 0f, 2f, 3.5f, 4f, 3f, 2f, 1f, 0f, -1f)),
    JAZZ("Jazz", listOf(3f, 2f, -1.5f, 2f, 3.5f), listOf(3f, 2.5f, 1.5f, 0f, -1.5f, 0f, 1.5f, 2.5f, 3f, 3.5f)),
    CLASSICAL("Classical", listOf(4f, 3f, -1.5f, 3f, 4f), listOf(4f, 3.5f, 2.5f, 0f, -1.5f, 0f, 2f, 3f, 4f, 4f)),
    DANCE("Dance", listOf(5f, 3.5f, 0f, 3f, 4.5f), listOf(5.5f, 4.5f, 3f, 1f, 0f, 1f, 2.5f, 3.5f, 4.5f, 4f)),
    HIP_HOP("Hip-Hop", listOf(5.5f, 4f, 0f, 1.5f, 3f), listOf(6f, 5f, 3.5f, 1.5f, 0f, 0f, 1f, 1.5f, 2.5f, 3f)),
    ELECTRONIC("Electronic", listOf(4.5f, 2.5f, -1f, 3.5f, 5f), listOf(5f, 4f, 2f, 0f, -1f, 1f, 2.5f, 4f, 5f, 4.5f)),
    VOCAL("Vocal", listOf(-2f, 0f, 4.5f, 3f, 0f), listOf(-2f, -1.5f, 0f, 2f, 4.5f, 4.5f, 3f, 1.5f, 0f, -1f)),
    ACOUSTIC("Acoustic", listOf(3f, 2f, 1f, 2.5f, 3f), listOf(3f, 2.5f, 1.5f, 0.5f, 1f, 1.5f, 2.5f, 3f, 3f, 2f))
}

data class AudioEngineState(
    val mode: AudioMode = AudioMode.STEREO_2D,
    val stereoBypass: Boolean = false,
    // 2D controls
    val stereoBalance: Float = 0f, // -1f..1f
    val trebleBoost: Float = 0f, // -1..1
    // 3D controls
    val spatialIntensity3D: Float = 0.70f,
    val soundstageWidth3D: Float = 0.75f,
    val depth3D: Float = 0.55f,
    val virtualDistance3D: Float = 0.45f,
    val headTrackingEnabled: Boolean = false,
    // 4D controls
    val fourDPreset: FourDPreset = FourDPreset.CINEMA,
    val spatialIntensity4D: Float = 0.80f,
    val bassIntensity4D: Float = 0.72f,
    val movementIntensity4D: Float = 0.60f,
    val effectSpeed4D: Float = 0.45f,
    val hapticSyncEnabled: Boolean = false,
    val hapticIntensity: Float = 0.55f,
    // 8D controls
    val rotationSpeed8D: Float = 0.40f,
    val spatialIntensity8D: Float = 0.82f,
    val movementDepth8D: Float = 0.72f,
    val smoothness8D: Float = 0.80f,
    val bassEnhancement8D: Float = 0.50f,
    val stereoWidth8D: Float = 0.85f,
    val trajectory8D: RotationTrajectory = RotationTrajectory.CLOCKWISE,
    // Equalizer
    val eqEnabled: Boolean = true,
    val use10BandEq: Boolean = false,
    val eqPresetName: String = EqPreset.NORMAL.label,
    val eqGains5: List<Float> = EqPreset.NORMAL.gains5,
    val eqGains10: List<Float> = EqPreset.NORMAL.gains10,
    val bassBoostEnabled: Boolean = true,
    val bassBoostAmount: Float = 0.45f,
    val virtualizerAmount: Float = 0.35f,
    // Live telemetry
    val activeAzimuthDeg: Float = 0f,
    val processingLatencyMs: Float = 0f,
    val isClippingGuardActive: Boolean = false
)

enum class ThemePreference(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

enum class RepeatModeState(val label: String) {
    OFF("Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

enum class SortOrder(val label: String) {
    TITLE("Title (A-Z)"),
    ARTIST("Artist"),
    RECENTLY_ADDED("Recently Added"),
    DURATION("Duration")
}

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumArtist: String = "",
    val genre: String = "Electronic",
    val durationMs: Long,
    val uri: String,
    val artworkUri: String? = null,
    val folderPath: String = "Music",
    val folderName: String = "Music",
    val trackNumber: Int = 0,
    val mimeType: String = "audio/mpeg",
    val sizeBytes: Long = 0L,
    val dateAddedSec: Long = 0L,
    val isDemoSample: Boolean = false,
    val isFavorite: Boolean = false
)

data class Album(
    val name: String,
    val artist: String,
    val artworkUri: String?,
    val songCount: Int,
    val totalDurationMs: Long
)

data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val artworkUri: String?
)

data class Playlist(
    val id: Long,
    val name: String,
    val description: String = "",
    val songCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val artworkUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class LibraryFolder(
    val path: String,
    val name: String,
    val songCount: Int
)

data class GenreItem(
    val name: String,
    val songCount: Int
)

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class AudioOutputDeviceInfo(
    val id: Int,
    val name: String,
    val typeLabel: String,
    val isHeadphones: Boolean,
    val isBluetooth: Boolean,
    val isSpatialCompatible: Boolean,
    val isActive: Boolean
)

data class DeviceAudioCapabilities(
    val activeDevice: AudioOutputDeviceInfo?,
    val availableDevices: List<AudioOutputDeviceInfo>,
    val nativeSpatializerSupported: Boolean,
    val nativeSpatializerEnabled: Boolean,
    val headTrackerSupported: Boolean,
    val headphoneRecommended: Boolean
)

data class PlaybackState(
    val currentSong: Song? = null,
    val queue: List<Song> = emptyList(),
    val queueIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isMiniPlayerDismissed: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeState = RepeatModeState.OFF,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int = 0,
    val sleepTimerFadeOut: Boolean = true
)

data class ListeningStats(
    val totalSongs: Int = 0,
    val totalPlaylists: Int = 0,
    val totalFavorites: Int = 0,
    val totalListeningMs: Long = 0L
)
