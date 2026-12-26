package com.example

import com.example.data.EqBandSpec
import com.example.data.EqPreset
import com.example.data.HeadphoneTargetTuning
import com.example.data.MbcDynamicsPreset
import com.example.data.RouteProfile
import com.example.service.ActiveAudioSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClearBoostUnitTest {

  @Test
  fun boostPercentMapsHonestlyToTwelveDecibelsWithSafeCeiling() {
    assertEquals(0f, RouteProfile(boostPercent = 0).boostDb, 0.001f)
    assertEquals(6f, RouteProfile(boostPercent = 50).boostDb, 0.001f)
    assertEquals(8.4f, RouteProfile(boostPercent = 70).boostDb, 0.001f)
    assertEquals(12f, RouteProfile(boostPercent = 100).boostDb, 0.001f)

    // Safe gain ceiling caps effective boost
    val capped = RouteProfile(boostPercent = 90, maxSafeBoostPercent = 70)
    assertEquals(70, capped.clampedBoostPercent)
    assertEquals(8.4f, capped.boostDb, 0.001f)
  }

  @Test
  fun autoPreampCompensatesPeakBoostToProtectHeadroom() {
    val profile =
      RouteProfile(
        preset = EqPreset.DEEP_BASS,
        bandsDb = EqPreset.DEEP_BASS.bandsDb,
        preAmpDb = 0f,
        autoPreAmpEnabled = true,
      )
    val autoTrim = profile.effectivePreAmpDb(mediaVolumeRatio = 1f)
    // Peak positive band in DEEP_BASS is +5.5 dB -> 5.5 * -0.65 = -3.575 dB
    assertEquals(-3.575f, autoTrim, 0.01f)
  }

  @Test
  fun targetTuningAndIsoContourCombineCleanly() {
    val profile =
      RouteProfile(
        bandsDb = List(10) { 0f },
        targetTuning = HeadphoneTargetTuning.HARMAN_IN_EAR,
        isoLoudnessEnabled = true,
      )
    val lowVolumeCombined = profile.effectiveCombinedBandsDb(mediaVolumeRatio = 0.0f)
    val highVolumeCombined = profile.effectiveCombinedBandsDb(mediaVolumeRatio = 0.9f)

    // At 0% media volume, ISO 226 adds sub-bass contour on top of Harman In-Ear (+1.5 + 3.5 = +5.0 dB)
    assertEquals(5.0f, lowVolumeCombined[0], 0.01f)
    // Above 65% media volume, ISO 226 tapers cleanly to 0, leaving only Harman In-Ear (+1.5 dB)
    assertEquals(1.5f, highVolumeCombined[0], 0.01f)
  }

  @Test
  fun flatAndZeroStopsForegroundServiceUnlessMbcOrBalanceActive() {
    val flatZero = RouteProfile(boostPercent = 0, preset = EqPreset.FLAT)
    assertTrue(flatZero.isEffectivelyFlatAndZero())
    assertFalse(ActiveAudioSnapshot(isMasterEnabled = true, profile = flatZero).shouldRunService)

    val withMbc = flatZero.copy(mbcPreset = MbcDynamicsPreset.TRANSPARENT)
    assertFalse(withMbc.isEffectivelyFlatAndZero())
    assertTrue(ActiveAudioSnapshot(isMasterEnabled = true, profile = withMbc).shouldRunService)

    val withBalance = flatZero.copy(channelBalanceDb = -2.0f)
    assertFalse(withBalance.isEffectivelyFlatAndZero())
    assertTrue(ActiveAudioSnapshot(isMasterEnabled = true, profile = withBalance).shouldRunService)
  }

  @Test
  fun fiveBandInterpolatesSmoothlyToTenBands() {
    val five = listOf(4f, 0f, -2f, 2f, 6f)
    val ten = EqBandSpec.interpolateFiveToTenBands(five)
    assertEquals(10, ten.size)
    assertEquals(4f, ten[1], 0.001f)
    assertEquals(2f, ten[2], 0.001f)
    assertEquals(0f, ten[3], 0.001f)
    assertEquals(-1f, ten[4], 0.001f)
    assertEquals(-2f, ten[5], 0.001f)
    assertEquals(0f, ten[6], 0.001f)
    assertEquals(2f, ten[7], 0.001f)
    assertEquals(4f, ten[8], 0.001f)
    assertEquals(6f, ten[9], 0.001f)
  }

  @Test
  fun themeModeAndAccentDefaultsAreValid() {
    val state = com.example.data.BoostUiState()
    assertEquals(com.example.data.ThemeMode.SYSTEM, state.themeMode)
    assertEquals(com.example.data.AccentTheme.DYNAMIC, state.accentTheme)
    assertEquals(3, com.example.data.ThemeMode.entries.size)
    assertEquals(6, com.example.data.AccentTheme.entries.size)
  }

  @Test
  fun voiceAndBassStudioShapeDspBandsCleanly() {
    val voiceProfile =
      RouteProfile(
        voiceEnhancementEnabled = true,
        voiceClarityPercent = 100,
        voiceNoiseReductionPercent = 100,
        voicePresencePercent = 100,
      )
    val voiceBands = voiceProfile.effectiveCombinedBandsDb(1f)
    assertTrue(voiceBands[0] < 0f)
    assertTrue(voiceBands[6] > 0f)
    assertFalse(voiceProfile.isEffectivelyFlatAndZero())

    val bassProfile =
      RouteProfile(
        deepBassModeEnabled = true,
        bassLevelPercent = 50,
        bassSubGainDb = 8f,
        bassPunchGainDb = 4f,
        bassWarmthGainDb = 2f,
      )
    val bassBands = bassProfile.effectiveCombinedBandsDb(1f)
    assertEquals(4.0f, bassBands[0], 0.01f)
    assertEquals(2.0f, bassBands[2], 0.01f)
    assertFalse(bassProfile.isEffectivelyFlatAndZero())
  }
}
