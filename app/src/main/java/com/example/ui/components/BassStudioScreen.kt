package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.RouteProfile
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BassStudioScreen(
  profile: RouteProfile,
  isMasterEnabled: Boolean,
  onBackClick: () -> Unit,
  onBassLevelChange: (Int) -> Unit,
  onSubBassChange: (Float) -> Unit,
  onPunchChange: (Float) -> Unit,
  onWarmthChange: (Float) -> Unit,
  onToggleDeepBassMode: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  var showInfoDialog by remember { mutableStateOf(false) }

  val bassActive = isMasterEnabled && profile.deepBassModeEnabled

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    GlassScreenHeader(
      title = stringResource(R.string.screen_bass_studio),
      showBackButton = true,
      onBackClick = onBackClick,
      rightAction = {
        IconButton(
          onClick = { showInfoDialog = true },
          modifier = Modifier.testTag("bass_info_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = "Bass Studio DSP info",
            tint = palette.iconTint,
          )
        }
      },
    )

    Spacer(modifier = Modifier.height(6.dp))

    HeroGlassDial(
      percent = profile.bassLevelPercent,
      subtitleLabel = stringResource(R.string.hero_bass_level),
      isActive = bassActive || profile.bassLevelPercent > 0,
      maxCeilingPercent = 100,
      onPercentChange = onBassLevelChange,
      dialDiameter = 206.dp,
      showDockedPowerButton = false,
      showFlankingBassSpectrum = true,
    )

    Spacer(modifier = Modifier.height(20.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RotaryToneKnob(
        title = stringResource(R.string.bass_sub_bass),
        gainDb = profile.bassSubGainDb,
        isActive = bassActive,
        onGainChange = onSubBassChange,
        tag = "bass_sub_knob",
        modifier = Modifier.weight(1f),
      )
      RotaryToneKnob(
        title = stringResource(R.string.bass_punch),
        gainDb = profile.bassPunchGainDb,
        isActive = bassActive,
        onGainChange = onPunchChange,
        tag = "bass_punch_knob",
        modifier = Modifier.weight(1f),
      )
      RotaryToneKnob(
        title = stringResource(R.string.bass_warmth),
        gainDb = profile.bassWarmthGainDb,
        isActive = bassActive,
        onGainChange = onWarmthChange,
        tag = "bass_warmth_knob",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(22.dp))

    GlassCard(
      shape = RoundedCornerShape(20.dp),
      isHighlighted = bassActive,
      modifier = Modifier.fillMaxWidth().height(64.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        GlassIconBadge(
          icon = Icons.Rounded.GraphicEq,
          isGlowingBlue = true,
          size = 42.dp,
          iconSize = 21.dp,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
          text = stringResource(R.string.bass_deep_mode),
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textPrimary,
          modifier = Modifier.weight(1f),
        )
        GlassSwitch(
          checked = profile.deepBassModeEnabled,
          onCheckedChange = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggleDeepBassMode(it)
          },
          contentDescription = "Deep Bass Mode",
          modifier = Modifier.testTag("deep_bass_mode_switch"),
        )
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
  }

  if (showInfoDialog) {
    AlertDialog(
      onDismissRequest = { showInfoDialog = false },
      title = { Text("Bass Studio Protection") },
      text = {
        Text(
          "Sub Bass (32–62 Hz), Punch (125–250 Hz), and Warmth (500 Hz) shape low-end extension through the 3-band Tight Punch compressor and -0.5 dB brickwall limiter so small drivers never clip.",
        )
      },
      confirmButton = {
        TextButton(onClick = { showInfoDialog = false }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun RotaryToneKnob(
  title: String,
  gainDb: Float,
  isActive: Boolean,
  onGainChange: (Float) -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val currentGain by rememberUpdatedState(gainDb)
  val currentOnChange by rememberUpdatedState(onGainChange)

  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier.size(72.dp)
          .testTag(tag)
          .semantics {
            contentDescription = "$title at plus ${String.format(Locale.US, "%.0f", gainDb)} dB"
            progressBarRangeInfo = ProgressBarRangeInfo((gainDb / 12f).coerceIn(0f, 1f), 0f..1f)
          }
          .pointerInput(title) {
            detectTapGestures(
              onDoubleTap = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnChange(0f)
              }
            )
          }
          .pointerInput(title) {
            detectVerticalDragGestures { change, dragAmount ->
              change.consume()
              val delta = (-dragAmount / 130f) * 12f
              val next = (currentGain + delta).coerceIn(0f, 12f)
              val rounded = (next * 2f).roundToInt() / 2f
              if (rounded != currentGain) {
                if (rounded.toInt() != currentGain.toInt()) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                currentOnChange(rounded)
              }
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
        val strokeW = 3.5.dp.toPx()
        val arcDiam = size.minDimension - strokeW
        val topLeft = Offset((size.width - arcDiam) / 2f, (size.height - arcDiam) / 2f)
        val arcSize = Size(arcDiam, arcDiam)
        val center = Offset(size.width / 2f, size.height / 2f)
        val capRadius = arcDiam / 2f - strokeW * 1.4f

        drawArc(
          color = palette.dialTrack,
          startAngle = 135f,
          sweepAngle = 270f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )

        val sweep = ((gainDb / 12f).coerceIn(0f, 1f)) * 270f
        if (sweep > 0.5f) {
          drawArc(
            brush =
              Brush.sweepGradient(
                colorStops =
                  arrayOf(
                    0.0f to Color(0xFF1F75FE),
                    0.5f to if (palette.isDark) Color(0xFF72D4FF) else Color(0xFF0EA5E9),
                    1.0f to Color(0xFF3E98FF),
                  ),
                center = center,
              ),
            startAngle = 135f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
          )
        }

        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(palette.knobCapLight, palette.knobCapDark),
              center = Offset(center.x - capRadius * 0.25f, center.y - capRadius * 0.25f),
              radius = capRadius * 1.4f,
            ),
          radius = capRadius,
          center = center,
        )

        drawCircle(
          color = palette.knobBorder,
          radius = capRadius,
          center = center,
          style = Stroke(width = 1.dp.toPx()),
        )

        val pointerAngleRad = Math.toRadians((135f + sweep).toDouble())
        val innerR = capRadius * 0.35f
        val outerR = capRadius * 0.82f
        drawLine(
          color =
            if (isActive || gainDb > 0f) palette.knobPointerActive
            else palette.knobPointerInactive,
          start =
            Offset(
              center.x + (innerR * cos(pointerAngleRad)).toFloat(),
              center.y + (innerR * sin(pointerAngleRad)).toFloat(),
            ),
          end =
            Offset(
              center.x + (outerR * cos(pointerAngleRad)).toFloat(),
              center.y + (outerR * sin(pointerAngleRad)).toFloat(),
            ),
          strokeWidth = 2.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Text(
      text = title,
      fontSize = 14.sp,
      fontWeight = FontWeight.Medium,
      color = palette.textPrimary,
    )
    Text(
      text = String.format(Locale.US, "+%.0f dB", gainDb),
      fontSize = 12.sp,
      fontWeight = FontWeight.Medium,
      color = palette.textSecondary,
    )
  }
}
