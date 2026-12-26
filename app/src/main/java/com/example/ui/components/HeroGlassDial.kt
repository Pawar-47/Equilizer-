package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun HeroGlassDial(
  percent: Int,
  subtitleLabel: String,
  isActive: Boolean,
  maxCeilingPercent: Int = 100,
  onPercentChange: (Int) -> Unit,
  dialDiameter: Dp = 216.dp,
  showDockedPowerButton: Boolean = false,
  isPowerOn: Boolean = true,
  onPowerToggle: () -> Unit = {},
  showFlankingBassSpectrum: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val currentPercent by rememberUpdatedState(percent)
  val currentCeiling by rememberUpdatedState(maxCeilingPercent.coerceIn(20, 100))
  val currentOnChange by rememberUpdatedState(onPercentChange)
  var lastBucket by remember { mutableIntStateOf(percent / 5) }

  val animatedPercent by
    animateFloatAsState(
      targetValue = percent.toFloat(),
      animationSpec = spring(stiffness = 480f, dampingRatio = 0.85f),
      label = "hero_dial_percent",
    )

  val primaryColor = MaterialTheme.colorScheme.primary
  val brightCyan = if (palette.isDark) Color(0xFF8BE2FF) else Color(0xFF0EA5E9)
  val activeMidBlue = if (palette.isDark) Color(0xFF45A8FF) else Color(0xFF2563EB)

  val infiniteTransition = rememberInfiniteTransition(label = "dial_spectrum")
  val wavePhase by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = (2 * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "bass_spectrum_phase",
    )

  fun updateFromOffset(offset: Offset, size: Size) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val dx = offset.x - center.x
    val dy = offset.y - center.y
    var angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()
    if (angleDeg < 0f) angleDeg += 360f
    val relative =
      when {
        angleDeg >= 135f -> angleDeg - 135f
        angleDeg <= 45f -> angleDeg + 225f
        else -> if (angleDeg < 90f) 270f else 0f
      }
    val next = ((relative / 270f) * 100f).roundToInt().coerceIn(0, currentCeiling)
    val bucket = next / 5
    if (bucket != lastBucket) {
      lastBucket = bucket
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    if (next != currentPercent) {
      currentOnChange(next)
    }
  }

  val containerHeight = if (showDockedPowerButton) dialDiameter + 20.dp else dialDiameter

  Box(
    modifier = modifier.fillMaxWidth().height(containerHeight),
    contentAlignment = Alignment.TopCenter,
  ) {
    if (showFlankingBassSpectrum) {
      Canvas(modifier = Modifier.fillMaxWidth().height(dialDiameter)) {
        val barCount = 44
        val barSpacing = size.width / barCount
        val barW = (barSpacing * 0.48f).coerceAtLeast(2.dp.toPx())
        val midY = size.height / 2f
        val energyScale =
          if (isActive) (0.35f + (animatedPercent / 100f) * 0.65f) else 0.18f

        for (i in 0 until barCount) {
          val x = (i + 0.5f) * barSpacing
          val distNorm = abs((i - (barCount - 1) / 2f) / (barCount / 2f))
          val ringWindow =
            if (distNorm < 0.42f) 0.15f else (1f - ((distNorm - 0.42f) / 0.58f)).coerceIn(0f, 1f)
          val harmonic =
            (0.45f +
              0.35f * sin(i * 0.62f + wavePhase) +
              0.20f * sin(i * 1.35f - wavePhase * 0.7f))
              .coerceIn(0.15f, 1f)
          val barH = size.height * 0.62f * ringWindow * harmonic * energyScale
          if (barH > 2.dp.toPx()) {
            val isWarmInner = distNorm in 0.38f..0.72f
            val baseColor = if (isWarmInner) palette.bassWarmBar else palette.bassCoolBar
            drawRoundRect(
              color = baseColor.copy(alpha = (0.58f * ringWindow).coerceIn(0.08f, 0.68f)),
              topLeft = Offset(x - barW / 2f, midY - barH / 2f),
              size = Size(barW, barH),
              cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
          }
        }
      }
    }

    Box(
      modifier =
        Modifier.size(dialDiameter)
          .testTag("hero_boost_dial")
          .semantics {
            contentDescription = "$subtitleLabel at $percent percent"
            progressBarRangeInfo = ProgressBarRangeInfo(percent / 100f, 0f..1f)
          }
          .pointerInput(Unit) {
            detectTapGestures { offset ->
              updateFromOffset(offset, Size(size.width.toFloat(), size.height.toFloat()))
            }
          }
          .pointerInput(Unit) {
            detectDragGestures { change, _ ->
              change.consume()
              updateFromOffset(change.position, Size(size.width.toFloat(), size.height.toFloat()))
            }
          },
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        val strokeWidth = 11.dp.toPx()
        val diameter = size.minDimension - strokeWidth * 2f
        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        val arcSize = Size(diameter, diameter)
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = diameter / 2f

        // Frosted interior circle
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(palette.dialInteriorCenter, palette.dialInteriorEdge),
              center = center,
              radius = radius,
            ),
          radius = radius - strokeWidth * 0.3f,
          center = center,
        )

        // Outer specular glass rim
        drawCircle(
          brush =
            Brush.linearGradient(
              colors =
                listOf(palette.dialOuterRimStart, palette.cardBorderMid, palette.dialOuterRimEnd),
            ),
          radius = radius + strokeWidth * 0.72f,
          center = center,
          style = Stroke(width = 1.2.dp.toPx()),
        )

        // Subtle inner ring border
        drawCircle(
          color = palette.dialInnerRing,
          radius = radius - strokeWidth * 0.48f,
          center = center,
          style = Stroke(width = 1.dp.toPx()),
        )

        // Background track arc
        drawArc(
          color = palette.dialTrack,
          startAngle = 135f,
          sweepAngle = 270f,
          useCenter = false,
          topLeft = topLeft,
          size = arcSize,
          style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )

        val sweep = ((animatedPercent / 100f) * 270f).coerceIn(0f, 270f)
        if (sweep > 0.5f) {
          val glowAlpha = if (isActive) 0.25f else 0.08f
          drawArc(
            color = activeMidBlue.copy(alpha = glowAlpha),
            startAngle = 135f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth * 2.1f, cap = StrokeCap.Round),
          )

          val arcBrush =
            if (isActive) {
              Brush.sweepGradient(
                colorStops =
                  arrayOf(
                    0.0f to primaryColor,
                    0.35f to brightCyan,
                    0.75f to activeMidBlue,
                    1.0f to brightCyan,
                  ),
                center = center,
              )
            } else {
              Brush.linearGradient(
                listOf(
                  palette.textSecondary.copy(alpha = 0.45f),
                  palette.textSecondary.copy(alpha = 0.25f),
                )
              )
            }

          drawArc(
            brush = arcBrush,
            startAngle = 135f,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
          )
        }
      }

      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "$percent%",
          fontSize = if (dialDiameter >= 210.dp) 44.sp else 40.sp,
          fontWeight = FontWeight.SemiBold,
          color =
            if (isActive) palette.textPrimary
            else palette.textPrimary.copy(alpha = 0.72f),
          style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = subtitleLabel,
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textSecondary,
        )
      }
    }

    if (showDockedPowerButton) {
      val powerBg by
        animateColorAsState(
          targetValue = if (isPowerOn) primaryColor else palette.powerOffBgBottom,
          label = "power_btn_bg",
        )
      val powerTop = lerp(primaryColor, Color.White, if (palette.isDark) 0.20f else 0.16f)
      val powerOnIconTint =
        if (primaryColor.luminance() > 0.48f) Color(0xFF0A1220) else Color.White
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .offset(y = (-6).dp)
            .size(52.dp)
            .shadow(elevation = if (isPowerOn) 10.dp else 4.dp, shape = CircleShape)
            .clip(CircleShape)
            .background(
              brush =
                Brush.verticalGradient(
                  colors =
                    if (isPowerOn) listOf(powerTop, powerBg)
                    else listOf(palette.powerOffBgTop, palette.powerOffBgBottom)
                ),
              shape = CircleShape,
            )
            .border(
              width = 1.2.dp,
              brush =
                Brush.verticalGradient(
                  if (isPowerOn) listOf(Color(0x88FFFFFF), Color(0x22FFFFFF))
                  else listOf(palette.cardBorderStart, palette.cardBorderEnd),
                ),
              shape = CircleShape,
            )
            .clickable(onClick = onPowerToggle)
            .testTag("master_power_button"),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.PowerSettingsNew,
          contentDescription = if (isPowerOn) "Turn Boost Off" else "Turn Boost On",
          tint = if (isPowerOn) powerOnIconTint else palette.powerOffIcon,
          modifier = Modifier.size(26.dp),
        )
      }
    }
  }
}
