package com.example.core.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Zero-allocation stereo Direct Form I biquad filter for real-time PCM DSP.
 */
class StereoBiquadFilter {
    private var b0 = 1.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var a1 = 0.0
    private var a2 = 0.0

    // Left state
    private var lx1 = 0.0
    private var lx2 = 0.0
    private var ly1 = 0.0
    private var ly2 = 0.0

    // Right state
    private var rx1 = 0.0
    private var rx2 = 0.0
    private var ry1 = 0.0
    private var ry2 = 0.0

    fun reset() {
        lx1 = 0.0; lx2 = 0.0; ly1 = 0.0; ly2 = 0.0
        rx1 = 0.0; rx2 = 0.0; ry1 = 0.0; ry2 = 0.0
    }

    fun configurePeaking(sampleRate: Double, freqHz: Double, q: Double, gainDb: Double) {
        val safeFreq = freqHz.coerceIn(20.0, sampleRate * 0.45)
        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * safeFreq / sampleRate
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / (2.0 * q.coerceAtLeast(0.1))

        val a0 = 1.0 + alpha / a
        b0 = (1.0 + alpha * a) / a0
        b1 = (-2.0 * cs) / a0
        b2 = (1.0 - alpha * a) / a0
        a1 = (-2.0 * cs) / a0
        a2 = (1.0 - alpha / a) / a0
    }

    fun configureLowShelf(sampleRate: Double, freqHz: Double, gainDb: Double) {
        val safeFreq = freqHz.coerceIn(30.0, sampleRate * 0.4)
        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * safeFreq / sampleRate
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / 2.0 * sqrt(2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val a0 = (a + 1.0) + (a - 1.0) * cs + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) - (a - 1.0) * cs + twoSqrtAAlpha)) / a0
        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cs)) / a0
        b2 = (a * ((a + 1.0) - (a - 1.0) * cs - twoSqrtAAlpha)) / a0
        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cs)) / a0
        a2 = ((a + 1.0) + (a - 1.0) * cs - twoSqrtAAlpha) / a0
    }

    fun configureHighShelf(sampleRate: Double, freqHz: Double, gainDb: Double) {
        val safeFreq = freqHz.coerceIn(500.0, sampleRate * 0.45)
        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * safeFreq / sampleRate
        val sn = sin(omega)
        val cs = cos(omega)
        val alpha = sn / 2.0 * sqrt(2.0)
        val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

        val a0 = (a + 1.0) - (a - 1.0) * cs + twoSqrtAAlpha
        b0 = (a * ((a + 1.0) + (a - 1.0) * cs + twoSqrtAAlpha)) / a0
        b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cs)) / a0
        b2 = (a * ((a + 1.0) + (a - 1.0) * cs - twoSqrtAAlpha)) / a0
        a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cs)) / a0
        a2 = ((a + 1.0) - (a - 1.0) * cs - twoSqrtAAlpha) / a0
    }

    fun processLeft(x: Float): Float {
        val xd = x.toDouble()
        val y = b0 * xd + b1 * lx1 + b2 * lx2 - a1 * ly1 - a2 * ly2
        lx2 = lx1; lx1 = xd; ly2 = ly1; ly1 = y
        return y.toFloat()
    }

    fun processRight(x: Float): Float {
        val xd = x.toDouble()
        val y = b0 * xd + b1 * rx1 + b2 * rx2 - a1 * ry1 - a2 * ry2
        rx2 = rx1; rx1 = xd; ry2 = ry1; ry1 = y
        return y.toFloat()
    }
}

/**
 * Simple one-pole low-pass filter used for head-shadowing ILD cues and smoothing.
 */
class OnePoleLowPass {
    private var state = 0f
    fun reset() { state = 0f }
    fun process(input: Float, alpha: Float): Float {
        state += alpha * (input - state)
        return state
    }
}
