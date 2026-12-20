package com.example.core.audio

import kotlin.math.abs
import kotlin.math.tanh

/**
 * 5-band / 10-band ISO peaking equalizer processor using stereo biquad filters.
 */
class EqualizerProcessor {
    companion object {
        val FREQS_5 = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 14000.0)
        val LABELS_5 = arrayOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz")

        val FREQS_10 = doubleArrayOf(31.0, 62.0, 125.0, 250.0, 500.0, 1000.0, 2000.0, 4000.0, 8000.0, 16000.0)
        val LABELS_10 = arrayOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")
    }

    private val filters5 = Array(5) { StereoBiquadFilter() }
    private val filters10 = Array(10) { StereoBiquadFilter() }
    private var currentSampleRate = 44100.0
    private var enabled = true
    private var use10Band = false
    private val gains5 = DoubleArray(5)
    private val gains10 = DoubleArray(10)
    @Volatile private var dirty = true

    fun setSampleRate(sampleRate: Int) {
        if (sampleRate > 0 && sampleRate.toDouble() != currentSampleRate) {
            currentSampleRate = sampleRate.toDouble()
            dirty = true
        }
    }

    fun update(enabled: Boolean, use10Band: Boolean, g5: List<Float>, g10: List<Float>) {
        this.enabled = enabled
        this.use10Band = use10Band
        for (i in 0 until 5) gains5[i] = g5.getOrElse(i) { 0f }.coerceIn(-12f, 12f).toDouble()
        for (i in 0 until 10) gains10[i] = g10.getOrElse(i) { 0f }.coerceIn(-12f, 12f).toDouble()
        dirty = true
    }

    fun reset() {
        filters5.forEach { it.reset() }
        filters10.forEach { it.reset() }
    }

    private fun reconfigureIfNeeded() {
        if (!dirty) return
        dirty = false
        for (i in 0 until 5) {
            filters5[i].configurePeaking(currentSampleRate, FREQS_5[i], 1.15, gains5[i])
        }
        for (i in 0 until 10) {
            filters10[i].configurePeaking(currentSampleRate, FREQS_10[i], 1.45, gains10[i])
        }
    }

    fun processFrame(leftIn: Float, rightIn: Float, out: FloatArray) {
        if (!enabled) {
            out[0] = leftIn
            out[1] = rightIn
            return
        }
        reconfigureIfNeeded()
        var l = leftIn
        var r = rightIn
        if (use10Band) {
            for (i in 0 until 10) {
                if (abs(gains10[i]) > 0.05) {
                    l = filters10[i].processLeft(l)
                    r = filters10[i].processRight(r)
                }
            }
        } else {
            for (i in 0 until 5) {
                if (abs(gains5[i]) > 0.05) {
                    l = filters5[i].processLeft(l)
                    r = filters5[i].processRight(r)
                }
            }
        }
        out[0] = l
        out[1] = r
    }
}

/**
 * Low-shelf bass booster + high-shelf treble adjuster + soft-knee clipping guard.
 */
class BassProcessor {
    private val bassShelf = StereoBiquadFilter()
    private val trebleShelf = StereoBiquadFilter()
    private var sampleRate = 44100.0
    private var bassGainDb = 0.0
    private var trebleGainDb = 0.0
    @Volatile private var dirty = true

    fun setSampleRate(sr: Int) {
        if (sr > 0 && sr.toDouble() != sampleRate) {
            sampleRate = sr.toDouble()
            dirty = true
        }
    }

    fun update(bassBoostAmount01: Float, trebleBoostNeg1To1: Float) {
        val targetBass = (bassBoostAmount01.coerceIn(0f, 1.2f) * 9.0)
        val targetTreble = (trebleBoostNeg1To1.coerceIn(-1f, 1f) * 6.0)
        if (abs(targetBass - bassGainDb) > 0.08 || abs(targetTreble - trebleGainDb) > 0.08) {
            bassGainDb = targetBass
            trebleGainDb = targetTreble
            dirty = true
        }
    }

    fun reset() {
        bassShelf.reset()
        trebleShelf.reset()
    }

    fun processFrame(leftIn: Float, rightIn: Float, out: FloatArray) {
        if (dirty) {
            dirty = false
            bassShelf.configureLowShelf(sampleRate, 95.0, bassGainDb)
            trebleShelf.configureHighShelf(sampleRate, 8500.0, trebleGainDb)
        }
        var l = leftIn
        var r = rightIn
        if (bassGainDb > 0.1) {
            l = bassShelf.processLeft(l)
            r = bassShelf.processRight(r)
        }
        if (abs(trebleGainDb) > 0.1) {
            l = trebleShelf.processLeft(l)
            r = trebleShelf.processRight(r)
        }
        out[0] = l
        out[1] = r
    }

    /**
     * Soft-knee saturation limiter preventing harsh digital clipping.
     */
    fun applyClippingGuard(x: Float): Float {
        val ax = abs(x)
        return if (ax <= 0.85f) x else (0.85f + 0.14f * tanh(((ax - 0.85f) / 0.14f).toDouble()).toFloat()) * if (x >= 0f) 1f else -1f
    }
}

/**
 * Mid/Side stereo width scaler and L/R balance control.
 */
class StereoWidthProcessor {
    fun processFrame(leftIn: Float, rightIn: Float, width01: Float, balanceNeg1To1: Float, out: FloatArray) {
        // width01: 0.0 = mono, 0.5 = original stereo, 1.0+ = widened soundstage
        val sideGain = (width01 * 2.0f).coerceIn(0f, 2.2f)
        val mid = 0.5f * (leftIn + rightIn)
        val side = 0.5f * (leftIn - rightIn) * sideGain

        var l = mid + side
        var r = mid - side

        // Stereo balance using gentle constant-power taper
        val bal = balanceNeg1To1.coerceIn(-1f, 1f)
        if (bal > 0.005f) {
            l *= (1f - bal * 0.9f)
        } else if (bal < -0.005f) {
            r *= (1f + bal * 0.9f)
        }

        out[0] = l
        out[1] = r
    }
}
