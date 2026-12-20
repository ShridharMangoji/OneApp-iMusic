package com.example.core.audio

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.model.AudioOutputDeviceInfo
import com.example.domain.model.DeviceAudioCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional synchronized haptic pulse controller for 4D immersive mode.
 * Independent of audio pipeline — gracefully no-ops when vibrator is absent or disabled.
 */
class HapticController(context: Context) {
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    @Volatile var masterAllowed: Boolean = true

    fun pulseBass(intensity01: Float) {
        if (!masterAllowed) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amp = (intensity01.coerceIn(0.15f, 1f) * 180f).toInt().coerceIn(20, 220)
                vib.vibrate(VibrationEffect.createOneShot(22L, amp))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(18L)
            }
        } catch (_: Exception) {
            // Safe no-op on restricted hardware
        }
    }
}

/**
 * Monitors real connected audio output routes, native Android Spatializer availability,
 * and head-tracker sensor capabilities.
 */
class AudioDeviceManager(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

    private val _capabilities = MutableStateFlow(readCapabilities())
    val capabilities: StateFlow<DeviceAudioCapabilities> = _capabilities.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
    }

    init {
        try {
            audioManager.registerAudioDeviceCallback(deviceCallback, null)
        } catch (_: Exception) {
        }
    }

    fun refresh() {
        _capabilities.value = readCapabilities()
    }

    fun release() {
        try {
            audioManager.unregisterAudioDeviceCallback(deviceCallback)
        } catch (_: Exception) {
        }
    }

    private fun readCapabilities(): DeviceAudioCapabilities {
        val devices = try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { d ->
                val isHeadphones = d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    d.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
                val isBt = d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    d.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (d.type == AudioDeviceInfo.TYPE_BLE_HEADSET || d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
                val label = when (d.type) {
                    AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Wired Headphones"
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio"
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Headset"
                    AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "USB Audio"
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Phone Speaker"
                    AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Earpiece"
                    else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_HEADSET) {
                        "LE Audio Earbuds"
                    } else "Audio Output"
                }
                AudioOutputDeviceInfo(
                    id = d.id,
                    name = d.productName?.toString()?.takeIf { it.isNotBlank() } ?: label,
                    typeLabel = label,
                    isHeadphones = isHeadphones,
                    isBluetooth = isBt,
                    isSpatialCompatible = isHeadphones,
                    isActive = false
                )
            }.distinctBy { "${it.typeLabel}:${it.name}" }
        } catch (_: Exception) {
            emptyList()
        }

        // Prefer active external headset/BT device when connected, else built-in speaker
        val activeRaw = devices.firstOrNull { it.isHeadphones } ?: devices.firstOrNull()
        val finalDevices = devices.map { it.copy(isActive = it.id == activeRaw?.id) }
        val active = finalDevices.firstOrNull { it.isActive }

        var nativeSupported = false
        var nativeEnabled = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            try {
                val sp = audioManager.spatializer
                nativeSupported = sp.immersiveAudioLevel != android.media.Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE
                nativeEnabled = sp.isEnabled
            } catch (_: Exception) {
            }
        }

        val hasHeadTracker = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                sensorManager.getDefaultSensor(Sensor.TYPE_HEAD_TRACKER) != null)

        return DeviceAudioCapabilities(
            activeDevice = active,
            availableDevices = finalDevices,
            nativeSpatializerSupported = nativeSupported,
            nativeSpatializerEnabled = nativeEnabled,
            headTrackerSupported = hasHeadTracker,
            headphoneRecommended = active?.isHeadphones != true
        )
    }
}
