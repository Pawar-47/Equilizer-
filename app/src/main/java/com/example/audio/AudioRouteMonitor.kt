package com.example.audio

import android.content.Context
import android.database.ContentObserver
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.example.data.OutputRoute
import com.example.data.RouteState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AudioRouteMonitor(private val context: Context) {
  private val audioManager = context.getSystemService(AudioManager::class.java)
  private val mainHandler = Handler(Looper.getMainLooper())

  private val _routeState = MutableStateFlow(detectCurrentRoute())
  val routeState: StateFlow<RouteState> = _routeState.asStateFlow()

  private val _mediaVolumeRatio = MutableStateFlow(readMediaVolumeRatio())
  val mediaVolumeRatio: StateFlow<Float> = _mediaVolumeRatio.asStateFlow()

  private val _isMusicActive = MutableStateFlow(audioManager?.isMusicActive ?: false)
  val isMusicActive: StateFlow<Boolean> = _isMusicActive.asStateFlow()

  private var isRegistered = false

  private val deviceCallback =
    object : AudioDeviceCallback() {
      override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
        refresh()
      }

      override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
        refresh()
      }
    }

  private val volumeObserver =
    object : ContentObserver(mainHandler) {
      override fun onChange(selfChange: Boolean) {
        _mediaVolumeRatio.value = readMediaVolumeRatio()
        _isMusicActive.value = audioManager?.isMusicActive ?: false
      }
    }

  fun start() {
    if (isRegistered) return
    audioManager?.registerAudioDeviceCallback(deviceCallback, mainHandler)
    runCatching {
      context.contentResolver.registerContentObserver(
        Settings.System.CONTENT_URI,
        true,
        volumeObserver,
      )
    }
    isRegistered = true
    refresh()
  }

  fun stop() {
    if (!isRegistered) return
    audioManager?.let { manager ->
      runCatching { manager.unregisterAudioDeviceCallback(deviceCallback) }
    }
    runCatching { context.contentResolver.unregisterContentObserver(volumeObserver) }
    isRegistered = false
  }

  fun refresh() {
    _routeState.value = detectCurrentRoute()
    _mediaVolumeRatio.value = readMediaVolumeRatio()
    _isMusicActive.value = audioManager?.isMusicActive ?: false
  }

  private fun readMediaVolumeRatio(): Float {
    val manager = audioManager ?: return 0.7f
    val maxVol = manager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val currentVol = manager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, maxVol)
    return (currentVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)
  }

  private fun detectCurrentRoute(): RouteState {
    val manager = audioManager ?: return RouteState()

    val routedDevices: List<AudioDeviceInfo> =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { manager.getAudioDevicesForAttributes(MEDIA_ATTRIBUTES) }
          .getOrNull()
          ?.takeIf { it.isNotEmpty() }
          ?: manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
      } else {
        manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
      }

    val allOutputs = manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).toList()
    val candidates = if (routedDevices.isNotEmpty()) routedDevices else allOutputs

    val bluetoothDevice = candidates.firstOrNull { isBluetoothOutput(it.type) }
    if (bluetoothDevice != null) {
      val name = bluetoothDevice.productName?.toString()?.takeIf { it.isNotBlank() }
      return RouteState(
        route = OutputRoute.BLUETOOTH,
        deviceName = name,
        isBluetoothAbsoluteVolumeNote = true,
      )
    }

    val wiredDevice = candidates.firstOrNull { isWiredOutput(it.type) }
    if (wiredDevice != null) {
      val name = wiredDevice.productName?.toString()?.takeIf { it.isNotBlank() }
      return RouteState(
        route = OutputRoute.WIRED,
        deviceName = name,
        isBluetoothAbsoluteVolumeNote = false,
      )
    }

    return RouteState(
      route = OutputRoute.SPEAKER,
      deviceName = null,
      isBluetoothAbsoluteVolumeNote = manager.isVolumeFixed,
    )
  }

  private fun isBluetoothOutput(type: Int): Boolean {
    if (
      type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
        type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
        type == AudioDeviceInfo.TYPE_HEARING_AID
    ) {
      return true
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      if (
        type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
          type == AudioDeviceInfo.TYPE_BLE_SPEAKER
      ) {
        return true
      }
    }
    return false
  }

  private fun isWiredOutput(type: Int): Boolean {
    return when (type) {
      AudioDeviceInfo.TYPE_WIRED_HEADSET,
      AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
      AudioDeviceInfo.TYPE_USB_HEADSET,
      AudioDeviceInfo.TYPE_USB_DEVICE,
      AudioDeviceInfo.TYPE_AUX_LINE,
      AudioDeviceInfo.TYPE_LINE_ANALOG,
      AudioDeviceInfo.TYPE_LINE_DIGITAL -> true
      else -> false
    }
  }

  companion object {
    private val MEDIA_ATTRIBUTES =
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
  }
}
