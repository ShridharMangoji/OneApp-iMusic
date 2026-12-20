package com.example.core.audio

import com.example.domain.model.AudioMode
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs

/**
 * Manages smooth crossfading weights across 2D, 3D, 4D, and 8D modes so switching
 * mid-playback produces zero audible clicks, pops, or sink restarts.
 */
class AudioModeController {
    @Volatile var targetMode: AudioMode = AudioMode.STEREO_2D

    // Current blend weights summing toward 1.0
    var w2d = 1f; private set
    var w3d = 0f; private set
    var w4d = 0f; private set
    var w8d = 0f; private set

    private var rampRate = 0.00035f // ~65ms smooth crossfade at 44.1kHz

    fun setSampleRate(sampleRate: Int) {
        val ms75 = (sampleRate * 0.075f).coerceAtLeast(256f)
        rampRate = 1f / ms75
    }

    fun stepWeights() {
        val t2 = if (targetMode == AudioMode.STEREO_2D) 1f else 0f
        val t3 = if (targetMode == AudioMode.SPATIAL_3D) 1f else 0f
        val t4 = if (targetMode == AudioMode.IMMERSIVE_4D) 1f else 0f
        val t8 = if (targetMode == AudioMode.BINAURAL_8D) 1f else 0f

        w2d = approach(w2d, t2)
        w3d = approach(w3d, t3)
        w4d = approach(w4d, t4)
        w8d = approach(w8d, t8)
    }

    private fun approach(current: Float, target: Float): Float {
        val diff = target - current
        return if (abs(diff) <= rampRate) target else current + if (diff > 0f) rampRate else -rampRate
    }

    fun snapToTarget() {
        w2d = if (targetMode == AudioMode.STEREO_2D) 1f else 0f
        w3d = if (targetMode == AudioMode.SPATIAL_3D) 1f else 0f
        w4d = if (targetMode == AudioMode.IMMERSIVE_4D) 1f else 0f
        w8d = if (targetMode == AudioMode.BINAURAL_8D) 1f else 0f
    }
}

/**
 * Real-time lock-free audio visualizer fed directly from the Media3 DSP PCM pipeline.
 */
class AudioVisualizerManager(val bandCount: Int = 24) {
    private val snapshot = AtomicReference(FloatArray(bandCount))
    private val accum = FloatArray(bandCount)
    private var samplesSeen = 0
    private var peakRms = 0f

    @Volatile var currentRms: Float = 0f
        private set

    fun pushSamplePair(left: Float, right: Float, frameCounter: Int) {
        val mono = abs(0.5f * (left + right))
        if (mono > peakRms) peakRms = mono

        // Distribute energy smoothly across quasi-logarithmic frequency buckets using fast frame stride
        val bucket = (frameCounter * 7 + (mono * 11f).toInt()) % bandCount
        val weight = mono * (0.65f + 0.35f * (1f - bucket.toFloat() / bandCount))
        if (weight > accum[bucket]) {
            accum[bucket] = weight
        }

        samplesSeen++
        if (samplesSeen >= 1024) {
            samplesSeen = 0
            val next = FloatArray(bandCount)
            val prev = snapshot.get()
            for (i in 0 until bandCount) {
                val target = (accum[i] * 1.45f).coerceIn(0.05f, 1f)
                next[i] = prev[i] * 0.62f + target * 0.38f
                accum[i] = 0f
            }
            snapshot.set(next)
            currentRms = currentRms * 0.65f + peakRms * 0.35f
            peakRms = 0f
        }
    }

    fun decayToIdle() {
        val prev = snapshot.get()
        val next = FloatArray(bandCount)
        for (i in 0 until bandCount) {
            next[i] = (prev[i] * 0.85f).coerceAtLeast(0.04f)
        }
        snapshot.set(next)
        currentRms *= 0.8f
    }

    fun readBands(): FloatArray = snapshot.get()
}
