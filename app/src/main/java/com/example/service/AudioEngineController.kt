package com.example.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import android.util.Log
import com.example.audio.AudioRouteMonitor
import com.example.data.DspStatus
import com.example.data.OutputRoute
import com.example.data.ProfileRepository
import com.example.data.RouteProfile
import com.example.data.RouteState
import com.example.dsp.AudioDspEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

data class ActiveAudioSnapshot(
  val isMasterEnabled: Boolean = false,
  val isAbBypassActive: Boolean = false,
  val routeState: RouteState = RouteState(),
  val profile: RouteProfile = RouteProfile(),
  val mediaVolumeRatio: Float = 0.7f,
  val isMusicActive: Boolean = false,
  val sleepTimerRemainingSec: Int? = null,
) {
  val shouldRunService: Boolean
    get() = isMasterEnabled && !profile.isEffectivelyFlatAndZero(mediaVolumeRatio)
}

@OptIn(ExperimentalCoroutinesApi::class)
class AudioEngineController(
  private val appContext: Context,
  val profileRepository: ProfileRepository,
  val routeMonitor: AudioRouteMonitor,
  val dspEngine: AudioDspEngine,
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val abBypassFlow = MutableStateFlow(false)
  private val sleepTimerFlow = MutableStateFlow<Int?>(null)
  private var sleepTimerJob: Job? = null

  private val _snapshot = MutableStateFlow(ActiveAudioSnapshot())
  val snapshot: StateFlow<ActiveAudioSnapshot> = _snapshot.asStateFlow()

  private var started = false

  fun startObserving() {
    if (started) return
    started = true
    routeMonitor.start()

    val activeProfileFlow =
      routeMonitor.routeState
        .flatMapLatest { route -> profileRepository.profileFlow(route.route) }
        .distinctUntilChanged()

    scope.launch {
      combine(
          profileRepository.isMasterEnabledFlow,
          abBypassFlow,
          routeMonitor.routeState,
          activeProfileFlow,
          routeMonitor.mediaVolumeRatio,
          routeMonitor.isMusicActive,
          sleepTimerFlow,
        ) { values ->
          val enabled = values[0] as Boolean
          val abBypass = values[1] as Boolean
          val routeState = values[2] as RouteState
          val profile = values[3] as RouteProfile
          val volumeRatio = values[4] as Float
          val musicActive = values[5] as Boolean
          val timerSec = values[6] as Int?

          ActiveAudioSnapshot(
            isMasterEnabled = enabled,
            isAbBypassActive = abBypass,
            routeState = routeState,
            profile = profile,
            mediaVolumeRatio = volumeRatio,
            isMusicActive = musicActive,
            sleepTimerRemainingSec = timerSec,
          )
        }
        .distinctUntilChanged()
        .collect { current ->
          _snapshot.value = current
          dspEngine.apply(
            enabled = current.isMasterEnabled,
            profile = current.profile,
            mediaVolumeRatio = current.mediaVolumeRatio,
            isAbBypass = current.isAbBypassActive,
          )
          syncForegroundService(current)
          requestTileRefresh()
        }
    }
  }

  fun setAbBypass(active: Boolean) {
    abBypassFlow.value = active
  }

  fun toggleAbBypass() {
    abBypassFlow.value = !abBypassFlow.value
  }

  fun startSleepTimer(minutes: Int) {
    sleepTimerJob?.cancel()
    if (minutes <= 0) {
      sleepTimerFlow.value = null
      return
    }
    var remaining = minutes * 60
    sleepTimerFlow.value = remaining
    sleepTimerJob =
      scope.launch {
        while (remaining > 0) {
          delay(1_000L)
          remaining -= 1
          sleepTimerFlow.value = remaining
        }
        sleepTimerFlow.value = null
        profileRepository.setMasterEnabled(false)
      }
  }

  fun cancelSleepTimer() {
    sleepTimerJob?.cancel()
    sleepTimerJob = null
    sleepTimerFlow.value = null
  }

  fun resetDspEngine(): DspStatus {
    routeMonitor.refresh()
    val status = dspEngine.resetEngine()
    val current = _snapshot.value
    syncForegroundService(current)
    return status
  }

  suspend fun turnOffMaster() {
    cancelSleepTimer()
    abBypassFlow.value = false
    profileRepository.setMasterEnabled(false)
  }

  suspend fun toggleMasterFromTile(): Boolean {
    val currentEnabled = profileRepository.isMasterEnabled()
    val nextEnabled = !currentEnabled
    if (!nextEnabled) {
      cancelSleepTimer()
      abBypassFlow.value = false
    }
    profileRepository.setMasterEnabled(nextEnabled)
    return nextEnabled
  }

  fun activeRoute(): OutputRoute = _snapshot.value.routeState.route

  private fun syncForegroundService(current: ActiveAudioSnapshot) {
    if (current.shouldRunService) {
      val intent =
        Intent(appContext, AudioEngineService::class.java).apply {
          action = AudioEngineService.ACTION_SYNC
        }
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          appContext.startForegroundService(intent)
        } else {
          appContext.startService(intent)
        }
      } catch (t: Throwable) {
        Log.w(TAG, "Unable to start foreground AudioEngineService", t)
      }
    } else if (AudioEngineService.isRunning) {
      val stopIntent =
        Intent(appContext, AudioEngineService::class.java).apply {
          action = AudioEngineService.ACTION_STOP
        }
      runCatching { appContext.startService(stopIntent) }
    }
  }

  private fun requestTileRefresh() {
    runCatching {
      TileService.requestListeningState(
        appContext,
        ComponentName(appContext, BoostTileService::class.java),
      )
    }
  }

  companion object {
    private const val TAG = "AudioEngineController"
  }
}
