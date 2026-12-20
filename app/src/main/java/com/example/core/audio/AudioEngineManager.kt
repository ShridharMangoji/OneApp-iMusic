package com.example.core.audio

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.example.core.datastore.PreferencesManager
import com.example.domain.model.AudioEngineState
import com.example.domain.model.AudioMode
import com.example.domain.model.EqPreset
import com.example.domain.model.FourDPreset
import com.example.domain.model.RotationTrajectory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Single authoritative coordinator for OneApp: iMusic's real-time 2D/3D/4D/8D DSP pipeline,
 * head-tracking sensor listener, haptic sync, device routing, and DataStore persistence.
 */
@OptIn(UnstableApi::class)
class AudioEngineManager(
    context: Context,
    private val preferencesManager: PreferencesManager
) : SensorEventListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    val visualizerManager = AudioVisualizerManager(24)
    val hapticController = HapticController(context)
    val deviceManager = AudioDeviceManager(context)
    val dspProcessor = ImmersiveAudioProcessor(
        visualizerManager = visualizerManager,
        hapticCallback = { intensity -> hapticController.pulseBass(intensity) }
    )

    private val _state = MutableStateFlow(AudioEngineState())
    val state: StateFlow<AudioEngineState> = _state.asStateFlow()

    private var initialYaw: Float? = null
    private var sensorRegistered = false

    init {
        scope.launch {
            val saved = preferencesManager.audioEngineState.first()
            _state.value = saved
            dspProcessor.updateState(saved)
            syncHeadTrackingSensor(saved.headTrackingEnabled)
        }
        // Publish lightweight telemetry to UI (~12Hz)
        scope.launch {
            while (true) {
                delay(85L)
                val curr = _state.value
                val newAz = dspProcessor.liveAzimuthDeg
                val newLat = dspProcessor.lastLatencyMs
                val newClip = dspProcessor.clippingGuardHit
                if (curr.activeAzimuthDeg != newAz || curr.processingLatencyMs != newLat || curr.isClippingGuardActive != newClip) {
                    _state.value = curr.copy(
                        activeAzimuthDeg = newAz,
                        processingLatencyMs = newLat,
                        isClippingGuardActive = newClip
                    )
                }
            }
        }
    }

    fun setMode(mode: AudioMode) {
        updateAndPersist { it.copy(mode = mode) }
    }

    fun updateState(transform: (AudioEngineState) -> AudioEngineState) {
        updateAndPersist(transform)
    }

    fun applyEqPreset(preset: EqPreset) {
        updateAndPersist {
            it.copy(
                eqPresetName = preset.label,
                eqGains5 = preset.gains5,
                eqGains10 = preset.gains10,
                eqEnabled = true
            )
        }
    }

    fun applyCustomEqPreset(name: String, is10Band: Boolean, gains: List<Float>, bass: Float, treble: Float) {
        updateAndPersist {
            it.copy(
                eqPresetName = name,
                use10BandEq = is10Band,
                eqGains5 = if (!is10Band && gains.size == 5) gains else it.eqGains5,
                eqGains10 = if (is10Band && gains.size == 10) gains else it.eqGains10,
                bassBoostAmount = bass,
                trebleBoost = treble,
                eqEnabled = true
            )
        }
    }

    fun applyFourDPreset(preset: FourDPreset) {
        updateAndPersist {
            it.copy(
                mode = AudioMode.IMMERSIVE_4D,
                fourDPreset = preset,
                spatialIntensity4D = preset.spatialIntensity,
                bassIntensity4D = preset.bassIntensity,
                movementIntensity4D = preset.movementIntensity,
                effectSpeed4D = preset.effectSpeed,
                hapticIntensity = preset.hapticIntensity
            )
        }
    }

    fun setTrajectory8D(trajectory: RotationTrajectory) {
        updateAndPersist { it.copy(trajectory8D = trajectory) }
    }

    fun resetDefaults() {
        updateAndPersist {
            AudioEngineState(
                mode = AudioMode.STEREO_2D,
                eqEnabled = true,
                eqPresetName = EqPreset.NORMAL.label
            )
        }
    }

    fun setVibrationMasterAllowed(allowed: Boolean) {
        hapticController.masterAllowed = allowed
    }

    private fun updateAndPersist(transform: (AudioEngineState) -> AudioEngineState) {
        val next = transform(_state.value)
        _state.value = next
        dspProcessor.updateState(next)
        syncHeadTrackingSensor(next.headTrackingEnabled && next.mode != AudioMode.STEREO_2D)
        scope.launch {
            preferencesManager.saveAudioEngineState(next)
        }
    }

    private fun syncHeadTrackingSensor(enable: Boolean) {
        if (enable && !sensorRegistered && rotationSensor != null) {
            initialYaw = null
            sensorRegistered = sensorManager.registerListener(
                this,
                rotationSensor,
                SensorManager.SENSOR_DELAY_GAME
            )
        } else if (!enable && sensorRegistered) {
            sensorManager.unregisterListener(this)
            sensorRegistered = false
            initialYaw = null
            dspProcessor.updateHeadYaw(0f)
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ROTATION_VECTOR) return
        val rotMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        SensorManager.getRotationMatrixFromVector(rotMatrix, event.values)
        SensorManager.getOrientation(rotMatrix, orientation)
        val yaw = orientation[0]
        if (initialYaw == null) initialYaw = yaw
        val relYaw = yaw - (initialYaw ?: 0f)
        dspProcessor.updateHeadYaw(relYaw)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun release() {
        syncHeadTrackingSensor(false)
        deviceManager.release()
    }
}
