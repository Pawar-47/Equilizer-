package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.Locale

private val Context.clearBoostDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "clearboost_profiles")

class ProfileRepository(private val context: Context) {

  private object Keys {
    val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ACCENT_THEME = stringPreferencesKey("accent_theme")
    val BATTERY_BANNER_DISMISSED = booleanPreferencesKey("battery_banner_dismissed")
    val NOTIFICATION_BANNER_DISMISSED = booleanPreferencesKey("notification_banner_dismissed")
    val CUSTOM_PRESETS_JSON = stringPreferencesKey("custom_presets_json")

    fun boostPercent(route: OutputRoute) =
      intPreferencesKey("${route.storageKey}_boost_percent")

    fun preset(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_preset")

    fun curatedProfile(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_curated_profile")

    fun customPresetId(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_custom_preset_id")

    fun bandsCsv(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_bands_csv")

    fun preAmpDb(route: OutputRoute) =
      floatPreferencesKey("${route.storageKey}_preamp_db")

    fun autoPreAmp(route: OutputRoute) =
      booleanPreferencesKey("${route.storageKey}_auto_preamp")

    fun eqMode(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_eq_mode")

    fun eqEnabled(route: OutputRoute) =
      booleanPreferencesKey("${route.storageKey}_eq_enabled")

    fun targetTuning(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_target_tuning")

    fun mbcPreset(route: OutputRoute) =
      stringPreferencesKey("${route.storageKey}_mbc_preset")

    fun channelBalanceDb(route: OutputRoute) =
      floatPreferencesKey("${route.storageKey}_channel_balance_db")

    fun isoLoudness(route: OutputRoute) =
      booleanPreferencesKey("${route.storageKey}_iso_loudness")

    fun maxSafeBoostPercent(route: OutputRoute) =
      intPreferencesKey("${route.storageKey}_max_safe_boost")

    fun proTenBand(route: OutputRoute) =
      booleanPreferencesKey("${route.storageKey}_pro_10_band")

    fun voiceEnhancement(route: OutputRoute) =
      booleanPreferencesKey("${route.storageKey}_voice_enhancement")

    fun voiceClarity(route: OutputRoute) =
      intPreferencesKey("${route.storageKey}_voice_clarity")

    fun voiceNoiseReduction(route: OutputRoute) =
      intPreferencesKey("${route.storageKey}_voice_noise_reduction")

    fun voicePresence(route: OutputRoute) =
      intPreferencesKey("${route.storageKey}_voice_presence")

    fun bassLevel(route: OutputRoute) =
      intPreferencesKey("${route.storageKey}_bass_level")

    fun bassSubGain(route: OutputRoute) =
      floatPreferencesKey("${route.storageKey}_bass_sub_gain")

    fun bassPunchGain(route: OutputRoute) =
      floatPreferencesKey("${route.storageKey}_bass_punch_gain")

    fun bassWarmthGain(route: OutputRoute) =
      floatPreferencesKey("${route.storageKey}_bass_warmth_gain")

    fun deepBassMode(route: OutputRoute) =
      booleanPreferencesKey("${route.storageKey}_deep_bass_mode")
  }

  private val safeDataFlow: Flow<Preferences> =
    context.clearBoostDataStore.data.catch { exception ->
      if (exception is IOException) {
        emit(emptyPreferences())
      } else {
        throw exception
      }
    }

  val isMasterEnabledFlow: Flow<Boolean> =
    safeDataFlow.map { prefs -> prefs[Keys.MASTER_ENABLED] ?: false }

  val themeModeFlow: Flow<ThemeMode> =
    safeDataFlow.map { prefs ->
      val key = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.storageKey
      ThemeMode.entries.firstOrNull { it.storageKey == key } ?: ThemeMode.DARK
    }

  val accentThemeFlow: Flow<AccentTheme> =
    safeDataFlow.map { prefs ->
      val key = prefs[Keys.ACCENT_THEME] ?: AccentTheme.COBALT_BLUE.storageKey
      AccentTheme.entries.firstOrNull { it.storageKey == key } ?: AccentTheme.COBALT_BLUE
    }

  val isBatteryBannerDismissedFlow: Flow<Boolean> =
    safeDataFlow.map { prefs -> prefs[Keys.BATTERY_BANNER_DISMISSED] ?: false }

  val isNotificationBannerDismissedFlow: Flow<Boolean> =
    safeDataFlow.map { prefs -> prefs[Keys.NOTIFICATION_BANNER_DISMISSED] ?: false }

  val customPresetsFlow: Flow<List<CustomUserPreset>> =
    safeDataFlow.map { prefs -> decodeCustomPresets(prefs[Keys.CUSTOM_PRESETS_JSON]) }

  fun profileFlow(route: OutputRoute): Flow<RouteProfile> =
    safeDataFlow.map { prefs -> extractProfile(prefs, route) }

  suspend fun getProfile(route: OutputRoute): RouteProfile {
    val prefs = safeDataFlow.first()
    return extractProfile(prefs, route)
  }

  suspend fun isMasterEnabled(): Boolean = isMasterEnabledFlow.first()

  suspend fun setMasterEnabled(enabled: Boolean) {
    context.clearBoostDataStore.edit { prefs -> prefs[Keys.MASTER_ENABLED] = enabled }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.clearBoostDataStore.edit { prefs -> prefs[Keys.THEME_MODE] = mode.storageKey }
  }

  suspend fun setAccentTheme(accent: AccentTheme) {
    context.clearBoostDataStore.edit { prefs -> prefs[Keys.ACCENT_THEME] = accent.storageKey }
  }

  suspend fun saveProfile(route: OutputRoute, profile: RouteProfile) {
    context.clearBoostDataStore.edit { prefs ->
      prefs[Keys.boostPercent(route)] = profile.boostPercent.coerceIn(0, 100)
      prefs[Keys.preset(route)] = profile.preset.storageKey
      prefs[Keys.curatedProfile(route)] = profile.curatedProfileKey
      if (profile.customPresetId != null) {
        prefs[Keys.customPresetId(route)] = profile.customPresetId
      } else {
        prefs.remove(Keys.customPresetId(route))
      }
      prefs[Keys.bandsCsv(route)] =
        profile.bandsDb.take(10).joinToString(",") { value ->
          "%.2f".format(Locale.US, value)
        }
      prefs[Keys.preAmpDb(route)] =
        profile.preAmpDb.coerceIn(EqBandSpec.MIN_PREAMP_DB, EqBandSpec.MAX_PREAMP_DB)
      prefs[Keys.autoPreAmp(route)] = profile.autoPreAmpEnabled
      prefs[Keys.eqMode(route)] = profile.eqMode.storageKey
      prefs[Keys.eqEnabled(route)] = profile.isEqEnabled
      prefs[Keys.targetTuning(route)] = profile.targetTuning.storageKey
      prefs[Keys.mbcPreset(route)] = profile.mbcPreset.storageKey
      prefs[Keys.channelBalanceDb(route)] =
        profile.channelBalanceDb.coerceIn(
          -EqBandSpec.MAX_BALANCE_OFFSET_DB,
          EqBandSpec.MAX_BALANCE_OFFSET_DB,
        )
      prefs[Keys.isoLoudness(route)] = profile.isoLoudnessEnabled
      prefs[Keys.maxSafeBoostPercent(route)] = profile.maxSafeBoostPercent.coerceIn(50, 100)
      prefs[Keys.proTenBand(route)] = profile.isProTenBand
      prefs[Keys.voiceEnhancement(route)] = profile.voiceEnhancementEnabled
      prefs[Keys.voiceClarity(route)] = profile.voiceClarityPercent.coerceIn(0, 100)
      prefs[Keys.voiceNoiseReduction(route)] = profile.voiceNoiseReductionPercent.coerceIn(0, 100)
      prefs[Keys.voicePresence(route)] = profile.voicePresencePercent.coerceIn(0, 100)
      prefs[Keys.bassLevel(route)] = profile.bassLevelPercent.coerceIn(0, 100)
      prefs[Keys.bassSubGain(route)] = profile.bassSubGainDb.coerceIn(0f, 12f)
      prefs[Keys.bassPunchGain(route)] = profile.bassPunchGainDb.coerceIn(0f, 12f)
      prefs[Keys.bassWarmthGain(route)] = profile.bassWarmthGainDb.coerceIn(0f, 12f)
      prefs[Keys.deepBassMode(route)] = profile.deepBassModeEnabled
    }
  }

  suspend fun saveCustomPreset(preset: CustomUserPreset) {
    context.clearBoostDataStore.edit { prefs ->
      val current = decodeCustomPresets(prefs[Keys.CUSTOM_PRESETS_JSON]).toMutableList()
      val existingIndex = current.indexOfFirst { it.id == preset.id }
      if (existingIndex >= 0) {
        current[existingIndex] = preset
      } else {
        current.add(0, preset)
      }
      prefs[Keys.CUSTOM_PRESETS_JSON] = encodeCustomPresets(current.take(20))
    }
  }

  suspend fun deleteCustomPreset(presetId: String) {
    context.clearBoostDataStore.edit { prefs ->
      val updated =
        decodeCustomPresets(prefs[Keys.CUSTOM_PRESETS_JSON]).filterNot { it.id == presetId }
      prefs[Keys.CUSTOM_PRESETS_JSON] = encodeCustomPresets(updated)
    }
  }

  suspend fun dismissBatteryBanner() {
    context.clearBoostDataStore.edit { prefs ->
      prefs[Keys.BATTERY_BANNER_DISMISSED] = true
    }
  }

  suspend fun dismissNotificationBanner() {
    context.clearBoostDataStore.edit { prefs ->
      prefs[Keys.NOTIFICATION_BANNER_DISMISSED] = true
    }
  }

  private fun extractProfile(prefs: Preferences, route: OutputRoute): RouteProfile {
    val maxCeiling = (prefs[Keys.maxSafeBoostPercent(route)] ?: 100).coerceIn(50, 100)
    val boostPercent = (prefs[Keys.boostPercent(route)] ?: 0).coerceIn(0, maxCeiling)
    val presetKey = prefs[Keys.preset(route)] ?: EqPreset.FLAT.storageKey
    val preset =
      EqPreset.entries.firstOrNull { it.storageKey == presetKey } ?: EqPreset.FLAT
    val curatedProfileKey =
      prefs[Keys.curatedProfile(route)] ?: CuratedProfile.BALANCED.storageKey
    val customPresetId = prefs[Keys.customPresetId(route)]
    val rawCsv = prefs[Keys.bandsCsv(route)]
    val parsedBands =
      if (rawCsv.isNullOrBlank()) {
        preset.bandsDb
      } else {
        val values =
          rawCsv.split(",").mapNotNull { token ->
            token.trim().toFloatOrNull()?.coerceIn(EqBandSpec.MIN_BAND_DB, EqBandSpec.MAX_BAND_DB)
          }
        if (values.size == 10) values else preset.bandsDb
      }
    val preAmpDb =
      (prefs[Keys.preAmpDb(route)] ?: preset.preAmpDb)
        .coerceIn(EqBandSpec.MIN_PREAMP_DB, EqBandSpec.MAX_PREAMP_DB)
    val autoPreAmp = prefs[Keys.autoPreAmp(route)] ?: true
    val eqModeKey = prefs[Keys.eqMode(route)] ?: EqMode.SMART.storageKey
    val eqMode = EqMode.entries.firstOrNull { it.storageKey == eqModeKey } ?: EqMode.SMART
    val isEqEnabled = prefs[Keys.eqEnabled(route)] ?: true
    val targetKey = prefs[Keys.targetTuning(route)] ?: HeadphoneTargetTuning.PURE_NONE.storageKey
    val targetTuning =
      HeadphoneTargetTuning.entries.firstOrNull { it.storageKey == targetKey }
        ?: HeadphoneTargetTuning.PURE_NONE
    val mbcKey = prefs[Keys.mbcPreset(route)] ?: MbcDynamicsPreset.OFF.storageKey
    val mbcPreset =
      MbcDynamicsPreset.entries.firstOrNull { it.storageKey == mbcKey } ?: MbcDynamicsPreset.OFF
    val channelBalanceDb =
      (prefs[Keys.channelBalanceDb(route)] ?: 0f)
        .coerceIn(-EqBandSpec.MAX_BALANCE_OFFSET_DB, EqBandSpec.MAX_BALANCE_OFFSET_DB)
    val isoLoudness = prefs[Keys.isoLoudness(route)] ?: false
    val isProTenBand = prefs[Keys.proTenBand(route)] ?: true

    val voiceEnhancement = prefs[Keys.voiceEnhancement(route)] ?: false
    val voiceClarity = (prefs[Keys.voiceClarity(route)] ?: 80).coerceIn(0, 100)
    val voiceNr = (prefs[Keys.voiceNoiseReduction(route)] ?: 70).coerceIn(0, 100)
    val voicePresence = (prefs[Keys.voicePresence(route)] ?: 75).coerceIn(0, 100)

    val bassLevel = (prefs[Keys.bassLevel(route)] ?: 80).coerceIn(0, 100)
    val bassSub = (prefs[Keys.bassSubGain(route)] ?: 6f).coerceIn(0f, 12f)
    val bassPunch = (prefs[Keys.bassPunchGain(route)] ?: 4f).coerceIn(0f, 12f)
    val bassWarmth = (prefs[Keys.bassWarmthGain(route)] ?: 3f).coerceIn(0f, 12f)
    val deepBassMode = prefs[Keys.deepBassMode(route)] ?: false

    return RouteProfile(
      boostPercent = boostPercent,
      preset = preset,
      curatedProfileKey = curatedProfileKey,
      customPresetId = customPresetId,
      bandsDb = parsedBands,
      preAmpDb = preAmpDb,
      autoPreAmpEnabled = autoPreAmp,
      eqMode = eqMode,
      isEqEnabled = isEqEnabled,
      targetTuning = targetTuning,
      mbcPreset = mbcPreset,
      channelBalanceDb = channelBalanceDb,
      isoLoudnessEnabled = isoLoudness,
      maxSafeBoostPercent = maxCeiling,
      isProTenBand = isProTenBand,
      voiceEnhancementEnabled = voiceEnhancement,
      voiceClarityPercent = voiceClarity,
      voiceNoiseReductionPercent = voiceNr,
      voicePresencePercent = voicePresence,
      bassLevelPercent = bassLevel,
      bassSubGainDb = bassSub,
      bassPunchGainDb = bassPunch,
      bassWarmthGainDb = bassWarmth,
      deepBassModeEnabled = deepBassMode,
    )
  }

  private fun decodeCustomPresets(rawJson: String?): List<CustomUserPreset> {
    if (rawJson.isNullOrBlank()) return emptyList()
    return runCatching {
        val array = JSONArray(rawJson)
        buildList {
          for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
            val preAmp = obj.optDouble("preAmpDb", 0.0).toFloat()
            val bandsJson = obj.optJSONArray("bandsDb") ?: continue
            val bands =
              List(10) { idx ->
                bandsJson
                  .optDouble(idx, 0.0)
                  .toFloat()
                  .coerceIn(EqBandSpec.MIN_BAND_DB, EqBandSpec.MAX_BAND_DB)
              }
            add(CustomUserPreset(id = id, name = name, bandsDb = bands, preAmpDb = preAmp))
          }
        }
      }
      .getOrDefault(emptyList())
  }

  private fun encodeCustomPresets(presets: List<CustomUserPreset>): String {
    val array = JSONArray()
    presets.forEach { preset ->
      val bandsArray = JSONArray()
      preset.bandsDb.take(10).forEach { bandsArray.put(it.toDouble()) }
      val obj =
        JSONObject()
          .put("id", preset.id)
          .put("name", preset.name)
          .put("preAmpDb", preset.preAmpDb.toDouble())
          .put("bandsDb", bandsArray)
      array.put(obj)
    }
    return array.toString()
  }
}
