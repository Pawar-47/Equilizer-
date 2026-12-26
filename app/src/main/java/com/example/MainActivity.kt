package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.BoostScreen
import com.example.ui.BoostViewModel
import com.example.ui.theme.ClearBoostTheme

class MainActivity : ComponentActivity() {

  private val viewModel: BoostViewModel by viewModels {
    BoostViewModel.factory(application)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      ClearBoostTheme(
        themeMode = uiState.themeMode,
        accentTheme = uiState.accentTheme,
      ) {
        BoostScreen(
          uiState = uiState,
          onSelectTab = viewModel::selectTab,
          onSelectThemeMode = viewModel::setThemeMode,
          onSelectAccentTheme = viewModel::setAccentTheme,
          onToggleMaster = viewModel::toggleMaster,
          onBoostChange = viewModel::setBoostPercent,
          onSelectCuratedProfile = viewModel::selectCuratedProfile,
          onSelectCustomPreset = viewModel::selectCustomPreset,
          onSaveCustomPreset = viewModel::saveCurrentAsCustomPreset,
          onDeleteCustomPreset = viewModel::deleteCustomPreset,
          onSelectEqMode = viewModel::setEqMode,
          onToggleEqEnabled = viewModel::setEqEnabled,
          onBandChange = viewModel::updateBandGain,
          onToggleAutoPreAmp = viewModel::setAutoPreAmp,
          onSelectTargetTuning = viewModel::selectTargetTuning,
          onToggleVoiceEnhancement = viewModel::setVoiceEnhancementEnabled,
          onVoiceClarityChange = viewModel::setVoiceClarity,
          onVoiceNoiseReductionChange = viewModel::setVoiceNoiseReduction,
          onVoicePresenceChange = viewModel::setVoicePresence,
          onBassLevelChange = viewModel::setBassLevel,
          onSubBassChange = viewModel::setBassSubGain,
          onPunchChange = viewModel::setBassPunchGain,
          onWarmthChange = viewModel::setBassWarmthGain,
          onToggleDeepBassMode = viewModel::setDeepBassMode,
          onSelectMbcPreset = viewModel::selectMbcPreset,
          onBalanceChange = viewModel::updateChannelBalance,
          onToggleIsoLoudness = viewModel::setIsoLoudnessEnabled,
          onSelectSafeCeiling = viewModel::setSafeBoostCeiling,
          onStartSleepTimer = viewModel::startSleepTimer,
          onResetFlat = viewModel::resetEqFlat,
          onResetEngine = viewModel::resetAudioEngine,
          onRefreshRoute = viewModel::refreshSystemStatus,
          onNotificationPermissionResult = viewModel::onNotificationPermissionResult,
          onDismissNotificationBanner = viewModel::dismissNotificationBanner,
          onClearToast = viewModel::clearToastMessage,
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshSystemStatus()
  }
}
