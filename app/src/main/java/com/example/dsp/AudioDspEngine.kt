package com.example.dsp

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.util.Log
import com.example.data.DspBackend
import com.example.data.DspStatus
import com.example.data.EqBandSpec
import com.example.data.MbcDynamicsPreset
import com.example.data.RouteProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

class AudioDspEngine {
  private val lock = Any()

  private var dynamicsProcessing: DynamicsProcessing? = null
  private var legacyLoudnessEnhancer: LoudnessEnhancer? = null
  private var legacyEqualizer: Equalizer? = null

  private var activeSessionId: Int = 0
  private var lastEnabled: Boolean = false
  private var lastAbBypass: Boolean = false
  private var lastProfile: RouteProfile = RouteProfile()
  private var lastMediaVolumeRatio: Float = 0.7f

  private val _dspStatus = MutableStateFlow(DspStatus())
  val dspStatus: StateFlow<DspStatus> = _dspStatus.asStateFlow()

  fun apply(
    enabled: Boolean,
    profile: RouteProfile,
    mediaVolumeRatio: Float = lastMediaVolumeRatio,
    isAbBypass: Boolean = lastAbBypass,
    sessionId: Int = activeSessionId,
  ) {
    synchronized(lock) {
      if (sessionId != activeSessionId) {
        releaseInternal()
        activeSessionId = sessionId
      }

      lastEnabled = enabled
      lastAbBypass = isAbBypass
      lastProfile = profile
      lastMediaVolumeRatio = mediaVolumeRatio.coerceIn(0f, 1f)

      if (!enabled || profile.isEffectivelyFlatAndZero(lastMediaVolumeRatio)) {
        releaseInternal()
        _dspStatus.value =
          DspStatus(
            backend = DspBackend.STANDBY,
            sessionId = activeSessionId,
            isLimiterActive = false,
            isMbcActive = false,
            isAbBypass = false,
            limiterCeilingDb = EqBandSpec.LIMITER_THRESHOLD_DB,
            appliedGainDb = 0f,
            effectivePreAmpDb = 0f,
            lastError = null,
          )
        return
      }

      if (applyDynamicsProcessing(profile, lastMediaVolumeRatio, isAbBypass, activeSessionId)) {
        return
      }

      applyLegacyFallback(profile, lastMediaVolumeRatio, isAbBypass, activeSessionId)
    }
  }

  fun resetEngine(): DspStatus {
    synchronized(lock) {
      releaseInternal()
      if (!lastEnabled || lastProfile.isEffectivelyFlatAndZero(lastMediaVolumeRatio)) {
        val standby =
          DspStatus(
            backend = DspBackend.STANDBY,
            sessionId = activeSessionId,
            isLimiterActive = false,
            isMbcActive = false,
            isAbBypass = false,
            limiterCeilingDb = EqBandSpec.LIMITER_THRESHOLD_DB,
            appliedGainDb = 0f,
            effectivePreAmpDb = 0f,
            lastError = null,
          )
        _dspStatus.value = standby
        return standby
      }

      if (!applyDynamicsProcessing(lastProfile, lastMediaVolumeRatio, lastAbBypass, activeSessionId)) {
        applyLegacyFallback(lastProfile, lastMediaVolumeRatio, lastAbBypass, activeSessionId)
      }
      return _dspStatus.value
    }
  }

  fun release() {
    synchronized(lock) {
      releaseInternal()
      _dspStatus.value =
        DspStatus(
          backend = DspBackend.STANDBY,
          sessionId = activeSessionId,
          isLimiterActive = false,
          isMbcActive = false,
          isAbBypass = false,
          limiterCeilingDb = EqBandSpec.LIMITER_THRESHOLD_DB,
          appliedGainDb = 0f,
          effectivePreAmpDb = 0f,
          lastError = null,
        )
    }
  }

  private fun applyDynamicsProcessing(
    profile: RouteProfile,
    mediaVolumeRatio: Float,
    isAbBypass: Boolean,
    sessionId: Int,
  ): Boolean {
    return try {
      releaseLegacyInternal()

      val dp =
        dynamicsProcessing
          ?: createDynamicsProcessing(sessionId).also { created ->
            dynamicsProcessing = created
          }

      val combinedBands =
        if (isAbBypass) List(10) { 0f }
        else profile.effectiveCombinedBandsDb(mediaVolumeRatio)
      val effectivePreAmp =
        if (isAbBypass) 0f else profile.effectivePreAmpDb(mediaVolumeRatio)
      val boostDb = if (isAbBypass) 0f else profile.boostDb
      val balanceDb = if (isAbBypass) 0f else profile.channelBalanceDb

      // 1. Pre-EQ carries Auto/Manual Pre-Amp Trim uniformly before boost & Post-EQ.
      val preEq =
        DynamicsProcessing.Eq(true, true, EqBandSpec.TEN_BAND_UPPER_CUTOFFS_HZ.size).apply {
          EqBandSpec.TEN_BAND_UPPER_CUTOFFS_HZ.forEachIndexed { index, cutoff ->
            setBand(index, DynamicsProcessing.EqBand(true, cutoff, effectivePreAmp))
          }
        }
      dp.setPreEqAllChannelsTo(preEq)

      // 2. 3-Band Multiband Compressor (Low < 220 Hz, Mid 220-3500 Hz, High > 3500 Hz).
      val mbcPreset = if (isAbBypass) MbcDynamicsPreset.OFF else profile.mbcPreset
      val mbcEnabled = mbcPreset != MbcDynamicsPreset.OFF
      val mbc =
        DynamicsProcessing.Mbc(true, mbcEnabled, 3).apply {
          setBand(
            0,
            DynamicsProcessing.MbcBand(
              mbcEnabled,
              220f,
              8f,
              90f,
              mbcPreset.lowRatio,
              mbcPreset.lowThresholdDb,
              4f,
              -80f,
              1f,
              0f,
              if (mbcPreset == MbcDynamicsPreset.PUNCHY_BASS) 1.0f else 0f,
            ),
          )
          setBand(
            1,
            DynamicsProcessing.MbcBand(
              mbcEnabled,
              3500f,
              5f,
              70f,
              mbcPreset.midRatio,
              mbcPreset.midThresholdDb,
              4f,
              -80f,
              1f,
              0f,
              if (mbcPreset == MbcDynamicsPreset.BROADCAST) 1.2f else 0f,
            ),
          )
          setBand(
            2,
            DynamicsProcessing.MbcBand(
              mbcEnabled,
              20000f,
              3f,
              50f,
              mbcPreset.highRatio,
              mbcPreset.highThresholdDb,
              4f,
              -80f,
              1f,
              0f,
              0f,
            ),
          )
        }
      dp.setMbcAllChannelsTo(mbc)

      // 3. Post-EQ shapes the 10-band curve (Manual + Target Tuning + ISO 226).
      val postEq =
        DynamicsProcessing.Eq(true, true, EqBandSpec.TEN_BAND_UPPER_CUTOFFS_HZ.size).apply {
          EqBandSpec.TEN_BAND_UPPER_CUTOFFS_HZ.forEachIndexed { index, cutoff ->
            setBand(
              index,
              DynamicsProcessing.EqBand(true, cutoff, combinedBands.getOrElse(index) { 0f }),
            )
          }
        }
      dp.setPostEqAllChannelsTo(postEq)

      // 4. Per-channel input gain + stereo channel balance (attenuate opposite channel cleanly).
      val leftTrim = if (balanceDb > 0f) -balanceDb else 0f
      val rightTrim = if (balanceDb < 0f) balanceDb else 0f
      dp.setInputGainbyChannel(0, boostDb + leftTrim)
      dp.setInputGainbyChannel(1, boostDb + rightTrim)

      // 5. Brickwall anti-clipping Limiter stage (-0.5 dB ceiling).
      val limiter =
        DynamicsProcessing.Limiter(
          true,
          !isAbBypass,
          0,
          1.0f,
          60.0f,
          10.0f,
          EqBandSpec.LIMITER_THRESHOLD_DB,
          0.0f,
        )
      dp.setLimiterAllChannelsTo(limiter)

      if (!dp.enabled) {
        dp.enabled = true
      }

      _dspStatus.value =
        DspStatus(
          backend = DspBackend.DYNAMICS_PROCESSING,
          sessionId = sessionId,
          isLimiterActive = !isAbBypass,
          isMbcActive = mbcEnabled,
          isAbBypass = isAbBypass,
          limiterCeilingDb = EqBandSpec.LIMITER_THRESHOLD_DB,
          appliedGainDb = boostDb + effectivePreAmp,
          effectivePreAmpDb = effectivePreAmp,
          lastError = null,
        )
      true
    } catch (t: Throwable) {
      Log.w(TAG, "DynamicsProcessing unavailable on this session/device, falling back", t)
      releaseDynamicsProcessingInternal()
      false
    }
  }

  private fun createDynamicsProcessing(sessionId: Int): DynamicsProcessing {
    val config =
      DynamicsProcessing.Config.Builder(
          DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
          2,
          true,
          EqBandSpec.TEN_BAND_UPPER_CUTOFFS_HZ.size,
          true,
          3,
          true,
          EqBandSpec.TEN_BAND_UPPER_CUTOFFS_HZ.size,
          true,
        )
        .setPreferredFrameDuration(10.0f)
        .setInputGainByChannelIndex(0, 0.0f)
        .setInputGainByChannelIndex(1, 0.0f)
        .build()

    return DynamicsProcessing(0, sessionId, config)
  }

  private fun applyLegacyFallback(
    profile: RouteProfile,
    mediaVolumeRatio: Float,
    isAbBypass: Boolean,
    sessionId: Int,
  ) {
    var anyAttached = false
    var errorMessage: String? = null

    val effectivePreAmp =
      if (isAbBypass) 0f else profile.effectivePreAmpDb(mediaVolumeRatio)
    val effectiveBoostDb =
      if (isAbBypass) 0f else (profile.boostDb + effectivePreAmp).coerceAtLeast(0f)
    val combinedBands =
      if (isAbBypass) List(10) { 0f } else profile.effectiveCombinedBandsDb(mediaVolumeRatio)

    try {
      val enhancer =
        legacyLoudnessEnhancer
          ?: LoudnessEnhancer(sessionId).also { legacyLoudnessEnhancer = it }
      enhancer.setTargetGain((effectiveBoostDb * 100f).toInt())
      enhancer.enabled = !isAbBypass && effectiveBoostDb > 0.05f
      anyAttached = true
    } catch (t: Throwable) {
      Log.w(TAG, "LoudnessEnhancer fallback failed", t)
      errorMessage = t.localizedMessage
      releaseLegacyLoudnessInternal()
    }

    try {
      val eq =
        legacyEqualizer ?: Equalizer(0, sessionId).also { legacyEqualizer = it }
      val bandCount = eq.numberOfBands.toInt().coerceAtLeast(0)
      val range = eq.bandLevelRange
      val minMb = range.getOrElse(0) { -1500 }.toFloat()
      val maxMb = range.getOrElse(1) { 1500 }.toFloat()

      for (bandIdx in 0 until bandCount) {
        val centerHz = eq.getCenterFreq(bandIdx.toShort()) / 1000f
        val targetDb = interpolateGainForFrequency(centerHz, combinedBands)
        val targetMb = (targetDb * 100f).coerceIn(minMb, maxMb).toInt().toShort()
        eq.setBandLevel(bandIdx.toShort(), targetMb)
      }
      eq.enabled = !isAbBypass && combinedBands.any { abs(it) >= 0.05f }
      anyAttached = true
    } catch (t: Throwable) {
      Log.w(TAG, "Equalizer fallback failed", t)
      if (errorMessage == null) errorMessage = t.localizedMessage
      releaseLegacyEqInternal()
    }

    _dspStatus.value =
      if (anyAttached) {
        DspStatus(
          backend = DspBackend.LEGACY_FALLBACK,
          sessionId = sessionId,
          isLimiterActive = false,
          isMbcActive = false,
          isAbBypass = isAbBypass,
          limiterCeilingDb = 0f,
          appliedGainDb = effectiveBoostDb,
          effectivePreAmpDb = effectivePreAmp,
          lastError = errorMessage,
        )
      } else {
        DspStatus(
          backend = DspBackend.ERROR,
          sessionId = sessionId,
          isLimiterActive = false,
          isMbcActive = false,
          isAbBypass = false,
          limiterCeilingDb = 0f,
          appliedGainDb = 0f,
          effectivePreAmpDb = 0f,
          lastError = errorMessage ?: "Audio effect hardware rejected attachment",
        )
      }
  }

  private fun interpolateGainForFrequency(hz: Float, tenBandsDb: List<Float>): Float {
    val freqs = EqBandSpec.TEN_BAND_FREQUENCIES_HZ
    if (hz <= freqs.first()) return tenBandsDb.firstOrNull() ?: 0f
    if (hz >= freqs.last()) return tenBandsDb.lastOrNull() ?: 0f

    var nearestIndex = 0
    var minDiff = Float.MAX_VALUE
    freqs.forEachIndexed { index, refHz ->
      val diff = abs(refHz - hz)
      if (diff < minDiff) {
        minDiff = diff
        nearestIndex = index
      }
    }
    return tenBandsDb.getOrElse(nearestIndex) { 0f }
  }

  private fun releaseInternal() {
    releaseDynamicsProcessingInternal()
    releaseLegacyInternal()
  }

  private fun releaseDynamicsProcessingInternal() {
    dynamicsProcessing?.let { dp ->
      runCatching { dp.enabled = false }
      runCatching { dp.release() }
    }
    dynamicsProcessing = null
  }

  private fun releaseLegacyInternal() {
    releaseLegacyLoudnessInternal()
    releaseLegacyEqInternal()
  }

  private fun releaseLegacyLoudnessInternal() {
    legacyLoudnessEnhancer?.let { enhancer ->
      runCatching { enhancer.enabled = false }
      runCatching { enhancer.release() }
    }
    legacyLoudnessEnhancer = null
  }

  private fun releaseLegacyEqInternal() {
    legacyEqualizer?.let { eq ->
      runCatching { eq.enabled = false }
      runCatching { eq.release() }
    }
    legacyEqualizer = null
  }

  companion object {
    private const val TAG = "ClearBoostDspEngine"
  }
}
