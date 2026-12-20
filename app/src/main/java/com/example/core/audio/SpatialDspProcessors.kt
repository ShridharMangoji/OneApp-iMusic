package com.example.core.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Genuine real-time binaural HRTF-inspired spatializer:
 * - Interaural Time Difference (ITD) using fractional delay ring buffers (up to ~0.68ms)
 * - Interaural Level Difference (ILD) + frequency-dependent head shadow low-pass filter
 * - Front/back pinna presence notch shaping
 * - Early reflections comb/allpass room depth tank for externalized soundstage
 */
class HRTFProcessor {
    private val maxDelaySamples = 128
    private val delayBufL = FloatArray(maxDelaySamples)
    private val delayBufR = FloatArray(maxDelaySamples)
    private var delayWriteIdx = 0

    // Early reflections / virtual room depth buffer (~180ms max at 48kHz)
    private val reverbSize = 8192
    private val reverbBufL = FloatArray(reverbSize)
    private val reverbBufR = FloatArray(reverbSize)
    private var reverbIdx = 0

    private val headShadowL = OnePoleLowPass()
    private val headShadowR = OnePoleLowPass()
    private val rearFilterL = OnePoleLowPass()
    private val rearFilterR = OnePoleLowPass()

    private var sampleRate = 44100f

    // Smoothed parameters to avoid clicks when azimuth jumps
    private var smoothedSinAz = 0f
    private var smoothedCosAz = 1f

    fun setSampleRate(sr: Int) {
        if (sr > 0) sampleRate = sr.toFloat()
    }

    fun reset() {
        delayBufL.fill(0f)
        delayBufR.fill(0f)
        reverbBufL.fill(0f)
        reverbBufR.fill(0f)
        delayWriteIdx = 0
        reverbIdx = 0
        headShadowL.reset()
        headShadowR.reset()
        rearFilterL.reset()
        rearFilterR.reset()
        smoothedSinAz = 0f
        smoothedCosAz = 1f
    }

    /**
     * Renders a stereo frame at the target azimuth (radians: 0 = front, +PI/2 = right, PI = back, -PI/2 = left).
     * Zero heap allocations.
     */
    fun processBinaural(
        leftIn: Float,
        rightIn: Float,
        azimuthRad: Float,
        intensity: Float,
        depth: Float,
        smoothness: Float,
        out: FloatArray
    ) {
        val rawSin = sin(azimuthRad.toDouble()).toFloat()
        val rawCos = cos(azimuthRad.toDouble()).toFloat()

        // Parameter smoothing (higher smoothness = gentler glide)
        val glide = (0.002f + (1f - smoothness.coerceIn(0f, 1f)) * 0.015f)
        smoothedSinAz += (rawSin - smoothedSinAz) * glide
        smoothedCosAz += (rawCos - smoothedCosAz) * glide

        // Write incoming stereo into fractional ITD delay lines
        delayBufL[delayWriteIdx] = leftIn
        delayBufR[delayWriteIdx] = rightIn

        // Max Woodworth ITD ~ 0.65ms across human head
        val maxItdSamples = (0.00065f * sampleRate).coerceAtMost((maxDelaySamples - 4).toFloat())
        val itd = smoothedSinAz * maxItdSamples * intensity.coerceIn(0f, 1f)

        val delayL = (1.5f + if (itd > 0f) itd else 0f)
        val delayR = (1.5f + if (itd < 0f) -itd else 0f)

        val delayedL = readLinear(delayBufL, delayWriteIdx, delayL)
        val delayedR = readLinear(delayBufR, delayWriteIdx, delayR)
        delayWriteIdx = (delayWriteIdx + 1) and (maxDelaySamples - 1)

        // Slight cross-mix so stereo instruments feel positioned in 3D space rather than disappearing
        val crossFeed = 0.24f * intensity
        val srcL = delayedL * (1f - crossFeed) + delayedR * crossFeed
        val srcR = delayedR * (1f - crossFeed) + delayedL * crossFeed

        // Head-shadow ILD attenuation + frequency-dependent low-pass on far ear
        val ildAmt = intensity.coerceIn(0f, 1f) * 0.42f
        val gainL = (1f - (smoothedSinAz.coerceAtLeast(0f)) * ildAmt).coerceIn(0.42f, 1.15f)
        val gainR = (1f - ((-smoothedSinAz).coerceAtLeast(0f)) * ildAmt).coerceIn(0.42f, 1.15f)

        val farAlphaL = (1f - smoothedSinAz.coerceAtLeast(0f) * 0.72f * intensity).coerceIn(0.18f, 1f)
        val farAlphaR = (1f - (-smoothedSinAz).coerceAtLeast(0f) * 0.72f * intensity).coerceIn(0.18f, 1f)

        var binL = headShadowL.process(srcL, farAlphaL) * gainL
        var binR = headShadowR.process(srcR, farAlphaR) * gainR

        // Front / back pinna cue: rear azimuth softens high frequencies slightly & subtly dips presence
        val rearFactor = ((-smoothedCosAz).coerceAtLeast(0f)) * intensity
        if (rearFactor > 0.01f) {
            val rearL = rearFilterL.process(binL, 0.34f)
            val rearR = rearFilterR.process(binR, 0.34f)
            binL = binL * (1f - rearFactor * 0.45f) + rearL * (rearFactor * 0.45f)
            binR = binR * (1f - rearFactor * 0.45f) + rearR * (rearFactor * 0.45f)
        }

        // Early reflections & virtual room depth (cross-coupled Schroeder taps)
        val dAmt = (depth.coerceIn(0f, 1f) * 0.36f * intensity).coerceIn(0f, 0.42f)
        val tap1 = (0.021f * sampleRate).toInt().coerceIn(64, reverbSize - 1)
        val tap2 = (0.037f * sampleRate).toInt().coerceIn(128, reverbSize - 1)
        val tap3 = (0.059f * sampleRate).toInt().coerceIn(256, reverbSize - 1)

        val erL = 0.45f * reverbBufL[(reverbIdx - tap1) and (reverbSize - 1)] +
            0.35f * reverbBufR[(reverbIdx - tap2) and (reverbSize - 1)] +
            0.20f * reverbBufL[(reverbIdx - tap3) and (reverbSize - 1)]
        val erR = 0.45f * reverbBufR[(reverbIdx - tap1) and (reverbSize - 1)] +
            0.35f * reverbBufL[(reverbIdx - tap2) and (reverbSize - 1)] +
            0.20f * reverbBufR[(reverbIdx - tap3) and (reverbSize - 1)]

        // Write gently damped feedback into reflection tank
        reverbBufL[reverbIdx] = binL * 0.72f + erR * 0.34f
        reverbBufR[reverbIdx] = binR * 0.72f + erL * 0.34f
        reverbIdx = (reverbIdx + 1) and (reverbSize - 1)

        val wet = intensity.coerceIn(0f, 1f)
        val outL = binL * (1f - dAmt * 0.25f) + erL * dAmt
        val outR = binR * (1f - dAmt * 0.25f) + erR * dAmt

        out[0] = leftIn * (1f - wet) + outL * wet
        out[1] = rightIn * (1f - wet) + outR * wet
    }

    private fun readLinear(buffer: FloatArray, writeIdx: Int, delaySamples: Float): Float {
        val mask = buffer.size - 1
        val dInt = delaySamples.toInt()
        val frac = delaySamples - dInt
        val idx0 = (writeIdx - dInt) and mask
        val idx1 = (writeIdx - dInt - 1) and mask
        return buffer[idx0] * (1f - frac) + buffer[idx1] * frac
    }
}

/**
 * 3D Spatial Audio Processor:
 * Externalizes stereo image into a wide, deep virtual soundstage with optional head-tracking yaw.
 */
class SpatialAudioProcessor(private val hrtf: HRTFProcessor) {
    private val midSide = StereoWidthProcessor()
    private val tmp = FloatArray(2)
    private var sampleCount = 0L

    fun processFrame(
        leftIn: Float,
        rightIn: Float,
        sampleRate: Int,
        spatialIntensity: Float,
        soundstageWidth: Float,
        depth: Float,
        virtualDistance: Float,
        headYawRad: Float,
        out: FloatArray
    ) {
        // Gentle slow breathing sway keeps the 3D stage feeling holographic without spinning like 8D
        sampleCount++
        val subtleSway = sin(sampleCount.toDouble() * (2.0 * PI * 0.08 / sampleRate.coerceAtLeast(8000))).toFloat() * 0.22f
        val azimuth = headYawRad + subtleSway * spatialIntensity

        midSide.processFrame(leftIn, rightIn, 0.5f + soundstageWidth * 0.45f, 0f, tmp)
        val combinedDepth = (depth * 0.65f + virtualDistance * 0.35f).coerceIn(0f, 1f)
        hrtf.processBinaural(
            leftIn = tmp[0],
            rightIn = tmp[1],
            azimuthRad = azimuth,
            intensity = spatialIntensity,
            depth = combinedDepth,
            smoothness = 0.85f,
            out = out
        )

        // Subtle distance rolloff compensation
        val distScale = 1f - virtualDistance * 0.14f
        out[0] *= distScale
        out[1] *= distScale
    }
}

/**
 * 4D Immersive Audio Processor:
 * Combines dynamic surround movement with a bass-reactive envelope follower and optional haptic triggers.
 */
class DynamicAudioProcessor(private val hrtf: HRTFProcessor) {
    private val bassLp = OnePoleLowPass()
    private var envelope = 0f
    private var lfoPhase = 0.0
    private var lastHapticTimeMs = 0L
    private var onBassTransient: ((Float) -> Unit)? = null

    fun setHapticCallback(callback: ((Float) -> Unit)?) {
        onBassTransient = callback
    }

    fun reset() {
        bassLp.reset()
        envelope = 0f
        lfoPhase = 0.0
    }

    fun processFrame(
        leftIn: Float,
        rightIn: Float,
        sampleRate: Int,
        spatialIntensity: Float,
        bassIntensity: Float,
        movementIntensity: Float,
        effectSpeed: Float,
        hapticEnabled: Boolean,
        hapticIntensity: Float,
        out: FloatArray
    ): Float {
        // Low-frequency energy tracker for audio-reactive motion & haptics
        val mono = 0.5f * (leftIn + rightIn)
        val bassSample = bassLp.process(mono, 0.015f)
        val bassAbs = abs(bassSample)
        envelope = if (bassAbs > envelope) {
            envelope + (bassAbs - envelope) * 0.08f
        } else {
            envelope + (bassAbs - envelope) * 0.0005f
        }

        // Dynamic azimuth figure-eight sweep accelerated slightly by bass energy
        val hz = 0.08 + effectSpeed * 0.42 + envelope * 0.12 * movementIntensity
        lfoPhase += 2.0 * PI * hz / sampleRate.coerceAtLeast(8000)
        if (lfoPhase > 2.0 * PI) lfoPhase -= 2.0 * PI

        val az = (sin(lfoPhase) * (PI * 0.55) * movementIntensity).toFloat()
        val dynamicDepth = (0.45f + bassIntensity * 0.25f + envelope * 0.35f).coerceIn(0f, 1f)

        // Optional synchronized haptic pulse on strong bass kicks (rate-limited for battery/motor safety)
        if (hapticEnabled && bassAbs > 0.38f && envelope > 0.28f) {
            val now = System.currentTimeMillis()
            if (now - lastHapticTimeMs > 185L) {
                lastHapticTimeMs = now
                onBassTransient?.invoke((envelope * hapticIntensity).coerceIn(0.15f, 1f))
            }
        }

        hrtf.processBinaural(
            leftIn = leftIn,
            rightIn = rightIn,
            azimuthRad = az,
            intensity = (spatialIntensity * (0.85f + envelope * 0.25f)).coerceIn(0f, 1f),
            depth = dynamicDepth,
            smoothness = 0.72f,
            out = out
        )

        // Dynamic bass punch lift
        val bassBoost = 1f + bassIntensity * 0.22f * envelope
        out[0] = out[0] + bassSample * (bassBoost - 1f)
        out[1] = out[1] + bassSample * (bassBoost - 1f)
        return az
    }
}

/**
 * 8D Binaural Audio Processor:
 * Smooth continuous 360-degree binaural trajectory generator (NOT just left/right volume pan!).
 */
class BinauralAudioProcessor(private val hrtf: HRTFProcessor) {
    private val midSide = StereoWidthProcessor()
    private val tmp = FloatArray(2)
    private var phase = 0.0

    fun reset() {
        phase = 0.0
    }

    fun processFrame(
        leftIn: Float,
        rightIn: Float,
        sampleRate: Int,
        rotationSpeed01: Float,
        spatialIntensity: Float,
        movementDepth: Float,
        smoothness: Float,
        stereoWidth: Float,
        trajectoryOrdinal: Int,
        headYawRad: Float,
        out: FloatArray
    ): Float {
        // Speed maps to comfortable 0.04 Hz (25s orbit) up to 0.55 Hz (~1.8s orbit)
        val hz = 0.04 + rotationSpeed01.coerceIn(0f, 1f) * 0.51
        phase += 2.0 * PI * hz / sampleRate.coerceAtLeast(8000)
        if (phase > 2.0 * PI) phase -= 2.0 * PI

        val baseAz = when (trajectoryOrdinal) {
            0 -> phase.toFloat() // Clockwise 360°
            1 -> (-phase).toFloat() // Counterclockwise 360°
            2 -> (sin(phase) * PI * 0.52).toFloat() // Left <-> Right
            3 -> (-sin(phase) * PI * 0.52).toFloat() // Right <-> Left
            else -> ((1.0 - cos(phase)) * PI * 0.5).toFloat() // Front <-> Back sweep
        }
        val finalAz = baseAz + headYawRad

        midSide.processFrame(leftIn, rightIn, 0.5f + stereoWidth * 0.45f, 0f, tmp)
        hrtf.processBinaural(
            leftIn = tmp[0],
            rightIn = tmp[1],
            azimuthRad = finalAz,
            intensity = spatialIntensity,
            depth = movementDepth,
            smoothness = smoothness,
            out = out
        )
        return finalAz
    }
}
