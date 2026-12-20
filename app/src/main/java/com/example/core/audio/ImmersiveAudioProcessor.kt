package com.example.core.audio

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import com.example.domain.model.AudioEngineState
import com.example.domain.model.AudioMode
import java.nio.ByteBuffer
import kotlin.math.PI
import kotlin.math.abs

/**
 * Real-time continuously active Media3 AudioProcessor powering ONEAPP: iMusic.
 *
 * DSP PROCESSING ORDER (Stereo PCM 16-bit LE):
 * 1. Normalize 16-bit PCM samples to float [-1.0, 1.0]
 * 2. Equalizer stage (5-band or 10-band biquad peaking filters)
 * 3. Bass & Treble stage (low-shelf + high-shelf biquad filters)
 * 4. Stereo Width & Balance stage (Mid/Side imaging)
 * 5. Mode-specific spatial rendering (crossfaded via AudioModeController with zero clicks):
 *    - 2D Stereo: faithful pass-through
 *    - 3D Spatial: HRTF ITD/ILD + early reflections + soundstage width
 *    - 4D Immersive: dynamic surround motion + bass envelope + optional haptic callback
 *    - 8D Binaural: smooth 360° binaural trajectory oscillator
 * 6. Soft-knee clipping guard & real-time AudioVisualizerManager spectrum snapshot
 * 7. Re-encode back to 16-bit PCM LE
 *
 * Because this processor remains permanently attached inside ExoPlayer's DefaultAudioSink,
 * switching 2D -> 3D -> 4D -> 8D happens live without restarting playback or losing position.
 */
@OptIn(UnstableApi::class)
class ImmersiveAudioProcessor(
    val visualizerManager: AudioVisualizerManager,
    hapticCallback: ((Float) -> Unit)? = null
) : BaseAudioProcessor() {

    private val modeController = AudioModeController()
    private val eqProcessor = EqualizerProcessor()
    private val bassProcessor = BassProcessor()
    private val stereoWidthProcessor = StereoWidthProcessor()
    private val hrtf3D = HRTFProcessor()
    private val hrtf4D = HRTFProcessor()
    private val hrtf8D = HRTFProcessor()
    private val spatial3D = SpatialAudioProcessor(hrtf3D)
    private val dynamic4D = DynamicAudioProcessor(hrtf4D)
    private val binaural8D = BinauralAudioProcessor(hrtf8D)

    // Pre-allocated scratch arrays (zero heap allocations inside queueInput)
    private val eqOut = FloatArray(2)
    private val bassOut = FloatArray(2)
    private val widthOut = FloatArray(2)
    private val out3d = FloatArray(2)
    private val out4d = FloatArray(2)
    private val out8d = FloatArray(2)

    @Volatile private var engineState: AudioEngineState = AudioEngineState()
    @Volatile private var headYawRad: Float = 0f
    @Volatile var liveAzimuthDeg: Float = 0f
        private set
    @Volatile var lastLatencyMs: Float = 0f
        private set
    @Volatile var clippingGuardHit: Boolean = false
        private set

    private var frameCounter = 0

    init {
        dynamic4D.setHapticCallback(hapticCallback)
    }

    fun updateState(state: AudioEngineState) {
        engineState = state
        modeController.targetMode = state.mode
        eqProcessor.update(
            enabled = state.eqEnabled && !(state.mode == AudioMode.STEREO_2D && state.stereoBypass),
            use10Band = state.use10BandEq,
            g5 = state.eqGains5,
            g10 = state.eqGains10
        )
        val effectiveBass = when {
            state.mode == AudioMode.STEREO_2D && state.stereoBypass -> 0f
            !state.bassBoostEnabled && state.mode == AudioMode.STEREO_2D -> 0f
            state.mode == AudioMode.IMMERSIVE_4D -> (if (state.bassBoostEnabled) state.bassBoostAmount * 0.5f else 0f) + state.bassIntensity4D * 0.7f
            state.mode == AudioMode.BINAURAL_8D -> (if (state.bassBoostEnabled) state.bassBoostAmount * 0.5f else 0f) + state.bassEnhancement8D * 0.5f
            else -> if (state.bassBoostEnabled) state.bassBoostAmount else 0f
        }
        val effectiveTreble = if (state.mode == AudioMode.STEREO_2D && state.stereoBypass) 0f else state.trebleBoost
        bassProcessor.update(effectiveBass, effectiveTreble)
    }

    fun updateHeadYaw(yawRadians: Float) {
        headYawRad = yawRadians.coerceIn(-1.4f, 1.4f)
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        // Process 16-bit PCM stereo natively; pass through unsupported encodings gracefully
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount == 2) {
            val sr = inputAudioFormat.sampleRate
            modeController.setSampleRate(sr)
            eqProcessor.setSampleRate(sr)
            bassProcessor.setSampleRate(sr)
            hrtf3D.setSampleRate(sr)
            hrtf4D.setSampleRate(sr)
            hrtf8D.setSampleRate(sr)
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun onFlush() {
        eqProcessor.reset()
        bassProcessor.reset()
        hrtf3D.reset()
        hrtf4D.reset()
        hrtf8D.reset()
        dynamic4D.reset()
        binaural8D.reset()
        modeController.snapToTarget()
    }

    override fun onReset() {
        onFlush()
        visualizerManager.decayToIdle()
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val startNs = System.nanoTime()
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val outputBuffer = replaceOutputBuffer(remaining)
        val sr = inputAudioFormat.sampleRate.coerceAtLeast(8000)
        val st = engineState
        val yaw = if (st.headTrackingEnabled) headYawRad else 0f
        var hitGuard = false
        var lastAz = 0f

        val frames = remaining / 4 // 2 channels * 2 bytes per 16-bit sample
        for (i in 0 until frames) {
            val rawL = inputBuffer.short.toFloat() / 32768f
            val rawR = inputBuffer.short.toFloat() / 32768f

            // Step smooth mode crossfade weights
            modeController.stepWeights()

            // Stage 1: EQ (honors bypass in 2D mode)
            eqProcessor.processFrame(rawL, rawR, eqOut)

            // Stage 2: Bass & Treble
            bassProcessor.processFrame(eqOut[0], eqOut[1], bassOut)

            // Stage 3: Stereo width & balance
            val baseWidth = if (st.mode == AudioMode.STEREO_2D && st.stereoBypass) {
                0.5f
            } else {
                0.5f + st.virtualizerAmount * 0.25f
            }
            val bal = if (st.mode == AudioMode.STEREO_2D) st.stereoBalance else 0f
            stereoWidthProcessor.processFrame(bassOut[0], bassOut[1], baseWidth, bal, widthOut)

            // Stage 4: Blend active spatial modes seamlessly (no clicks/restarts!)
            var mixL = 0f
            var mixR = 0f

            if (modeController.w2d > 0.001f) {
                mixL += widthOut[0] * modeController.w2d
                mixR += widthOut[1] * modeController.w2d
            }
            if (modeController.w3d > 0.001f) {
                spatial3D.processFrame(
                    leftIn = widthOut[0],
                    rightIn = widthOut[1],
                    sampleRate = sr,
                    spatialIntensity = st.spatialIntensity3D,
                    soundstageWidth = st.soundstageWidth3D,
                    depth = st.depth3D,
                    virtualDistance = st.virtualDistance3D,
                    headYawRad = yaw,
                    out = out3d
                )
                mixL += out3d[0] * modeController.w3d
                mixR += out3d[1] * modeController.w3d
                if (st.mode == AudioMode.SPATIAL_3D) lastAz = yaw
            }
            if (modeController.w4d > 0.001f) {
                val az4 = dynamic4D.processFrame(
                    leftIn = widthOut[0],
                    rightIn = widthOut[1],
                    sampleRate = sr,
                    spatialIntensity = st.spatialIntensity4D,
                    bassIntensity = st.bassIntensity4D,
                    movementIntensity = st.movementIntensity4D,
                    effectSpeed = st.effectSpeed4D,
                    hapticEnabled = st.hapticSyncEnabled,
                    hapticIntensity = st.hapticIntensity,
                    out = out4d
                )
                mixL += out4d[0] * modeController.w4d
                mixR += out4d[1] * modeController.w4d
                if (st.mode == AudioMode.IMMERSIVE_4D) lastAz = az4
            }
            if (modeController.w8d > 0.001f) {
                val az8 = binaural8D.processFrame(
                    leftIn = widthOut[0],
                    rightIn = widthOut[1],
                    sampleRate = sr,
                    rotationSpeed01 = st.rotationSpeed8D,
                    spatialIntensity = st.spatialIntensity8D,
                    movementDepth = st.movementDepth8D,
                    smoothness = st.smoothness8D,
                    stereoWidth = st.stereoWidth8D,
                    trajectoryOrdinal = st.trajectory8D.ordinal,
                    headYawRad = yaw,
                    out = out8d
                )
                mixL += out8d[0] * modeController.w8d
                mixR += out8d[1] * modeController.w8d
                if (st.mode == AudioMode.BINAURAL_8D) lastAz = az8
            }

            // Stage 5: Soft-knee clipping guard
            if (abs(mixL) > 0.90f || abs(mixR) > 0.90f) hitGuard = true
            val safeL = bassProcessor.applyClippingGuard(mixL).coerceIn(-0.99f, 0.99f)
            val safeR = bassProcessor.applyClippingGuard(mixR).coerceIn(-0.99f, 0.99f)

            // Feed real audio energy into visualizer snapshot
            visualizerManager.pushSamplePair(safeL, safeR, frameCounter++)

            outputBuffer.putShort((safeL * 32767f).toInt().toShort())
            outputBuffer.putShort((safeR * 32767f).toInt().toShort())
        }

        // Convert azimuth to clean [0, 360) degrees for live studio radar
        val deg = ((lastAz * 180.0 / PI) % 360.0).toFloat()
        liveAzimuthDeg = if (deg < 0f) deg + 360f else deg
        clippingGuardHit = hitGuard
        lastLatencyMs = ((System.nanoTime() - startNs) / 1_000_000f)

        outputBuffer.flip()
    }
}
