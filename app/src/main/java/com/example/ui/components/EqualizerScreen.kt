package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CuratedProfile
import com.example.data.CustomUserPreset
import com.example.data.EqBandSpec
import com.example.data.EqMode
import com.example.data.RouteProfile
import java.util.Locale
import kotlin.math.abs

@Composable
fun EqualizerScreen(
  profile: RouteProfile,
  customPresets: List<CustomUserPreset>,
  mediaVolumeRatio: Float,
  isMasterEnabled: Boolean,
  onBackClick: () -> Unit,
  onToggleEqEnabled: (Boolean) -> Unit,
  onSelectEqMode: (EqMode) -> Unit,
  onOpenPresetsScreen: () -> Unit,
  onBandChange: (Int, Float) -> Unit,
  onResetFlat: () -> Unit,
  onSaveCustomPreset: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  var showSaveDialog by remember { mutableStateOf(false) }
  var presetNameInput by remember { mutableStateOf("") }

  val activePresetLabel =
    customPresets.firstOrNull { it.id == profile.customPresetId }?.name
      ?: CuratedProfile.entries.firstOrNull { it.storageKey == profile.curatedProfileKey }?.title
      ?: CuratedProfile.HIFI.title

  val effectiveBands = profile.effectiveCombinedBandsDb(mediaVolumeRatio)
  val eqActive = isMasterEnabled && profile.isEqEnabled

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    GlassScreenHeader(
      title = stringResource(R.string.screen_equalizer),
      showBackButton = true,
      onBackClick = onBackClick,
      rightAction = {
        IconButton(
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggleEqEnabled(!profile.isEqEnabled)
          },
          modifier = Modifier.testTag("eq_power_toggle"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PowerSettingsNew,
            contentDescription = if (profile.isEqEnabled) "Disable Equalizer" else "Enable Equalizer",
            tint = if (eqActive) palette.iconTint else palette.textSecondary.copy(alpha = 0.55f),
          )
        }
      },
    )

    Spacer(modifier = Modifier.height(6.dp))

    EqModeSegmentedBar(
      selectedMode = profile.eqMode,
      onSelectMode = { mode ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (mode == EqMode.PRESETS) {
          onSelectEqMode(mode)
          onOpenPresetsScreen()
        } else {
          onSelectEqMode(mode)
        }
      },
    )

    Spacer(modifier = Modifier.height(14.dp))

    EqSplineResponseGraph(
      bandsDb = if (eqActive) effectiveBands else List(10) { 0f },
      isActive = eqActive,
      modifier = Modifier.fillMaxWidth().height(148.dp),
    )

    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      EqBandSpec.TEN_BAND_LABELS.forEach { label ->
        Text(
          text = label,
          fontSize = 10.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textSecondary,
          textAlign = TextAlign.Center,
          modifier = Modifier.weight(1f),
        )
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EqBandSpec.TEN_BAND_LABELS.forEachIndexed { index, label ->
        val bandDb = profile.bandsDb.getOrElse(index) { 0f }
        EqGlowVerticalBarSlider(
          label = label,
          gainDb = bandDb,
          isActive = eqActive,
          onGainChange = { nextDb -> onBandChange(index, nextDb) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))

    GlassCard(
      shape = RoundedCornerShape(24.dp),
      onClick = onOpenPresetsScreen,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("eq_preset_pill"),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.eq_preset_label),
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textPrimary,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = activePresetLabel,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textSecondary,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = "Choose preset",
          tint = palette.textSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      GlassCard(
        shape = RoundedCornerShape(999.dp),
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          onResetFlat()
        },
        modifier = Modifier.weight(1f).height(48.dp).testTag("eq_reset_flat_button"),
      ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = stringResource(R.string.eq_btn_reset),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
          )
        }
      }

      val saveShape = RoundedCornerShape(999.dp)
      val primary = MaterialTheme.colorScheme.primary
      val saveHighlight = lerp(primary, Color.White, 0.18f)
      val saveContentColor = if (primary.luminance() > 0.48f) Color(0xFF0A1220) else Color.White
      Box(
        modifier =
          Modifier.weight(1f)
            .height(48.dp)
            .clip(saveShape)
            .background(
              brush = Brush.horizontalGradient(listOf(primary, saveHighlight)),
              shape = saveShape,
            )
            .border(1.dp, Color(0x55FFFFFF), saveShape)
            .clickable {
              presetNameInput = ""
              showSaveDialog = true
            }
            .testTag("eq_save_preset_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(R.string.eq_btn_save),
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
          color = saveContentColor,
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
  }

  if (showSaveDialog) {
    AlertDialog(
      onDismissRequest = { showSaveDialog = false },
      title = { Text("Save Sound Preset") },
      text = {
        OutlinedTextField(
          value = presetNameInput,
          onValueChange = { presetNameInput = it.take(24) },
          singleLine = true,
          label = { Text("Preset name (e.g., Hi-Fi Studio)") },
          modifier = Modifier.fillMaxWidth().testTag("save_preset_name_input"),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onSaveCustomPreset(presetNameInput)
            showSaveDialog = false
          },
          enabled = presetNameInput.trim().isNotEmpty(),
          modifier = Modifier.testTag("confirm_save_preset_button"),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun EqModeSegmentedBar(
  selectedMode: EqMode,
  onSelectMode: (EqMode) -> Unit,
) {
  val palette = LocalGlassPalette.current
  val primary = MaterialTheme.colorScheme.primary
  val segHighlight = lerp(primary, Color.White, 0.18f)
  val selectedContentColor =
    if (primary.luminance() > 0.48f) Color(0xFF0A1220) else Color.White

  GlassCard(
    shape = RoundedCornerShape(999.dp),
    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("eq_mode_segmented_bar"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(3.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      EqMode.entries.forEach { mode ->
        val selected = selectedMode == mode
        val segShape = RoundedCornerShape(999.dp)
        val segBg =
          if (selected) {
            Modifier.background(
                brush = Brush.horizontalGradient(listOf(primary, segHighlight)),
                shape = segShape,
              )
              .border(1.dp, Color(0x55FFFFFF), segShape)
          } else {
            Modifier
          }

        Box(
          modifier =
            Modifier.weight(1f)
              .fillMaxSize()
              .clip(segShape)
              .then(segBg)
              .clickable { onSelectMode(mode) }
              .testTag("eq_mode_${mode.storageKey}"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = mode.displayName,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) selectedContentColor else palette.textSecondary,
          )
        }
      }
    }
  }
}

@Composable
private fun EqSplineResponseGraph(
  bandsDb: List<Float>,
  isActive: Boolean,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
    Column(
      modifier = Modifier.width(36.dp).fillMaxSize().padding(vertical = 8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.End,
    ) {
      Text("+12dB", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
      Text("0dB", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
      Text("-12dB", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = palette.textSecondary)
    }

    Spacer(modifier = Modifier.width(6.dp))

    Canvas(modifier = Modifier.weight(1f).fillMaxSize().padding(vertical = 10.dp)) {
      val w = size.width
      val h = size.height
      val midY = h / 2f

      listOf(0f, midY, h).forEachIndexed { idx, y ->
        drawLine(
          color = if (idx == 1) palette.gridZeroLine else palette.gridLine,
          start = Offset(0f, y),
          end = Offset(w, y),
          strokeWidth = 1.dp.toPx(),
        )
      }
      for (i in 0 until 10) {
        val x = if (i == 0) 0f else (i / 9f) * w
        drawLine(
          color = palette.gridLine,
          start = Offset(x, 0f),
          end = Offset(x, h),
          strokeWidth = 1.dp.toPx(),
        )
      }

      val points =
        List(10) { index ->
          val db = bandsDb.getOrElse(index) { 0f }
          val normalized =
            ((EqBandSpec.MAX_BAND_DB - db) / (EqBandSpec.MAX_BAND_DB - EqBandSpec.MIN_BAND_DB))
              .coerceIn(0f, 1f)
          Offset(x = (index / 9f) * w, y = normalized * h)
        }

      val strokePath =
        Path().apply {
          moveTo(points.first().x, points.first().y)
          for (i in 0 until points.lastIndex) {
            val p0 = points[i]
            val p1 = points[i + 1]
            val cx = (p0.x + p1.x) / 2f
            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
          }
        }

      val fillPath =
        Path().apply {
          addPath(strokePath)
          lineTo(points.last().x, h)
          lineTo(points.first().x, h)
          close()
        }

      drawPath(
        path = fillPath,
        brush =
          Brush.verticalGradient(
            colors =
              if (isActive) {
                if (palette.isDark) listOf(Color(0x702B84FF), Color(0x10132548))
                else listOf(Color(0x4D2563EB), Color(0x0D93C5FD))
              } else {
                listOf(palette.gridLine, Color.Transparent)
              },
          ),
      )

      if (isActive) {
        drawPath(
          path = strokePath,
          color = Color(0x3D4CA9FF),
          style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      drawPath(
        path = strokePath,
        brush =
          Brush.horizontalGradient(
            colors =
              if (isActive) {
                if (palette.isDark) listOf(Color(0xFF4BA8FF), Color(0xFF8BE2FF), Color(0xFF3691FF))
                else listOf(Color(0xFF1D4ED8), Color(0xFF0284C7), Color(0xFF1D4ED8))
              } else {
                listOf(palette.textSecondary.copy(alpha = 0.55f), palette.textSecondary.copy(alpha = 0.55f))
              },
          ),
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
      )

      listOf(1, 3, 5, 8).forEach { idx ->
        val pt = points[idx]
        if (isActive) {
          drawCircle(
            color = if (palette.isDark) Color(0x5570C9FF) else Color(0x881D6BFF),
            radius = 7.dp.toPx(),
            center = pt,
          )
        }
        drawCircle(
          color = if (isActive) Color.White else palette.textSecondary,
          radius = 3.5.dp.toPx(),
          center = pt,
        )
      }
    }
  }
}

@Composable
private fun EqGlowVerticalBarSlider(
  label: String,
  gainDb: Float,
  isActive: Boolean,
  onGainChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val currentGain by rememberUpdatedState(gainDb)
  val currentOnChange by rememberUpdatedState(onGainChange)

  Box(
    modifier =
      modifier
        .height(138.dp)
        .semantics {
          contentDescription =
            "$label Hertz band at ${String.format(Locale.US, "%.1f", gainDb)} decibels"
        }
        .pointerInput(label) {
          detectTapGestures(
            onDoubleTap = {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              currentOnChange(0f)
            }
          )
        }
        .pointerInput(label) {
          detectVerticalDragGestures { change, dragAmount ->
            change.consume()
            val heightPx = size.height.toFloat().coerceAtLeast(1f)
            val deltaRatio = -dragAmount / heightPx
            val deltaDb = deltaRatio * (EqBandSpec.MAX_BAND_DB - EqBandSpec.MIN_BAND_DB)
            val rawNext =
              (currentGain + deltaDb).coerceIn(EqBandSpec.MIN_BAND_DB, EqBandSpec.MAX_BAND_DB)
            val snapped = if (abs(rawNext) < 0.35f) 0f else rawNext
            if (snapped == 0f && currentGain != 0f) {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            currentOnChange(snapped)
          }
        },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)) {
      val trackW = 5.5.dp.toPx()
      val centerX = size.width / 2f

      drawRoundRect(
        color = palette.sliderTrack,
        topLeft = Offset(centerX - trackW / 2f, 0f),
        size = Size(trackW, size.height),
        cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
      )

      val normalized =
        ((EqBandSpec.MAX_BAND_DB - gainDb) / (EqBandSpec.MAX_BAND_DB - EqBandSpec.MIN_BAND_DB))
          .coerceIn(0f, 1f)
      val thumbY = normalized * size.height
      val barHeight = (size.height - thumbY).coerceAtLeast(0f)

      if (barHeight > 1f) {
        drawRoundRect(
          brush =
            Brush.verticalGradient(
              colors =
                if (isActive) listOf(Color(0xFF4CA9FF), Color(0xFF196BFF))
                else listOf(palette.textSecondary.copy(alpha = 0.4f), palette.textSecondary.copy(alpha = 0.25f)),
            ),
          topLeft = Offset(centerX - trackW / 2f, thumbY),
          size = Size(trackW, barHeight),
          cornerRadius = CornerRadius(trackW / 2f, trackW / 2f),
        )
      }

      drawCircle(
        color = palette.sliderThumbBorder,
        radius = 8.8.dp.toPx(),
        center = Offset(centerX, thumbY + 0.5.dp.toPx()),
      )
      drawCircle(
        color = Color.White,
        radius = 7.dp.toPx(),
        center = Offset(centerX, thumbY),
      )
    }
  }
}
