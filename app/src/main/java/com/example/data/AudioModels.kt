package com.example.data

import kotlin.math.abs

enum class OutputRoute(val storageKey: String) {
  SPEAKER("speaker"),
  WIRED("wired"),
  BLUETOOTH("bluetooth"),
}

data class RouteState(
  val route: OutputRoute = OutputRoute.SPEAKER,
  val deviceName: String? = null,
  val isBluetoothAbsoluteVolumeNote: Boolean = false,
)

enum class BoostTab {
  BOOST,      // Home
  EQUALIZER,  // EQ
  VOICE,      // Voice
  BASS,       // Bass Studio
  PROFILES,   // Sound Profiles
  STUDIO,     // More / Settings
}

enum class EqMode(val storageKey: String, val displayName: String) {
  SMART("smart", "Smart"),
  MANUAL("manual", "Manual"),
  PRESETS("presets", "Presets"),
}

enum class ThemeMode(val storageKey: String, val displayName: String) {
  SYSTEM("system", "System"),
  LIGHT("light", "Light"),
  DARK("dark", "Dark"),
}

enum class AccentTheme(
  val storageKey: String,
  val displayName: String,
  val darkPrimaryHex: Long,
  val darkContainerHex: Long,
  val lightPrimaryHex: Long,
  val lightContainerHex: Long,
) {
  DYNAMIC("dynamic", "System Dynamic", 0xFF2B84FF, 0xFF122C54, 0xFF1D6BFF, 0xFFDBEAFE),
  ELECTRIC_CYAN("cyan", "Acoustic Cyan", 0xFF5BC4FF, 0xFF0E324D, 0xFF0284C7, 0xFFE0F2FE),
  COBALT_BLUE("cobalt", "ClearBoost Blue", 0xFF2B84FF, 0xFF122C54, 0xFF1D6BFF, 0xFFDBEAFE),
  VIOLET_PULSE("violet", "Hi-Res Violet", 0xFFB794F4, 0xFF2B1D4A, 0xFF6D28D9, 0xFFEDE9FE),
  AMBER_GOLD("amber", "Tube Warmth", 0xFFE5A96D, 0xFF3A2814, 0xFFB45309, 0xFFFEF3C7),
  CRIMSON_PRO("crimson", "Monitor Coral", 0xFFFF6B81, 0xFF45121D, 0xFFBE123C, 0xFFFFE4E6),
}

enum class EqPreset(
  val storageKey: String,
  val bandsDb: List<Float>,
  val preAmpDb: Float,
) {
  FLAT(
    storageKey = "flat",
    bandsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    preAmpDb = 0f,
  ),
  CLEAR_VOICE(
    storageKey = "clear_voice",
    bandsDb = listOf(-4.5f, -3.5f, -2.0f, -0.5f, 1.5f, 3.5f, 4.5f, 4.0f, 1.5f, 0.0f),
    preAmpDb = 0f,
  ),
  MOVIES(
    storageKey = "movies",
    bandsDb = listOf(2.0f, 1.5f, 0.5f, 0.0f, 1.0f, 2.5f, 3.5f, 2.5f, 1.5f, 1.0f),
    preAmpDb = -1.0f,
  ),
  DEEP_BASS(
    storageKey = "deep_bass",
    bandsDb = listOf(5.5f, 4.5f, 3.0f, 1.0f, -0.5f, 0.0f, 0.5f, 1.0f, 1.5f, 1.0f),
    preAmpDb = -2.5f,
  ),
  CUSTOM(
    storageKey = "custom",
    bandsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
    preAmpDb = 0f,
  ),
}

enum class CuratedProfile(
  val storageKey: String,
  val title: String,
  val subtitle: String,
  val eqPreset: EqPreset,
  val bandsDb: List<Float>,
  val preAmpDb: Float,
  val mbcPreset: MbcDynamicsPreset = MbcDynamicsPreset.OFF,
) {
  BALANCED(
    storageKey = "balanced",
    title = "Balanced",
    subtitle = "Natural and clear",
    eqPreset = EqPreset.FLAT,
    bandsDb = EqPreset.FLAT.bandsDb,
    preAmpDb = 0f,
  ),
  HIFI(
    storageKey = "hifi",
    title = "Hi-Fi",
    subtitle = "Crisp studio contour",
    eqPreset = EqPreset.CUSTOM,
    bandsDb = listOf(1.5f, 3.0f, 5.0f, 6.0f, 4.0f, 1.5f, 0.5f, 3.0f, 4.5f, 2.5f),
    preAmpDb = -2.5f,
  ),
  MUSIC(
    storageKey = "music",
    title = "Music",
    subtitle = "Rich and detailed",
    eqPreset = EqPreset.CUSTOM,
    bandsDb = listOf(2.5f, 2.0f, 1.0f, 0.0f, 0.5f, 1.5f, 2.5f, 3.0f, 2.5f, 2.0f),
    preAmpDb = -1.5f,
  ),
  CINEMA(
    storageKey = "cinema",
    title = "Cinema",
    subtitle = "Immersive sound",
    eqPreset = EqPreset.MOVIES,
    bandsDb = EqPreset.MOVIES.bandsDb,
    preAmpDb = EqPreset.MOVIES.preAmpDb,
    mbcPreset = MbcDynamicsPreset.TRANSPARENT,
  ),
  PODCAST(
    storageKey = "podcast",
    title = "Podcast",
    subtitle = "Clear voices",
    eqPreset = EqPreset.CLEAR_VOICE,
    bandsDb = EqPreset.CLEAR_VOICE.bandsDb,
    preAmpDb = EqPreset.CLEAR_VOICE.preAmpDb,
    mbcPreset = MbcDynamicsPreset.BROADCAST,
  ),
  BASS(
    storageKey = "bass",
    title = "Bass",
    subtitle = "Deep and powerful",
    eqPreset = EqPreset.DEEP_BASS,
    bandsDb = EqPreset.DEEP_BASS.bandsDb,
    preAmpDb = EqPreset.DEEP_BASS.preAmpDb,
    mbcPreset = MbcDynamicsPreset.PUNCHY_BASS,
  ),
  CLASSICAL(
    storageKey = "classical",
    title = "Classical",
    subtitle = "Pure and elegant",
    eqPreset = EqPreset.CUSTOM,
    bandsDb = listOf(1.0f, 0.5f, 0.0f, 0.5f, 1.0f, 1.0f, 1.5f, 2.5f, 3.0f, 3.5f),
    preAmpDb = -1.0f,
  ),
}

enum class HeadphoneTargetTuning(
  val storageKey: String,
  val displayName: String,
  val subtitle: String,
  val bandsDb: List<Float>,
) {
  PURE_NONE(
    storageKey = "none",
    displayName = "Pure (None)",
    subtitle = "No target curve applied",
    bandsDb = listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
  ),
  HARMAN_IN_EAR(
    storageKey = "harman_ie",
    displayName = "Harman In-Ear",
    subtitle = "Neutral sub-bass & clear upper-mids",
    bandsDb = listOf(1.5f, 1.0f, -0.5f, -1.0f, 0.0f, 0.5f, 1.5f, 2.5f, 1.0f, -0.5f),
  ),
  STUDIO_NEUTRAL(
    storageKey = "studio_ref",
    displayName = "Studio Reference",
    subtitle = "Balanced monitor flat response",
    bandsDb = listOf(0.5f, 0.0f, 0.0f, 0.0f, 0.0f, 0.5f, 1.0f, 0.5f, 0.0f, 0.5f),
  ),
  WARM_EARBUDS(
    storageKey = "warm_earbuds",
    displayName = "Warm Earbuds Fix",
    subtitle = "Tames muddy mid-bass & lifts clarity",
    bandsDb = listOf(1.0f, 0.5f, -1.5f, -1.5f, 0.0f, 1.5f, 2.5f, 2.0f, 1.0f, 0.5f),
  ),
  OPEN_AIRY(
    storageKey = "open_airy",
    displayName = "Open-Back Airy",
    subtitle = "Sub-bass extension + sparkling highs",
    bandsDb = listOf(2.5f, 2.0f, 1.0f, 0.0f, 0.0f, 0.5f, 1.0f, 1.5f, 2.5f, 3.0f),
  ),
  SPEAKER_RESCUE(
    storageKey = "speaker_rescue",
    displayName = "Speaker Rescue",
    subtitle = "Cuts unusable sub-rumble for micro-speakers",
    bandsDb = listOf(-6.0f, -4.0f, -1.5f, 1.5f, 2.5f, 3.0f, 3.5f, 2.5f, 1.0f, 0.0f),
  ),
}

enum class MbcDynamicsPreset(
  val storageKey: String,
  val displayName: String,
  val lowThresholdDb: Float,
  val lowRatio: Float,
  val midThresholdDb: Float,
  val midRatio: Float,
  val highThresholdDb: Float,
  val highRatio: Float,
) {
  OFF(
    storageKey = "off",
    displayName = "Off",
    lowThresholdDb = 0f,
    lowRatio = 1f,
    midThresholdDb = 0f,
    midRatio = 1f,
    highThresholdDb = 0f,
    highRatio = 1f,
  ),
  TRANSPARENT(
    storageKey = "transparent",
    displayName = "Transparent",
    lowThresholdDb = -18f,
    lowRatio = 1.6f,
    midThresholdDb = -16f,
    midRatio = 1.5f,
    highThresholdDb = -16f,
    highRatio = 1.5f,
  ),
  PUNCHY_BASS(
    storageKey = "punchy",
    displayName = "Tight Punch",
    lowThresholdDb = -20f,
    lowRatio = 2.4f,
    midThresholdDb = -15f,
    midRatio = 1.7f,
    highThresholdDb = -16f,
    highRatio = 1.8f,
  ),
  BROADCAST(
    storageKey = "broadcast",
    displayName = "Broadcast",
    lowThresholdDb = -22f,
    lowRatio = 2.5f,
    midThresholdDb = -20f,
    midRatio = 2.8f,
    highThresholdDb = -18f,
    highRatio = 2.2f,
  ),
}

data class CustomUserPreset(
  val id: String,
  val name: String,
  val bandsDb: List<Float>,
  val preAmpDb: Float,
)

object EqBandSpec {
  val TEN_BAND_FREQUENCIES_HZ =
    listOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)

  val TEN_BAND_UPPER_CUTOFFS_HZ =
    listOf(44f, 88f, 177f, 355f, 710f, 1420f, 2840f, 5680f, 11360f, 20000f)

  val TEN_BAND_LABELS =
    listOf("32", "64", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

  val FIVE_BAND_ANCHOR_INDICES = listOf(1, 3, 5, 7, 9)
  val FIVE_BAND_LABELS = listOf("64", "250", "1k", "4k", "16k")

  private val ISO_CONTOUR_MAX_DB =
    listOf(3.5f, 2.8f, 1.5f, 0.5f, 0.0f, 0.0f, 0.5f, 1.0f, 1.8f, 2.2f)

  const val MIN_BAND_DB = -12f
  const val MAX_BAND_DB = 12f
  const val MIN_PREAMP_DB = -12f
  const val MAX_PREAMP_DB = 6f
  const val MAX_BOOST_DB = 12f
  const val LIMITER_THRESHOLD_DB = -0.5f
  const val MAX_BALANCE_OFFSET_DB = 6f

  fun isoContourForVolume(volumeRatio: Float): List<Float> {
    val weight = ((0.65f - volumeRatio.coerceIn(0f, 1f)) / 0.65f).coerceIn(0f, 1f)
    return ISO_CONTOUR_MAX_DB.map { it * weight }
  }

  fun interpolateFiveToTenBands(fiveBands: List<Float>): List<Float> {
    if (fiveBands.size != 5) return List(10) { 0f }
    val b0 = fiveBands[0]
    val b1 = fiveBands[1]
    val b2 = fiveBands[2]
    val b3 = fiveBands[3]
    val b4 = fiveBands[4]
    return listOf(
      (b0 * 0.9f).coerceIn(MIN_BAND_DB, MAX_BAND_DB),
      b0,
      ((b0 + b1) * 0.5f).coerceIn(MIN_BAND_DB, MAX_BAND_DB),
      b1,
      ((b1 + b2) * 0.5f).coerceIn(MIN_BAND_DB, MAX_BAND_DB),
      b2,
      ((b2 + b3) * 0.5f).coerceIn(MIN_BAND_DB, MAX_BAND_DB),
      b3,
      ((b3 + b4) * 0.5f).coerceIn(MIN_BAND_DB, MAX_BAND_DB),
      b4,
    )
  }

  fun extractFiveFromTenBands(tenBands: List<Float>): List<Float> {
    if (tenBands.size != 10) return List(5) { 0f }
    return FIVE_BAND_ANCHOR_INDICES.map { tenBands[it] }
  }
}

data class RouteProfile(
  val boostPercent: Int = 0,
  val preset: EqPreset = EqPreset.FLAT,
  val curatedProfileKey: String = CuratedProfile.BALANCED.storageKey,
  val customPresetId: String? = null,
  val bandsDb: List<Float> = EqPreset.FLAT.bandsDb,
  val preAmpDb: Float = 0f,
  val autoPreAmpEnabled: Boolean = true,
  val eqMode: EqMode = EqMode.SMART,
  val isEqEnabled: Boolean = true,
  val targetTuning: HeadphoneTargetTuning = HeadphoneTargetTuning.PURE_NONE,
  val mbcPreset: MbcDynamicsPreset = MbcDynamicsPreset.OFF,
  val channelBalanceDb: Float = 0f,
  val isoLoudnessEnabled: Boolean = false,
  val maxSafeBoostPercent: Int = 100,
  val isProTenBand: Boolean = true,
  // Voice Studio parameters
  val voiceEnhancementEnabled: Boolean = false,
  val voiceClarityPercent: Int = 80,
  val voiceNoiseReductionPercent: Int = 70,
  val voicePresencePercent: Int = 75,
  // Bass Studio parameters
  val bassLevelPercent: Int = 80,
  val bassSubGainDb: Float = 6f,
  val bassPunchGainDb: Float = 4f,
  val bassWarmthGainDb: Float = 3f,
  val deepBassModeEnabled: Boolean = false,
) {
  val clampedBoostPercent: Int
    get() = boostPercent.coerceIn(0, maxSafeBoostPercent.coerceIn(50, 100))

  val boostDb: Float
    get() = (clampedBoostPercent / 100f) * EqBandSpec.MAX_BOOST_DB

  val isHighBoostCaution: Boolean
    get() = clampedBoostPercent > 70

  fun effectiveCombinedBandsDb(mediaVolumeRatio: Float): List<Float> {
    val iso =
      if (isoLoudnessEnabled) EqBandSpec.isoContourForVolume(mediaVolumeRatio)
      else List(10) { 0f }

    val voiceContour =
      if (voiceEnhancementEnabled) {
        val clarity = voiceClarityPercent.coerceIn(0, 100) / 100f
        val nr = voiceNoiseReductionPercent.coerceIn(0, 100) / 100f
        val presence = voicePresencePercent.coerceIn(0, 100) / 100f
        listOf(
          -5.5f * nr,
          -4.5f * nr,
          -2.5f * nr,
          -0.5f * nr,
          2.0f * presence,
          3.2f * presence,
          4.5f * clarity,
          4.0f * clarity,
          2.0f * presence,
          -1.0f * nr,
        )
      } else {
        List(10) { 0f }
      }

    val bassContour =
      if (deepBassModeEnabled) {
        val scale = bassLevelPercent.coerceIn(0, 100) / 100f
        val sub = bassSubGainDb.coerceIn(0f, 12f) * scale
        val punch = bassPunchGainDb.coerceIn(0f, 12f) * scale
        val warmth = bassWarmthGainDb.coerceIn(0f, 12f) * scale
        listOf(
          sub,
          sub * 0.85f,
          punch,
          punch * 0.75f + warmth * 0.35f,
          warmth * 0.75f,
          0f,
          0f,
          0f,
          0f,
          0f,
        )
      } else {
        List(10) { 0f }
      }

    return List(10) { index ->
      val manual = if (isEqEnabled) bandsDb.getOrElse(index) { 0f } else 0f
      val target = targetTuning.bandsDb.getOrElse(index) { 0f }
      val contour = iso.getOrElse(index) { 0f }
      val voice = voiceContour.getOrElse(index) { 0f }
      val bass = bassContour.getOrElse(index) { 0f }
      (manual + target + contour + voice + bass).coerceIn(
        EqBandSpec.MIN_BAND_DB,
        EqBandSpec.MAX_BAND_DB,
      )
    }
  }

  fun effectivePreAmpDb(mediaVolumeRatio: Float): Float {
    if (!autoPreAmpEnabled) return preAmpDb
    val peakPositiveBand =
      effectiveCombinedBandsDb(mediaVolumeRatio).maxOrNull()?.coerceAtLeast(0f) ?: 0f
    val autoTrim = -(peakPositiveBand * 0.65f)
    return minOf(preAmpDb, autoTrim)
      .coerceIn(EqBandSpec.MIN_PREAMP_DB, EqBandSpec.MAX_PREAMP_DB)
  }

  fun isEffectivelyFlatAndZero(mediaVolumeRatio: Float = 1f): Boolean {
    val combined = effectiveCombinedBandsDb(mediaVolumeRatio)
    return clampedBoostPercent == 0 &&
      abs(preAmpDb) < 0.05f &&
      combined.all { abs(it) < 0.05f } &&
      mbcPreset == MbcDynamicsPreset.OFF &&
      abs(channelBalanceDb) < 0.05f &&
      !voiceEnhancementEnabled &&
      !deepBassModeEnabled
  }
}

enum class DspBackend {
  STANDBY,
  DYNAMICS_PROCESSING,
  LEGACY_FALLBACK,
  ERROR,
}

data class DspStatus(
  val backend: DspBackend = DspBackend.STANDBY,
  val sessionId: Int = 0,
  val isLimiterActive: Boolean = false,
  val isMbcActive: Boolean = false,
  val isAbBypass: Boolean = false,
  val limiterCeilingDb: Float = EqBandSpec.LIMITER_THRESHOLD_DB,
  val appliedGainDb: Float = 0f,
  val effectivePreAmpDb: Float = 0f,
  val lastError: String? = null,
)

data class BoostUiState(
  val selectedTab: BoostTab = BoostTab.BOOST,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val accentTheme: AccentTheme = AccentTheme.DYNAMIC,
  val isMasterEnabled: Boolean = false,
  val isAbBypassActive: Boolean = false,
  val routeState: RouteState = RouteState(),
  val profile: RouteProfile = RouteProfile(),
  val customPresets: List<CustomUserPreset> = emptyList(),
  val dspStatus: DspStatus = DspStatus(),
  val mediaVolumeRatio: Float = 0.7f,
  val isMusicActive: Boolean = false,
  val sleepTimerRemainingSec: Int? = null,
  val isEqExpanded: Boolean = true,
  val isBatteryOptimizationIgnored: Boolean = true,
  val isBatteryBannerDismissed: Boolean = false,
  val isNotificationPermissionGranted: Boolean = true,
  val isNotificationBannerDismissed: Boolean = false,
  val statusToastMessage: String? = null,
)
