package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CuratedProfile
import com.example.data.CustomUserPreset
import com.example.data.RouteProfile

@Composable
fun SoundProfilesScreen(
  profile: RouteProfile,
  customPresets: List<CustomUserPreset>,
  onBackClick: () -> Unit,
  onSelectCuratedProfile: (CuratedProfile) -> Unit,
  onSelectCustomPreset: (CustomUserPreset) -> Unit,
  onSaveCustomPreset: (String) -> Unit,
  onDeleteCustomPreset: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val haptics = LocalHapticFeedback.current
  var showCreateDialog by remember { mutableStateOf(false) }
  var newProfileName by remember { mutableStateOf("") }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp),
  ) {
    GlassScreenHeader(
      title = stringResource(R.string.screen_sound_profiles),
      showBackButton = true,
      onBackClick = onBackClick,
      rightAction = {
        IconButton(
          onClick = {
            newProfileName = ""
            showCreateDialog = true
          },
          modifier = Modifier.testTag("profiles_add_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Create sound profile",
            tint = palette.iconTint,
          )
        }
      },
    )

    Spacer(modifier = Modifier.height(6.dp))

    val balancedSelected =
      profile.curatedProfileKey == CuratedProfile.BALANCED.storageKey &&
        profile.customPresetId == null
    HeroBalancedProfileCard(
      isSelected = balancedSelected,
      onClick = {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onSelectCuratedProfile(CuratedProfile.BALANCED)
      },
    )

    Spacer(modifier = Modifier.height(12.dp))

    val listProfiles =
      listOf(
        CuratedProfile.MUSIC,
        CuratedProfile.CINEMA,
        CuratedProfile.PODCAST,
        CuratedProfile.BASS,
        CuratedProfile.CLASSICAL,
      )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      listProfiles.forEach { item ->
        val selected =
          profile.curatedProfileKey == item.storageKey && profile.customPresetId == null
        CuratedProfileListRow(
          curated = item,
          isSelected = selected,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectCuratedProfile(item)
          },
        )
      }

      if (customPresets.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = "Custom Profiles",
          fontSize = 13.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textSecondary,
          modifier = Modifier.padding(start = 4.dp),
        )
        customPresets.forEach { custom ->
          val selected = profile.customPresetId == custom.id
          GlassCard(
            shape = RoundedCornerShape(18.dp),
            isHighlighted = selected,
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onSelectCustomPreset(custom)
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              GlassIconBadge(
                icon = Icons.Rounded.GraphicEq,
                isGlowingBlue = selected,
                size = 42.dp,
              )
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = custom.name,
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Medium,
                  color = palette.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "Saved 10-band curve",
                  fontSize = 12.sp,
                  color = palette.textSecondary,
                )
              }
              if (selected) {
                ActiveCheckCircle()
                Spacer(modifier = Modifier.width(4.dp))
              }
              IconButton(onClick = { onDeleteCustomPreset(custom.id) }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete ${custom.name}",
                  tint = palette.textSecondary,
                )
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(14.dp))
  }

  if (showCreateDialog) {
    AlertDialog(
      onDismissRequest = { showCreateDialog = false },
      title = { Text("New Sound Profile") },
      text = {
        OutlinedTextField(
          value = newProfileName,
          onValueChange = { newProfileName = it.take(24) },
          singleLine = true,
          label = { Text("Profile name") },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onSaveCustomPreset(newProfileName)
            showCreateDialog = false
          },
          enabled = newProfileName.trim().isNotEmpty(),
        ) {
          Text("Save")
        }
      },
      dismissButton = {
        TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
      },
    )
  }
}

@Composable
private fun HeroBalancedProfileCard(
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalGlassPalette.current
  val shape = RoundedCornerShape(20.dp)
  val previewPainter =
    if (LocalInspectionMode.current) painterResource(R.drawable.img_profile_balanced_1798301529058)
    else null

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(156.dp)
        .clip(shape)
        .border(
          width = if (isSelected) 1.4.dp else 1.dp,
          brush =
            Brush.linearGradient(
              if (isSelected) listOf(Color(0x9964C8FF), palette.cardBorderEnd)
              else listOf(palette.cardBorderStart, palette.cardBorderEnd),
            ),
          shape = shape,
        )
        .clickable(onClick = onClick)
        .testTag("sound_profile_balanced"),
  ) {
    AsyncImage(
      model = R.drawable.img_profile_balanced_1798301529058,
      contentDescription = "Balanced sound profile landscape",
      placeholder = previewPainter,
      error = previewPainter,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    // Photographic gradient scrim stays dark at bottom so white title stays crisp in both Light & Dark mode
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colorStops =
                arrayOf(
                  0.0f to Color.Transparent,
                  0.42f to Color(0x33070C17),
                  1.0f to Color(0xE6080E1B),
                ),
            )
          )
    )

    Row(
      modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = CuratedProfile.BALANCED.title,
          fontSize = 19.sp,
          fontWeight = FontWeight.SemiBold,
          color = Color.White,
        )
        Text(
          text = CuratedProfile.BALANCED.subtitle,
          fontSize = 13.sp,
          color = Color(0xFFE2E8F0),
        )
      }
      if (isSelected) {
        ActiveCheckCircle()
      } else {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = null,
          tint = Color(0xFFE2E8F0),
        )
      }
    }
  }
}

@Composable
private fun CuratedProfileListRow(
  curated: CuratedProfile,
  isSelected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalGlassPalette.current
  GlassCard(
    shape = RoundedCornerShape(18.dp),
    isHighlighted = isSelected,
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().height(62.dp).testTag("sound_profile_${curated.storageKey}"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val thumbShape = RoundedCornerShape(10.dp)
      when (curated) {
        CuratedProfile.BASS -> {
          Canvas(modifier = Modifier.width(72.dp).height(44.dp).clip(thumbShape)) {
            drawRect(
              brush = Brush.verticalGradient(listOf(Color(0xFF1A2D58), Color(0xFF0A1429))),
            )
            val mountainPath =
              Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.45f)
                lineTo(size.width * 0.28f, size.height * 0.22f)
                lineTo(size.width * 0.52f, size.height * 0.55f)
                lineTo(size.width * 0.78f, size.height * 0.18f)
                lineTo(size.width, size.height * 0.48f)
                lineTo(size.width, size.height)
                close()
              }
            drawPath(
              path = mountainPath,
              brush = Brush.verticalGradient(listOf(Color(0xFF3E78C7), Color(0xFF091224))),
            )
            drawCircle(
              color = Color(0x667CC4FF),
              radius = size.height * 0.36f,
              center = Offset(size.width * 0.5f, size.height * 0.25f),
            )
          }
        }
        else -> {
          val resId =
            when (curated) {
              CuratedProfile.CINEMA -> R.drawable.img_profile_cinema_1798301530664
              CuratedProfile.PODCAST -> R.drawable.img_profile_podcast_1798301530727
              CuratedProfile.CLASSICAL -> R.drawable.img_profile_classical_1798301530957
              else -> R.drawable.img_profile_balanced_1798301529058
            }
          val previewPainter =
            if (LocalInspectionMode.current) painterResource(resId) else null
          AsyncImage(
            model = resId,
            contentDescription = curated.title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.width(72.dp).height(44.dp).clip(thumbShape),
          )
        }
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = curated.title,
          fontSize = 15.sp,
          fontWeight = FontWeight.Medium,
          color = palette.textPrimary,
          maxLines = 1,
        )
        Text(
          text = curated.subtitle,
          fontSize = 12.sp,
          color = palette.textSecondary,
          maxLines = 1,
        )
      }

      if (isSelected) {
        ActiveCheckCircle()
      } else {
        Icon(
          imageVector = Icons.Rounded.ChevronRight,
          contentDescription = null,
          tint = palette.textSecondary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun ActiveCheckCircle() {
  Box(
    modifier =
      Modifier.size(26.dp)
        .clip(CircleShape)
        .background(Color(0xFF1E78FF), CircleShape)
        .border(1.dp, Color(0x66FFFFFF), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Rounded.Check,
      contentDescription = "Selected",
      tint = Color.White,
      modifier = Modifier.size(16.dp),
    )
  }
}
