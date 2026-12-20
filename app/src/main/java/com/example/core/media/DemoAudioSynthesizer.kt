package com.example.core.media

import android.content.Context
import android.net.Uri
import com.example.core.database.SongEntity
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Synthesizes 3 genuine, rich stereo 44.1kHz PCM WAV spatial calibration & demo tracks
 * inside app-private storage so users can immediately test live 2D, 3D, 4D, and 8D DSP
 * audio processing even on a fresh device or emulator without local MP3 files.
 */
class DemoAudioSynthesizer(private val context: Context) {

    private val sampleRate = 44100
    private val channels = 2

    fun ensureDemoTracks(): List<SongEntity> {
        val dir = File(context.filesDir, "imusic_studio_samples").apply { mkdirs() }
        val specs = listOf(
            TrackSpec(
                id = -101L,
                fileName = "dream_bigger_spatial.wav",
                title = "Dream Bigger (Spatial Mix)",
                artist = "Skyline Beats",
                album = "iMusic Spatial Studio",
                genre = "Electronic",
                durationSec = 32,
                bpm = 112f,
                baseFreqs = doubleArrayOf(220.0, 261.63, 329.63, 392.0) // Am7
            ),
            TrackSpec(
                id = -102L,
                fileName = "neon_horizon_8d.wav",
                title = "Neon Horizon (8D Calibration)",
                artist = "Aurora Synth",
                album = "iMusic Spatial Studio",
                genre = "Synthwave",
                durationSec = 32,
                bpm = 100f,
                baseFreqs = doubleArrayOf(174.61, 220.0, 261.63, 329.63) // Fmaj7
            ),
            TrackSpec(
                id = -103L,
                fileName = "deep_bass_4d.wav",
                title = "Midnight Pulse (4D Bass Test)",
                artist = "Neon Hearts",
                album = "iMusic Spatial Studio",
                genre = "Bass",
                durationSec = 32,
                bpm = 124f,
                baseFreqs = doubleArrayOf(196.0, 246.94, 293.66, 369.99) // Gmaj7
            )
        )

        return specs.map { spec ->
            val outFile = File(dir, spec.fileName)
            if (!outFile.exists() || outFile.length() < 44_100) {
                writeSynthWav(outFile, spec)
            }
            SongEntity(
                id = spec.id,
                title = spec.title,
                artist = spec.artist,
                album = spec.album,
                albumArtist = "iMusic Studio",
                genre = spec.genre,
                durationMs = spec.durationSec * 1000L,
                uri = Uri.fromFile(outFile).toString(),
                artworkUri = null,
                folderPath = dir.absolutePath,
                folderName = "Studio Samples",
                trackNumber = (-spec.id - 100).toInt(),
                mimeType = "audio/wav",
                sizeBytes = outFile.length(),
                dateAddedSec = System.currentTimeMillis() / 1000L,
                isDemoSample = true
            )
        }
    }

    private fun writeSynthWav(file: File, spec: TrackSpec) {
        val totalFrames = sampleRate * spec.durationSec
        val dataSize = totalFrames * channels * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(sampleRate * channels * 2)
            putShort((channels * 2).toShort())
            putShort(16) // bits per sample
            put("data".toByteArray())
            putInt(dataSize)
        }

        val beatDur = 60.0 / spec.bpm
        val chunkFrames = 4096
        val buf = ByteBuffer.allocate(chunkFrames * channels * 2).order(ByteOrder.LITTLE_ENDIAN)
        val arpPattern = intArrayOf(0, 1, 2, 3, 2, 1, 3, 0)

        FileOutputStream(file).use { fos ->
            fos.write(header.array())
            var frame = 0
            while (frame < totalFrames) {
                buf.clear()
                val end = (frame + chunkFrames).coerceAtMost(totalFrames)
                for (i in frame until end) {
                    val t = i.toDouble() / sampleRate
                    val barIdx = (t / (beatDur * 4.0)).toInt() % 4
                    val chordShift = when (barIdx) {
                        0 -> 1.0
                        1 -> 0.890898 // down whole step
                        2 -> 1.189207 // up minor third
                        else -> 0.793700 // down major third
                    }

                    // Warm detuned stereo pad chord
                    var padL = 0.0
                    var padR = 0.0
                    for (n in spec.baseFreqs.indices) {
                        val f = spec.baseFreqs[n] * chordShift
                        val pan = (n.toDouble() / (spec.baseFreqs.size - 1)) // 0..1
                        val env = 0.7 + 0.3 * sin(2.0 * PI * 0.15 * t + n)
                        val waveL = sin(2.0 * PI * f * 0.997 * t) * env
                        val waveR = sin(2.0 * PI * f * 1.003 * t + 0.4) * env
                        padL += waveL * (1.0 - pan * 0.45) * 0.11
                        padR += waveR * (0.55 + pan * 0.45) * 0.11
                    }

                    // Punchy sub-bass kick on each beat
                    val beatPos = t % beatDur
                    val kickEnv = exp(-beatPos * 14.0)
                    val kickFreq = 48.0 + 115.0 * exp(-beatPos * 28.0)
                    val kick = sin(2.0 * PI * kickFreq * beatPos) * kickEnv * 0.42

                    // Warm pulsing bassline
                    val bassFreq = spec.baseFreqs[0] * 0.5 * chordShift
                    val bassEnv = 0.4 + 0.6 * (1.0 - (beatPos / beatDur))
                    val bass = (sin(2.0 * PI * bassFreq * t) + 0.3 * sin(4.0 * PI * bassFreq * t)) * bassEnv * 0.16

                    // Stereo synth arpeggio moving cleanly L <-> R so spatial DSP shines
                    val stepDur = beatDur * 0.5
                    val stepIdx = (t / stepDur).toInt() % arpPattern.size
                    val stepPos = t % stepDur
                    val arpFreq = spec.baseFreqs[arpPattern[stepIdx]] * 2.0 * chordShift
                    val arpEnv = exp(-stepPos * 9.0)
                    val arpSig = (sin(2.0 * PI * arpFreq * t) + 0.25 * sin(6.0 * PI * arpFreq * t)) * arpEnv * 0.16
                    val arpPan = if (stepIdx % 2 == 0) 0.25 else 0.75

                    // Master gentle fade-in / fade-out
                    val fadeIn = (t / 1.5).coerceIn(0.0, 1.0)
                    val fadeOut = ((spec.durationSec - t) / 2.0).coerceIn(0.0, 1.0)
                    val master = fadeIn * fadeOut * 0.85

                    val outL = ((padL + kick + bass + arpSig * (1.0 - arpPan)) * master).coerceIn(-0.98, 0.98)
                    val outR = ((padR + kick + bass + arpSig * arpPan) * master).coerceIn(-0.98, 0.98)

                    buf.putShort((outL * 32767.0).toInt().toShort())
                    buf.putShort((outR * 32767.0).toInt().toShort())
                }
                fos.write(buf.array(), 0, buf.position())
                frame = end
            }
        }
    }

    private class TrackSpec(
        val id: Long,
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val genre: String,
        val durationSec: Int,
        val bpm: Float,
        val baseFreqs: DoubleArray
    )
}
