package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccentTheme
import com.example.data.BoostUiState
import com.example.data.DspBackend
import com.example.data.EqBandSpec
import com.example.data.HeadphoneTargetTuning
import com.example.data.MbcDynamicsPreset
import com.example.data.ThemeMode
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: BoostUiState,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectAccentTheme: (AccentTheme) -> Unit,
  onSelectMbcPreset: (MbcDynamicsPreset) -> Unit,
  onSelectTargetTuning: (HeadphoneTargetTuning) -> Unit,
  onToggleAutoPreAmp: (Boolean) -> Unit,
  onBalanceChange: (Float) -> Unit,
  onToggleIsoLoudness: (Boolean) -> Unit,
  onSelectSafeCeiling: (Int) -> Unit,
  onStartSleepTimer: (Int) -> Unit,
  onResetEngine: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  var showAudioEngineSheet by remember { mutableStateOf(false) }
  var showPersonalizationSheet by remember { mutableStateOf(false) }
  var showAppearanceSheet by remember { mutableStateOf(false) }
  var showAboutDialog by remember { mutableStateOf(false) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp),
  ) {
    GlassScreenHeader(
      title = stringResource(R.string.screen_settings),
      showBackButton = false,
    )

    Spacer(modifier = Modifier.height(6.dp))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      SettingsGlassRowCard(
        icon = Icons.Rounded.GraphicEq,
        isGlowingBlue = true,
        title = stringResource(R.string.settings_audio_engine),
        subtitle =
          if (uiState.dspStatus.backend == DspBackend.DYNAMICS_PROCESSING)
            stringResource(R.string.settings_audio_engine_sub)
          else "DSP Limiter & Background Control",
        onClick = { showAudioEngineSheet = true },
        tag = "settings_audio_engine_row",
      )

      SettingsGlassRowCard(
        icon = Icons.Rounded.Person,
        isGlowingBlue = false,
        title = stringResource(R.string.settings_personalization),
        subtitle = stringResource(R.string.settings_personalization_sub),
        onClick = { showPersonalizationSheet = true },
        tag = "settings_personalization_row",
      )
    }

    Spacer(modifier = Modifier.height(18.dp))

    Text(
      text = stringResource(R.string.settings_appearance_section),
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      color = palette.textSecondary,
      modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
    )

    SettingsGlassRowCard(
      icon = Icons.Rounded.WbSunny,
      isGlowingBlue = false,
      title = stringResource(R.string.settings_light_appearance),
      subtitle = "${uiState.themeMode.displayName} · ${uiState.accentTheme.displayName}",
      onClick = { showAppearanceSheet = true },
      tag = "settings_appearance_row",
    )

    Spacer(modifier = Modifier.height(18.dp))

    Text(
      text = stringResource(R.string.settings_about_section),
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      color = palette.textSecondary,
      modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      SettingsGlassRowCard(
        icon = Icons.Rounded.Shield,
        isGlowingBlue = false,
        title = stringResource(R.string.settings_about_clearboost),
        subtitle = stringResource(R.string.settings_version),
        onClick = { showAboutDialog = true },
        tag = "settings_about_row",
      )

      GlassCard(
        shape = RoundedCornerShape(20.dp),
        onClick = { showAboutDialog = true },
        modifier = Modifier.fillMaxWidth().height(62.dp).testTag("settings_designed_for_android"),
      ) {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Android,
            contentDescription = null,
            tint = palette.iconTint,
            modifier = Modifier.size(24.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column {
            Text(
              text = stringResource(R.string.settings_designed_for_android),
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.textPrimary,
            )
            Text(
              text = stringResource(R.string.brand_subtitle),
              fontSize = 11.sp,
              color = palette.textSecondary,
            )
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
  }

  if (showAudioEngineSheet) {
    ModalBottomSheet(onDismissRequest = { showAudioEngineSheet = false }) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Audio Engine", style = MaterialTheme.typography.titleLarge)

        Text(
          text =
            "Active Backend: ${uiState.dspStatus.backend.name} (Session ${uiState.dspStatus.sessionId}) · Limiter -0.5 dB",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("Auto-Preamp Headroom", style = MaterialTheme.typography.titleMedium)
            Text(
              "Prevents EQ boost clipping automatically",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = uiState.profile.autoPreAmpEnabled,
            onCheckedChange = onToggleAutoPreAmp,
          )
        }

        Text("Multiband Dynamics", style = MaterialTheme.typography.titleMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          MbcDynamicsPreset.entries.forEach { preset ->
            FilterChip(
              selected = uiState.profile.mbcPreset == preset,
              onClick = { onSelectMbcPreset(preset) },
              label = { Text(preset.displayName) },
            )
          }
        }

        Text("Sleep Auto-Off Timer", style = MaterialTheme.typography.titleMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(0 to "Off", 15 to "15m", 30 to "30m", 60 to "60m").forEach { (mins, label) ->
            val isSelected =
              (mins == 0 && uiState.sleepTimerRemainingSec == null) ||
                (mins > 0 && uiState.sleepTimerRemainingSec != null)
            FilterChip(
              selected = isSelected && mins == 0,
              onClick = { onStartSleepTimer(mins) },
              label = { Text(label) },
            )
          }
        }

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable {
                showAudioEngineSheet = false
                onResetEngine()
              }
              .padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.RestartAlt, contentDescription = null)
          Spacer(modifier = Modifier.width(12.dp))
          Text("Reset Audio Engine", style = MaterialTheme.typography.titleMedium)
        }

        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .clickable {
                showAudioEngineSheet = false
                onOpenBatterySettings()
              }
              .padding(vertical = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null)
          Spacer(modifier = Modifier.width(12.dp))
          Text("Unrestricted Battery Settings", style = MaterialTheme.typography.titleMedium)
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showPersonalizationSheet) {
    ModalBottomSheet(onDismissRequest = { showPersonalizationSheet = false }) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Sound Personalization", style = MaterialTheme.typography.titleLarge)

        Text("Headphone Target Tuning", style = MaterialTheme.typography.titleMedium)
        HeadphoneTargetTuning.entries.forEach { tuning ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable { onSelectTargetTuning(tuning) }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = uiState.profile.targetTuning == tuning,
              onClick = { onSelectTargetTuning(tuning) },
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
              Text(tuning.displayName, style = MaterialTheme.typography.titleSmall)
              Text(
                tuning.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("ISO 226 Loudness Contour", style = MaterialTheme.typography.titleMedium)
            Text(
              "Preserves bass and vocal clarity at low volume",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = uiState.profile.isoLoudnessEnabled,
            onCheckedChange = onToggleIsoLoudness,
          )
        }

        val bal = uiState.profile.channelBalanceDb
        val balText =
          when {
            abs(bal) < 0.1f -> "Center"
            bal < 0f -> String.format(Locale.US, "Left +%.1f dB", abs(bal))
            else -> String.format(Locale.US, "Right +%.1f dB", bal)
          }
        Text("Stereo Balance: $balText", style = MaterialTheme.typography.titleMedium)
        Slider(
          value = bal,
          onValueChange = onBalanceChange,
          valueRange = -EqBandSpec.MAX_BALANCE_OFFSET_DB..EqBandSpec.MAX_BALANCE_OFFSET_DB,
          steps = 23,
        )

        Text("Safe Gain Ceiling", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(70, 85, 100).forEach { cap ->
            FilterChip(
              selected = uiState.profile.maxSafeBoostPercent == cap,
              onClick = { onSelectSafeCeiling(cap) },
              label = { Text(if (cap == 100) "100% Max" else "$cap% Cap") },
            )
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showAppearanceSheet) {
    ModalBottomSheet(onDismissRequest = { showAppearanceSheet = false }) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Appearance", style = MaterialTheme.typography.titleLarge)
        ThemeMode.entries.forEach { mode ->
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectThemeMode(mode)
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = uiState.themeMode == mode,
              onClick = { onSelectThemeMode(mode) },
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(mode.displayName, style = MaterialTheme.typography.titleMedium)
          }
        }

        Text("Accent Color", style = MaterialTheme.typography.titleMedium)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AccentTheme.entries.forEach { accent ->
            val selected = uiState.accentTheme == accent
            val swatchColor = Color(accent.darkPrimaryHex)
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectAccentTheme(accent)
                  }
                  .padding(4.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                      width = if (selected) 2.5.dp else 1.dp,
                      color =
                        if (selected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.outline,
                      shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected ${accent.displayName}",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = accent.displayName.substringAfter(" "),
                style = MaterialTheme.typography.labelSmall,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
      }
    }
  }

  if (showAboutDialog) {
    AlertDialog(
      onDismissRequest = { showAboutDialog = false },
      title = { Text("About ClearBoost v1.0") },
      text = {
        Text(
          "100% offline Android audio workstation with zero ads, zero telemetry, and DynamicsProcessing DSP: Pre-Amp Auto-Headroom -> 3-Band Multiband Compressor -> 10-Band Post-EQ -> Stereo Balance -> -0.5 dB Brickwall Limiter.",
        )
      },
      confirmButton = {
        TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun SettingsGlassRowCard(
  icon: ImageVector,
  isGlowingBlue: Boolean,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  tag: String,
) {
  val palette = LocalGlassPalette.current
  GlassCard(
    shape = RoundedCornerShape(20.dp),
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().height(72.dp).testTag(tag),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      GlassIconBadge(
        icon = icon,
        isGlowingBlue = isGlowingBlue,
        size = 42.dp,
        iconSize = 21.dp,
      )
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textPrimary,
        )
        Text(
          text = subtitle,
          fontSize = 12.sp,
          color = palette.textSecondary,
        )
      }
      Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = palette.textSecondary,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
