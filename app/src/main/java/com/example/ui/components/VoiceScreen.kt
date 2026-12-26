package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun VoiceScreen(
  profile: RouteProfile,
  isMasterEnabled: Boolean,
  onBackClick: () -> Unit,
  onToggleVoiceEnhancement: (Boolean) -> Unit,
  onVoiceClarityChange: (Int) -> Unit,
  onNoiseReductionChange: (Int) -> Unit,
  onVocalPresenceChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  var showInfoDialog by remember { mutableStateOf(false) }

  val voiceActive = isMasterEnabled && profile.voiceEnhancementEnabled

  Column(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      GlassScreenHeader(
        title = stringResource(R.string.screen_voice),
        showBackButton = true,
        onBackClick = onBackClick,
        rightAction = {
          IconButton(
            onClick = { showInfoDialog = true },
            modifier = Modifier.testTag("voice_info_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Info,
              contentDescription = "Voice processing info",
              tint = palette.iconTint,
            )
          }
        },
      )

      Spacer(modifier = Modifier.height(6.dp))

      VoiceHeroMicMedallion(isActive = voiceActive)

      Spacer(modifier = Modifier.height(14.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = stringResource(R.string.voice_enhancement),
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textPrimary,
        )
        GlassSwitch(
          checked = profile.voiceEnhancementEnabled,
          onCheckedChange = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggleVoiceEnhancement(it)
          },
          contentDescription = "Voice Enhancement",
          modifier = Modifier.testTag("voice_enhancement_switch"),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        VoiceSliderGlassCard(
          icon = Icons.Rounded.GraphicEq,
          isGlowingIcon = true,
          title = stringResource(R.string.voice_clarity),
          percent = profile.voiceClarityPercent,
          onPercentChange = onVoiceClarityChange,
          tag = "voice_clarity_slider",
        )
        VoiceSliderGlassCard(
          icon = Icons.Rounded.VerifiedUser,
          isGlowingIcon = true,
          title = stringResource(R.string.voice_noise_reduction),
          percent = profile.voiceNoiseReductionPercent,
          onPercentChange = onNoiseReductionChange,
          tag = "voice_noise_reduction_slider",
        )
        VoiceSliderGlassCard(
          icon = Icons.Outlined.Person,
          isGlowingIcon = false,
          title = stringResource(R.string.voice_presence),
          percent = profile.voicePresencePercent,
          onPercentChange = onVocalPresenceChange,
          tag = "voice_presence_slider",
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
    }

    VoiceHarmonicWaveVisualizer(
      isActive = voiceActive,
      energyRatio = (profile.voiceClarityPercent + profile.voicePresencePercent) / 200f,
      modifier = Modifier.fillMaxWidth().height(72.dp),
    )
  }

  if (showInfoDialog) {
    AlertDialog(
      onDismissRequest = { showInfoDialog = false },
      title = { Text("Voice Enhancement") },
      text = {
        Text(
          "Combines sub-bass rumble attenuation (32–125 Hz) with upper-mid intelligibility presence (500 Hz–4 kHz) in the DynamicsProcessing stage so podcasts, calls, and dialogue stay crystal clear.",
        )
      },
      confirmButton = {
        TextButton(onClick = { showInfoDialog = false }) { Text("Got it") }
      },
    )
  }
}

@Composable
private fun VoiceHeroMicMedallion(isActive: Boolean) {
  val palette = LocalGlassPalette.current
  val ringBrush =
    if (isActive) {
      Brush.linearGradient(
        listOf(palette.dialOuterRimStart, Color(0x883895FF), palette.dialOuterRimEnd),
      )
    } else {
      Brush.linearGradient(
        listOf(palette.dialOuterRimStart, palette.cardBorderMid, palette.dialOuterRimEnd),
      )
    }
  val fillBrush =
    if (isActive) {
      if (palette.isDark) {
        Brush.radialGradient(colors = listOf(Color(0x523462A6), Color(0x78101A2C)))
      } else {
        Brush.radialGradient(colors = listOf(Color(0xDDEAF3FF), Color(0xCCD6E6FC)))
      }
    } else {
      if (palette.isDark) {
        Brush.radialGradient(colors = listOf(Color(0x482B3A54), Color(0x75101A2C)))
      } else {
        Brush.radialGradient(colors = listOf(palette.dialInteriorCenter, palette.dialInteriorEdge))
      }
    }

  Box(
    modifier =
      Modifier.size(146.dp)
        .clip(CircleShape)
        .background(fillBrush, CircleShape)
        .border(1.4.dp, ringBrush, CircleShape)
        .padding(7.dp)
        .border(1.dp, palette.dialInnerRing, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.Mic,
      contentDescription = "Voice Studio Microphone",
      tint = if (isActive && !palette.isDark) palette.glowingIconTint else palette.iconTint,
      modifier = Modifier.size(54.dp),
    )
  }
}

@Composable
private fun VoiceSliderGlassCard(
  icon: ImageVector,
  isGlowingIcon: Boolean,
  title: String,
  percent: Int,
  onPercentChange: (Int) -> Unit,
  tag: String,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  val currentPercent by rememberUpdatedState(percent)
  val currentOnChange by rememberUpdatedState(onPercentChange)

  GlassCard(
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier.fillMaxWidth().height(72.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      GlassIconBadge(
        icon = icon,
        isGlowingBlue = isGlowingIcon,
        size = 42.dp,
        iconSize = 21.dp,
      )
      Spacer(modifier = Modifier.width(12.dp))
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.Center,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
          )
          Text(
            text = "$percent%",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textSecondary,
          )
        }
        Spacer(modifier = Modifier.height(6.dp))

        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(26.dp)
              .testTag(tag)
              .semantics {
                contentDescription = "$title at $percent percent"
                progressBarRangeInfo = ProgressBarRangeInfo(percent / 100f, 0f..1f)
              }
              .pointerInput(Unit) {
                detectTapGestures { offset ->
                  val ratio = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  currentOnChange((ratio * 100f).roundToInt())
                }
              }
              .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                  change.consume()
                  val ratio =
                    (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                  val next = (ratio * 100f).roundToInt()
                  if (next != currentPercent && next % 5 == 0) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  }
                  currentOnChange(next)
                }
              },
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxWidth().height(16.dp)) {
            val trackH = 4.dp.toPx()
            val midY = size.height / 2f
            val fillW = (size.width * (percent / 100f)).coerceIn(0f, size.width)
            val thumbX = fillW.coerceIn(7.dp.toPx(), size.width - 7.dp.toPx())

            drawRoundRect(
              color = palette.sliderTrack,
              topLeft = Offset(0f, midY - trackH / 2f),
              size = Size(size.width, trackH),
              cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
            )
            if (fillW > 1f) {
              drawRoundRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFF1E74FF), Color(0xFF5DC1FF))),
                topLeft = Offset(0f, midY - trackH / 2f),
                size = Size(fillW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
              )
            }
            drawCircle(
              color = palette.sliderThumbBorder,
              radius = 8.dp.toPx(),
              center = Offset(thumbX, midY + 0.5.dp.toPx()),
            )
            drawCircle(
              color = Color.White,
              radius = 6.5.dp.toPx(),
              center = Offset(thumbX, midY),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun VoiceHarmonicWaveVisualizer(
  isActive: Boolean,
  energyRatio: Float,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val infinite = rememberInfiniteTransition(label = "voice_wave")
  val phase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = (2 * PI).toFloat(),
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 3800, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "voice_phase",
    )

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val midY = h * 0.56f
    val barCount = 58
    val spacing = w / barCount
    val scale = if (isActive) (0.55f + 0.45f * energyRatio) else 0.30f

    for (i in 0 until barCount) {
      val x = (i + 0.5f) * spacing
      val edgeWindow = 1f - abs((x / w) - 0.5f) * 1.85f
      val envelope = edgeWindow.coerceIn(0f, 1f)
      val amp =
        (0.32f +
          0.42f * sin(i * 0.35f + phase) +
          0.26f * sin(i * 0.78f - phase * 1.2f))
          .coerceIn(0.12f, 1f)
      val barH = h * 0.72f * envelope * amp * scale
      if (barH > 1.5.dp.toPx()) {
        drawLine(
          color = palette.waveBar.copy(alpha = (0.58f * envelope).coerceIn(0.06f, 0.60f)),
          start = Offset(x, midY - barH / 2f),
          end = Offset(x, midY + barH / 2f),
          strokeWidth = 1.6.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
    }

    val sinePath =
      Path().apply {
        val steps = 60
        for (s in 0..steps) {
          val t = s / steps.toFloat()
          val x = t * w
          val env = (1f - abs(t - 0.5f) * 1.7f).coerceIn(0f, 1f)
          val y = midY + sin(t * 6.5f * PI.toFloat() + phase) * (h * 0.26f * env * scale)
          if (s == 0) moveTo(x, y) else lineTo(x, y)
        }
      }

    val secondaryPath =
      Path().apply {
        val steps = 60
        for (s in 0..steps) {
          val t = s / steps.toFloat()
          val x = t * w
          val env = (1f - abs(t - 0.5f) * 1.75f).coerceIn(0f, 1f)
          val y = midY + sin(t * 5.2f * PI.toFloat() - phase * 0.85f) * (h * 0.22f * env * scale)
          if (s == 0) moveTo(x, y) else lineTo(x, y)
        }
      }

    drawPath(
      path = secondaryPath,
      brush =
        Brush.horizontalGradient(
          listOf(
            Color.Transparent,
            palette.waveBar.copy(alpha = 0.55f),
            palette.waveBar.copy(alpha = 0.55f),
            Color.Transparent,
          ),
        ),
      style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round),
    )

    drawPath(
      path = sinePath,
      brush =
        Brush.horizontalGradient(
          listOf(Color.Transparent, palette.waveSplineMid, palette.waveBar, Color.Transparent),
        ),
      style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}
