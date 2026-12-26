package com.example.ui

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ClearBoostApp
import com.example.data.AccentTheme
import com.example.data.BoostTab
import com.example.data.BoostUiState
import com.example.data.CuratedProfile
import com.example.data.CustomUserPreset
import com.example.data.DspBackend
import com.example.data.DspStatus
import com.example.data.EqBandSpec
import com.example.data.EqMode
import com.example.data.EqPreset
import com.example.data.HeadphoneTargetTuning
import com.example.data.MbcDynamicsPreset
import com.example.data.ProfileRepository
import com.example.data.ThemeMode
import com.example.service.ActiveAudioSnapshot
import com.example.service.AudioEngineController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class BoostViewModel(
  application: Application,
  private val profileRepository: ProfileRepository,
  private val engineController: AudioEngineController,
) : AndroidViewModel(application) {

  private val selectedTab = MutableStateFlow(BoostTab.BOOST)
  private val isBatteryIgnored = MutableStateFlow(checkBatteryOptimizationIgnored(application))
  private val isNotificationGranted = MutableStateFlow(checkNotificationPermission(application))
  private val isEqExpanded = MutableStateFlow(true)
  private val toastMessage = MutableStateFlow<String?>(null)

  val uiState: StateFlow<BoostUiState> =
    combine(
        selectedTab,
        combine(profileRepository.themeModeFlow, profileRepository.accentThemeFlow) { mode, accent ->
          mode to accent
        },
        engineController.snapshot,
        profileRepository.customPresetsFlow,
        engineController.dspEngine.dspStatus,
        isEqExpanded,
        isBatteryIgnored,
        profileRepository.isBatteryBannerDismissedFlow,
        isNotificationGranted,
        profileRepository.isNotificationBannerDismissedFlow,
        toastMessage,
      ) { values ->
        val tab = values[0] as BoostTab
        @Suppress("UNCHECKED_CAST")
        val themePair = values[1] as Pair<ThemeMode, AccentTheme>
        val snapshot = values[2] as ActiveAudioSnapshot
        @Suppress("UNCHECKED_CAST")
        val customPresets = values[3] as List<CustomUserPreset>
        val dspStatus = values[4] as DspStatus
        val eqExpanded = values[5] as Boolean
        val batteryIgnored = values[6] as Boolean
        val batteryDismissed = values[7] as Boolean
        val notifGranted = values[8] as Boolean
        val notifDismissed = values[9] as Boolean
        val message = values[10] as String?

        BoostUiState(
          selectedTab = tab,
          themeMode = themePair.first,
          accentTheme = themePair.second,
          isMasterEnabled = snapshot.isMasterEnabled,
          isAbBypassActive = snapshot.isAbBypassActive,
          routeState = snapshot.routeState,
          profile = snapshot.profile,
          customPresets = customPresets,
          dspStatus = dspStatus,
          mediaVolumeRatio = snapshot.mediaVolumeRatio,
          isMusicActive = snapshot.isMusicActive,
          sleepTimerRemainingSec = snapshot.sleepTimerRemainingSec,
          isEqExpanded = eqExpanded,
          isBatteryOptimizationIgnored = batteryIgnored,
          isBatteryBannerDismissed = batteryDismissed,
          isNotificationPermissionGranted = notifGranted,
          isNotificationBannerDismissed = notifDismissed,
          statusToastMessage = message,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BoostUiState(themeMode = ThemeMode.DARK, accentTheme = AccentTheme.COBALT_BLUE),
      )

  fun selectTab(tab: BoostTab) {
    selectedTab.value = tab
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { profileRepository.setThemeMode(mode) }
  }

  fun setAccentTheme(accent: AccentTheme) {
    viewModelScope.launch { profileRepository.setAccentTheme(accent) }
  }

  fun refreshSystemStatus() {
    val app = getApplication<Application>()
    isBatteryIgnored.value = checkBatteryOptimizationIgnored(app)
    isNotificationGranted.value = checkNotificationPermission(app)
    engineController.routeMonitor.refresh()
  }

  fun onNotificationPermissionResult(granted: Boolean) {
    isNotificationGranted.value = granted
  }

  fun toggleMaster(enabled: Boolean) {
    viewModelScope.launch {
      if (!enabled) {
        engineController.cancelSleepTimer()
        engineController.setAbBypass(false)
      }
      profileRepository.setMasterEnabled(enabled)
    }
  }

  fun toggleAbBypass() {
    engineController.toggleAbBypass()
  }

  fun setBoostPercent(percent: Int) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = percent.coerceIn(0, currentProfile.maxSafeBoostPercent)
    if (currentProfile.boostPercent == clamped) return

    viewModelScope.launch {
      if (clamped > 0 && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(boostPercent = clamped))
    }
  }

  fun selectPreset(preset: EqPreset) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val curatedKey =
      when (preset) {
        EqPreset.FLAT -> CuratedProfile.BALANCED.storageKey
        EqPreset.CLEAR_VOICE -> CuratedProfile.PODCAST.storageKey
        EqPreset.MOVIES -> CuratedProfile.CINEMA.storageKey
        EqPreset.DEEP_BASS -> CuratedProfile.BASS.storageKey
        EqPreset.CUSTOM -> currentProfile.curatedProfileKey
      }
    val updated =
      if (preset == EqPreset.CUSTOM) {
        currentProfile.copy(preset = EqPreset.CUSTOM, customPresetId = null)
      } else {
        currentProfile.copy(
          preset = preset,
          curatedProfileKey = curatedKey,
          customPresetId = null,
          bandsDb = preset.bandsDb,
          preAmpDb = preset.preAmpDb,
        )
      }

    viewModelScope.launch {
      if (preset != EqPreset.FLAT && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, updated)
    }
  }

  fun selectCuratedProfile(curated: CuratedProfile) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val updated =
      currentProfile.copy(
        preset = curated.eqPreset,
        curatedProfileKey = curated.storageKey,
        customPresetId = null,
        isEqEnabled = true,
        bandsDb = curated.bandsDb,
        preAmpDb = curated.preAmpDb,
        mbcPreset = curated.mbcPreset,
      )
    viewModelScope.launch {
      if (curated != CuratedProfile.BALANCED && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, updated)
      toastMessage.value = "${curated.title} profile active"
    }
  }

  fun selectCustomPreset(customPreset: CustomUserPreset) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          preset = EqPreset.CUSTOM,
          curatedProfileKey = "custom",
          customPresetId = customPreset.id,
          isEqEnabled = true,
          bandsDb = customPreset.bandsDb,
          preAmpDb = customPreset.preAmpDb,
        ),
      )
    }
  }

  fun saveCurrentAsCustomPreset(name: String) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val newPreset =
      CustomUserPreset(
        id = UUID.randomUUID().toString(),
        name = trimmed.take(24),
        bandsDb = currentProfile.bandsDb,
        preAmpDb = currentProfile.preAmpDb,
      )
    viewModelScope.launch {
      profileRepository.saveCustomPreset(newPreset)
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          preset = EqPreset.CUSTOM,
          curatedProfileKey = "custom",
          customPresetId = newPreset.id,
        ),
      )
      toastMessage.value = "Saved preset \"${newPreset.name}\""
    }
  }

  fun deleteCustomPreset(presetId: String) {
    viewModelScope.launch {
      profileRepository.deleteCustomPreset(presetId)
      val currentProfile = engineController.snapshot.value.profile
      if (currentProfile.customPresetId == presetId) {
        profileRepository.saveProfile(
          engineController.activeRoute(),
          currentProfile.copy(customPresetId = null),
        )
      }
    }
  }

  fun toggleEqExpanded() {
    isEqExpanded.value = !isEqExpanded.value
  }

  fun setEqMode(mode: EqMode) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      val updated =
        when (mode) {
          EqMode.SMART -> currentProfile.copy(eqMode = mode, autoPreAmpEnabled = true)
          EqMode.MANUAL -> currentProfile.copy(eqMode = mode)
          EqMode.PRESETS -> currentProfile.copy(eqMode = mode)
        }
      profileRepository.saveProfile(route, updated)
    }
  }

  fun setEqEnabled(enabled: Boolean) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (enabled && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(isEqEnabled = enabled))
    }
  }

  fun setProTenBand(isPro: Boolean) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    if (currentProfile.isProTenBand == isPro) return
    viewModelScope.launch {
      profileRepository.saveProfile(route, currentProfile.copy(isProTenBand = isPro))
    }
  }

  fun updateBandGain(displayIndex: Int, gainDb: Float) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clampedGain =
      (Math.round(gainDb * 2f) / 2f).coerceIn(EqBandSpec.MIN_BAND_DB, EqBandSpec.MAX_BAND_DB)

    val updatedBands =
      if (currentProfile.isProTenBand) {
        currentProfile.bandsDb.toMutableList().apply {
          if (displayIndex in indices) this[displayIndex] = clampedGain
        }
      } else {
        val fiveBands = EqBandSpec.extractFiveFromTenBands(currentProfile.bandsDb).toMutableList()
        if (displayIndex in fiveBands.indices) fiveBands[displayIndex] = clampedGain
        EqBandSpec.interpolateFiveToTenBands(fiveBands)
      }

    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          preset = EqPreset.CUSTOM,
          curatedProfileKey = "custom",
          customPresetId = null,
          eqMode = if (currentProfile.eqMode == EqMode.PRESETS) EqMode.MANUAL else currentProfile.eqMode,
          isEqEnabled = true,
          bandsDb = updatedBands,
        ),
      )
    }
  }

  fun updatePreAmp(preAmpDb: Float) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped =
      (Math.round(preAmpDb * 2f) / 2f).coerceIn(
        EqBandSpec.MIN_PREAMP_DB,
        EqBandSpec.MAX_PREAMP_DB,
      )
    viewModelScope.launch {
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          preset = EqPreset.CUSTOM,
          customPresetId = null,
          preAmpDb = clamped,
        ),
      )
    }
  }

  fun setAutoPreAmp(enabled: Boolean) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      profileRepository.saveProfile(route, currentProfile.copy(autoPreAmpEnabled = enabled))
    }
  }

  fun setVoiceEnhancementEnabled(enabled: Boolean) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (enabled && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(voiceEnhancementEnabled = enabled))
    }
  }

  fun setVoiceClarity(percent: Int) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = percent.coerceIn(0, 100)
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(voiceEnhancementEnabled = true, voiceClarityPercent = clamped),
      )
    }
  }

  fun setVoiceNoiseReduction(percent: Int) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = percent.coerceIn(0, 100)
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(voiceEnhancementEnabled = true, voiceNoiseReductionPercent = clamped),
      )
    }
  }

  fun setVoicePresence(percent: Int) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = percent.coerceIn(0, 100)
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(voiceEnhancementEnabled = true, voicePresencePercent = clamped),
      )
    }
  }

  fun setBassLevel(percent: Int) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = percent.coerceIn(0, 100)
    viewModelScope.launch {
      if (clamped > 0 && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          bassLevelPercent = clamped,
          deepBassModeEnabled = if (clamped > 0) true else currentProfile.deepBassModeEnabled,
        ),
      )
    }
  }

  fun setBassSubGain(gainDb: Float) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = (Math.round(gainDb * 2f) / 2f).coerceIn(0f, 12f)
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(deepBassModeEnabled = true, bassSubGainDb = clamped),
      )
    }
  }

  fun setBassPunchGain(gainDb: Float) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = (Math.round(gainDb * 2f) / 2f).coerceIn(0f, 12f)
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(deepBassModeEnabled = true, bassPunchGainDb = clamped),
      )
    }
  }

  fun setBassWarmthGain(gainDb: Float) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clamped = (Math.round(gainDb * 2f) / 2f).coerceIn(0f, 12f)
    viewModelScope.launch {
      if (!engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(deepBassModeEnabled = true, bassWarmthGainDb = clamped),
      )
    }
  }

  fun setDeepBassMode(enabled: Boolean) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (enabled && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          deepBassModeEnabled = enabled,
          mbcPreset =
            if (enabled && currentProfile.mbcPreset == MbcDynamicsPreset.OFF) {
              MbcDynamicsPreset.PUNCHY_BASS
            } else {
              currentProfile.mbcPreset
            },
        ),
      )
    }
  }

  fun selectTargetTuning(tuning: HeadphoneTargetTuning) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (tuning != HeadphoneTargetTuning.PURE_NONE && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(targetTuning = tuning))
    }
  }

  fun selectMbcPreset(mbcPreset: MbcDynamicsPreset) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (mbcPreset != MbcDynamicsPreset.OFF && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(mbcPreset = mbcPreset))
    }
  }

  fun updateChannelBalance(balanceDb: Float) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val snapped =
      if (kotlin.math.abs(balanceDb) < 0.25f) 0f
      else (Math.round(balanceDb * 2f) / 2f).coerceIn(
        -EqBandSpec.MAX_BALANCE_OFFSET_DB,
        EqBandSpec.MAX_BALANCE_OFFSET_DB,
      )
    viewModelScope.launch {
      if (snapped != 0f && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(channelBalanceDb = snapped))
    }
  }

  fun setIsoLoudnessEnabled(enabled: Boolean) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      if (enabled && !engineController.snapshot.value.isMasterEnabled) {
        profileRepository.setMasterEnabled(true)
      }
      profileRepository.saveProfile(route, currentProfile.copy(isoLoudnessEnabled = enabled))
    }
  }

  fun setSafeBoostCeiling(maxPercent: Int) {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    val clampedCeiling = maxPercent.coerceIn(50, 100)
    viewModelScope.launch {
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          maxSafeBoostPercent = clampedCeiling,
          boostPercent = currentProfile.boostPercent.coerceAtMost(clampedCeiling),
        ),
      )
    }
  }

  fun startSleepTimer(minutes: Int) {
    if (minutes > 0 && !engineController.snapshot.value.isMasterEnabled) {
      viewModelScope.launch { profileRepository.setMasterEnabled(true) }
    }
    engineController.startSleepTimer(minutes)
    toastMessage.value =
      if (minutes > 0) "Sleep timer set for $minutes min" else "Sleep timer canceled"
  }

  fun resetEqFlat() {
    val route = engineController.activeRoute()
    val currentProfile = engineController.snapshot.value.profile
    viewModelScope.launch {
      profileRepository.saveProfile(
        route,
        currentProfile.copy(
          preset = EqPreset.FLAT,
          curatedProfileKey = CuratedProfile.BALANCED.storageKey,
          customPresetId = null,
          bandsDb = EqPreset.FLAT.bandsDb,
          preAmpDb = 0f,
        ),
      )
    }
  }

  fun resetAudioEngine() {
    val status = engineController.resetDspEngine()
    toastMessage.value =
      when (status.backend) {
        DspBackend.DYNAMICS_PROCESSING -> "Audio engine reset — Limiter active"
        DspBackend.LEGACY_FALLBACK -> "Audio engine reset (legacy fallback mode)"
        DspBackend.STANDBY -> "Audio engine reset — Standby"
        DspBackend.ERROR -> "Audio engine reset failed: ${status.lastError ?: "unknown error"}"
      }
  }

  fun dismissBatteryBanner() {
    viewModelScope.launch { profileRepository.dismissBatteryBanner() }
  }

  fun dismissNotificationBanner() {
    viewModelScope.launch { profileRepository.dismissNotificationBanner() }
  }

  fun clearToastMessage() {
    toastMessage.value = null
  }

  companion object {
    fun factory(application: Application): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          val container = (application as ClearBoostApp).container
          return BoostViewModel(
            application = application,
            profileRepository = container.profileRepository,
            engineController = container.engineController,
          ) as T
        }
      }

    private fun checkBatteryOptimizationIgnored(context: Context): Boolean {
      val pm = context.getSystemService(PowerManager::class.java) ?: return true
      return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun checkNotificationPermission(context: Context): Boolean {
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
      return ContextCompat.checkSelfPermission(
        context,
        android.Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    }
  }
}
