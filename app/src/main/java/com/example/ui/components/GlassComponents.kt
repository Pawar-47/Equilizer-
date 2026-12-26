package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BoostTab
import com.example.data.ThemeMode

@Immutable
data class GlassPalette(
  val isDark: Boolean,
  val textPrimary: Color,
  val textSecondary: Color,
  val iconTint: Color,
  val glowingIconTint: Color,
  val cardFillTop: Color,
  val cardFillMid: Color,
  val cardFillBottom: Color,
  val cardSheenTop: Color,
  val cardBorderStart: Color,
  val cardBorderMid: Color,
  val cardBorderEnd: Color,
  val badgeFillTop: Color,
  val badgeFillBottom: Color,
  val badgeBorder: Color,
  val dialInteriorCenter: Color,
  val dialInteriorEdge: Color,
  val dialOuterRimStart: Color,
  val dialOuterRimEnd: Color,
  val dialInnerRing: Color,
  val dialTrack: Color,
  val sliderTrack: Color,
  val sliderThumbBorder: Color,
  val knobCapLight: Color,
  val knobCapDark: Color,
  val knobBorder: Color,
  val knobPointerActive: Color,
  val knobPointerInactive: Color,
  val gridLine: Color,
  val gridZeroLine: Color,
  val switchTrackOff: Color,
  val switchBorder: Color,
  val navBgTop: Color,
  val navBgBottom: Color,
  val navBorderStart: Color,
  val navBorderEnd: Color,
  val navInactiveTint: Color,
  val powerOffBgTop: Color,
  val powerOffBgBottom: Color,
  val powerOffIcon: Color,
  val bassWarmBar: Color,
  val bassCoolBar: Color,
  val waveBar: Color,
  val waveSplineMid: Color,
)

// Exact reference smoked translucent iOS-style glass palette over deep midnight navy + soft silk drapes
private val DarkGlassPalette =
  GlassPalette(
    isDark = true,
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFC8D3E4),
    iconTint = Color(0xFFFFFFFF),
    glowingIconTint = Color(0xFF70CAFF),
    // Translucent smoked charcoal-slate glass (~32-40% opacity) so diffused silk warmly tints through
    cardFillTop = Color(0x4D2C3A52),
    cardFillMid = Color(0x5C1B2538),
    cardFillBottom = Color(0x6B121A2A),
    cardSheenTop = Color(0x16FFFFFF),
    cardBorderStart = Color(0x47FFFFFF),
    cardBorderMid = Color(0x17FFFFFF),
    cardBorderEnd = Color(0x28FFFFFF),
    badgeFillTop = Color(0x48384966),
    badgeFillBottom = Color(0x661A2538),
    badgeBorder = Color(0x3DFFFFFF),
    dialInteriorCenter = Color(0x75121D32),
    dialInteriorEdge = Color(0x9E080F1D),
    dialOuterRimStart = Color(0x66FFFFFF),
    dialOuterRimEnd = Color(0x2EFFFFFF),
    dialInnerRing = Color(0x26FFFFFF),
    dialTrack = Color(0x29FFFFFF),
    sliderTrack = Color(0x38FFFFFF),
    sliderThumbBorder = Color(0x3B000000),
    knobCapLight = Color(0xFF283448),
    knobCapDark = Color(0xFF0E1523),
    knobBorder = Color(0x4DFFFFFF),
    knobPointerActive = Color(0xFFFFFFFF),
    knobPointerInactive = Color(0x88FFFFFF),
    gridLine = Color(0x18FFFFFF),
    gridZeroLine = Color(0x33FFFFFF),
    switchTrackOff = Color(0x3DFFFFFF),
    switchBorder = Color(0x3DFFFFFF),
    // Luminous frosted bottom navigation capsule matching reference Screens 1-6
    navBgTop = Color(0x663B4961),
    navBgBottom = Color(0x7D1B2436),
    navBorderStart = Color(0x52FFFFFF),
    navBorderEnd = Color(0x26FFFFFF),
    navInactiveTint = Color(0xFFD2DCEB),
    powerOffBgTop = Color(0x7A2B3A54),
    powerOffBgBottom = Color(0x99131D2E),
    powerOffIcon = Color(0xFFA0AEC0),
    bassWarmBar = Color(0xFFE5A96D),
    bassCoolBar = Color(0xFF6BB4FF),
    waveBar = Color(0xFF70C4FF),
    waveSplineMid = Color(0xD8FFFFFF),
  )

// Soft, readable frosted daylight glass counterpart
private val LightGlassPalette =
  GlassPalette(
    isDark = false,
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    iconTint = Color(0xFF0F172A),
    glowingIconTint = Color(0xFF1D6BFF),
    cardFillTop = Color(0xBAFFFFFF),
    cardFillMid = Color(0xB2ECF2FB),
    cardFillBottom = Color(0xBCE1EAF8),
    cardSheenTop = Color(0x38FFFFFF),
    cardBorderStart = Color(0xCCFFFFFF),
    cardBorderMid = Color(0x2E64748B),
    cardBorderEnd = Color(0x42475569),
    badgeFillTop = Color(0xE8F7FAFF),
    badgeFillBottom = Color(0xDCE0E9F7),
    badgeBorder = Color(0x3D475569),
    dialInteriorCenter = Color(0xDCF4F8FE),
    dialInteriorEdge = Color(0xD6DFEAFA),
    dialOuterRimStart = Color(0xCCFFFFFF),
    dialOuterRimEnd = Color(0x4D475569),
    dialInnerRing = Color(0x240F172A),
    dialTrack = Color(0x220F172A),
    sliderTrack = Color(0x260F172A),
    sliderThumbBorder = Color(0x4D334155),
    knobCapLight = Color(0xFFF6F9FF),
    knobCapDark = Color(0xFFD2DEF0),
    knobBorder = Color(0x4D475569),
    knobPointerActive = Color(0xFF0F172A),
    knobPointerInactive = Color(0x78334155),
    gridLine = Color(0x180F172A),
    gridZeroLine = Color(0x330F172A),
    switchTrackOff = Color(0x300F172A),
    switchBorder = Color(0x3D334155),
    navBgTop = Color(0xCCFFFFFF),
    navBgBottom = Color(0xCFE2EBF9),
    navBorderStart = Color(0xCCFFFFFF),
    navBorderEnd = Color(0x44475569),
    navInactiveTint = Color(0xFF334155),
    powerOffBgTop = Color(0xECF3F7FE),
    powerOffBgBottom = Color(0xDCD8E2F3),
    powerOffIcon = Color(0xFF475569),
    bassWarmBar = Color(0xFFC87D32),
    bassCoolBar = Color(0xFF2563EB),
    waveBar = Color(0xFF2563EB),
    waveSplineMid = Color(0xCC0284C7),
  )

val LocalGlassPalette = staticCompositionLocalOf { DarkGlassPalette }

@Composable
fun isClearBoostDarkTheme(themeMode: ThemeMode): Boolean =
  when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

@Composable
fun AtmosphericSilkBackground(
  themeMode: ThemeMode,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val isDark = isClearBoostDarkTheme(themeMode)
  val palette = if (isDark) DarkGlassPalette else LightGlassPalette
  val previewPainter =
    if (LocalInspectionMode.current) {
      painterResource(R.drawable.img_silk_atmosphere_1798301531065)
    } else {
      null
    }

  val silkBlurMod =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(20.dp) else Modifier

  CompositionLocalProvider(LocalGlassPalette provides palette) {
    Box(modifier = modifier.fillMaxSize()) {
      if (isDark) {
        // 1. Deep midnight navy-obsidian base
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0xFF070E1B), Color(0xFF0D192E), Color(0xFF091120))
                )
              )
        )

        // 2. Soft, broad sweeping cool-steel blue and warm champagne silk folds spanning top-to-bottom
        //    so translucent glass cards & bottom nav softly catch both blue and warm bronze tones
        Canvas(modifier = Modifier.fillMaxSize().then(silkBlurMod)) {
          val w = size.width
          val h = size.height

          // Cool steel-blue silk glow on upper-left & mid-right (behind top dial & upper cards)
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0x883A5E8E), Color(0x36243D63), Color.Transparent),
                center = Offset(w * 0.14f, h * 0.36f),
                radius = w * 0.85f,
              ),
            radius = w * 0.85f,
            center = Offset(w * 0.14f, h * 0.36f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0x70436BA0), Color(0x2827426B), Color.Transparent),
                center = Offset(w * 0.90f, h * 0.28f),
                radius = w * 0.78f,
              ),
            radius = w * 0.78f,
            center = Offset(w * 0.90f, h * 0.28f),
          )

          // Warm champagne-gold silk folds sweeping across mid-right & lower-left/bottom behind glass cards
          val warmSilkFold =
            Path().apply {
              moveTo(-w * 0.15f, h * 0.56f)
              cubicTo(w * 0.25f, h * 0.34f, w * 0.68f, h * 0.62f, w * 1.15f, h * 0.42f)
              lineTo(w * 1.15f, h * 0.96f)
              cubicTo(w * 0.68f, h * 1.04f, w * 0.24f, h * 0.72f, -w * 0.15f, h * 0.92f)
              close()
            }
          drawPath(
            path = warmSilkFold,
            brush =
              Brush.linearGradient(
                colors = listOf(Color(0x4D7A624B), Color(0x669C7B5C), Color(0x365C4939)),
                start = Offset(0f, h * 0.45f),
                end = Offset(w, h * 0.95f),
              ),
          )

          // Subtle lower cool-slate sheen under bottom nav
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0x523B5882), Color.Transparent),
                center = Offset(w * 0.78f, h * 0.88f),
                radius = w * 0.75f,
              ),
            radius = w * 0.75f,
            center = Offset(w * 0.78f, h * 0.88f),
          )
        }

        // 3. Softened photographic silk ribbon texture subtly layered at low alpha
        AsyncImage(
          model = R.drawable.img_silk_atmosphere_1798301531065,
          contentDescription = null,
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          alpha = 0.28f,
          modifier = Modifier.fillMaxSize().then(silkBlurMod),
        )

        // 4. Gentle top & bottom readability vignette (keeps header & nav effortlessly crisp)
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colorStops =
                    arrayOf(
                      0.0f to Color(0x9E070D19),
                      0.20f to Color(0x2B091120),
                      0.55f to Color(0x1E08101E),
                      0.85f to Color(0x3308101E),
                      1.0f to Color(0x88070C17),
                    )
                )
              )
        )
      } else {
        // Soft, luminous cool-pearl & subtle warm-sand silk backdrop for Light Mode
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0xFFD5E1F2), Color(0xFFE3ECF8), Color(0xFFD7E2F3))
                )
              )
        )

        Canvas(modifier = Modifier.fillMaxSize().then(silkBlurMod)) {
          val w = size.width
          val h = size.height
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0x668BB1E2), Color.Transparent),
                center = Offset(w * 0.16f, h * 0.34f),
                radius = w * 0.85f,
              ),
            radius = w * 0.85f,
            center = Offset(w * 0.16f, h * 0.34f),
          )
          drawCircle(
            brush =
              Brush.radialGradient(
                colors = listOf(Color(0x52DEC4A8), Color.Transparent),
                center = Offset(w * 0.82f, h * 0.62f),
                radius = w * 0.80f,
              ),
            radius = w * 0.80f,
            center = Offset(w * 0.82f, h * 0.62f),
          )
        }

        AsyncImage(
          model = R.drawable.img_silk_atmosphere_1798301531065,
          contentDescription = null,
          placeholder = previewPainter,
          error = previewPainter,
          contentScale = ContentScale.Crop,
          alpha = 0.12f,
          modifier = Modifier.fillMaxSize().then(silkBlurMod),
        )
      }

      content()
    }
  }
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  isHighlighted: Boolean = false,
  onClick: (() -> Unit)? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = LocalGlassPalette.current
  val primary = MaterialTheme.colorScheme.primary
  val fillBrush =
    if (isHighlighted) {
      if (palette.isDark) {
        Brush.verticalGradient(colors = listOf(primary.copy(alpha = 0.34f), Color(0x70152136)))
      } else {
        Brush.verticalGradient(colors = listOf(primary.copy(alpha = 0.18f), Color(0xCAE6EFFA)))
      }
    } else {
      Brush.verticalGradient(
        colors = listOf(palette.cardFillTop, palette.cardFillMid, palette.cardFillBottom),
      )
    }

  val borderBrush =
    if (isHighlighted) {
      Brush.linearGradient(
        colors = listOf(primary.copy(alpha = 0.78f), palette.cardBorderEnd),
      )
    } else {
      Brush.linearGradient(
        colors = listOf(palette.cardBorderStart, palette.cardBorderMid, palette.cardBorderEnd),
      )
    }

  val clickableMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

  Box(
    modifier =
      modifier
        .clip(shape)
        .background(brush = fillBrush, shape = shape)
        // Subtle inner top specular reflection strip matching cut glass
        .background(
          brush =
            Brush.verticalGradient(
              colorStops =
                arrayOf(
                  0.0f to palette.cardSheenTop,
                  0.35f to Color.Transparent,
                  1.0f to Color.Transparent,
                )
            ),
          shape = shape,
        )
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .then(clickableMod),
    content = content,
  )
}

@Composable
fun GlassIconBadge(
  icon: ImageVector,
  contentDescription: String? = null,
  isGlowingBlue: Boolean = false,
  size: Dp = 42.dp,
  iconSize: Dp = 20.dp,
) {
  val palette = LocalGlassPalette.current
  val primary = MaterialTheme.colorScheme.primary
  val bgBrush =
    if (isGlowingBlue) {
      if (palette.isDark) {
        Brush.radialGradient(colors = listOf(primary.copy(alpha = 0.44f), Color(0x88131E33)))
      } else {
        Brush.radialGradient(colors = listOf(primary.copy(alpha = 0.24f), Color(0xFFDBEAFE)))
      }
    } else {
      Brush.verticalGradient(colors = listOf(palette.badgeFillTop, palette.badgeFillBottom))
    }
  val borderColor =
    if (isGlowingBlue) primary.copy(alpha = 0.58f) else palette.badgeBorder

  Box(
    modifier =
      Modifier.size(size)
        .clip(CircleShape)
        .background(bgBrush, CircleShape)
        .border(1.dp, borderColor, CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = contentDescription,
      tint = if (isGlowingBlue) palette.glowingIconTint else palette.iconTint,
      modifier = Modifier.size(iconSize),
    )
  }
}

@Composable
fun GlassSwitch(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  contentDescription: String = "Toggle switch",
) {
  val palette = LocalGlassPalette.current
  val primary = MaterialTheme.colorScheme.primary
  val trackColor by
    animateColorAsState(
      targetValue = if (checked) primary else palette.switchTrackOff,
      label = "glass_switch_track",
    )
  val thumbOffset by
    animateDpAsState(
      targetValue = if (checked) 23.dp else 3.dp,
      animationSpec = spring(stiffness = 500f, dampingRatio = 0.8f),
      label = "glass_switch_thumb",
    )

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .semantics { this.contentDescription = contentDescription }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          role = Role.Switch,
          onClick = { onCheckedChange(!checked) },
        ),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.width(50.dp)
          .height(28.dp)
          .clip(CircleShape)
          .background(trackColor)
          .border(1.dp, palette.switchBorder, CircleShape),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier =
          Modifier.offset(x = thumbOffset)
            .size(22.dp)
            .shadow(4.dp, CircleShape)
            .clip(CircleShape)
            .background(Color.White)
      )
    }
  }
}

@Composable
fun GlassScreenHeader(
  title: String,
  showBackButton: Boolean = true,
  onBackClick: () -> Unit = {},
  rightAction: (@Composable () -> Unit)? = null,
) {
  val palette = LocalGlassPalette.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (showBackButton) {
      IconButton(
        onClick = onBackClick,
        modifier = Modifier.testTag("header_back_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "Back",
          tint = palette.iconTint,
        )
      }
    } else {
      Spacer(modifier = Modifier.size(48.dp))
    }

    Text(
      text = title,
      style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
      color = palette.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
      textAlign = TextAlign.Center,
    )

    if (rightAction != null) {
      rightAction()
    } else {
      Spacer(modifier = Modifier.size(48.dp))
    }
  }
}

private data class ClearBoostNavItem(
  val tab: BoostTab,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val ClearBoostNavItems =
  listOf(
    ClearBoostNavItem(BoostTab.BOOST, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    ClearBoostNavItem(BoostTab.EQUALIZER, "EQ", Icons.Rounded.Equalizer, Icons.Outlined.Equalizer),
    ClearBoostNavItem(BoostTab.VOICE, "Voice", Icons.Rounded.Mic, Icons.Outlined.Mic),
    ClearBoostNavItem(BoostTab.BASS, "Bass", Icons.Rounded.Headphones, Icons.Outlined.Headphones),
    ClearBoostNavItem(BoostTab.STUDIO, "More", Icons.Rounded.MoreHoriz, Icons.Outlined.MoreHoriz),
  )

@Composable
fun FloatingGlassBottomNav(
  selectedTab: BoostTab,
  onSelectTab: (BoostTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  val effectiveTab =
    if (selectedTab == BoostTab.PROFILES) BoostTab.EQUALIZER else selectedTab
  val primary = MaterialTheme.colorScheme.primary

  val navShape = RoundedCornerShape(26.dp)
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 10.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .clip(navShape)
          .background(
            brush = Brush.verticalGradient(colors = listOf(palette.navBgTop, palette.navBgBottom)),
            shape = navShape,
          )
          .background(
            brush =
              Brush.verticalGradient(
                colorStops =
                  arrayOf(
                    0.0f to palette.cardSheenTop,
                    0.45f to Color.Transparent,
                    1.0f to Color.Transparent,
                  )
              ),
            shape = navShape,
          )
          .border(
            width = 1.dp,
            brush =
              Brush.linearGradient(
                listOf(palette.navBorderStart, palette.cardBorderMid, palette.navBorderEnd),
              ),
            shape = navShape,
          )
          .testTag("control_center_tabs"),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        ClearBoostNavItems.forEach { item ->
          val selected = effectiveTab == item.tab
          val pillShape = RoundedCornerShape(21.dp)
          val pillTop = lerp(primary, Color.White, if (palette.isDark) 0.14f else 0.16f)
          val selectedContentColor =
            if (primary.luminance() > 0.48f) Color(0xFF0A1220) else Color.White
          val pillMod =
            if (selected) {
              Modifier.background(
                  brush = Brush.verticalGradient(colors = listOf(pillTop, primary)),
                  shape = pillShape,
                )
                .border(1.dp, Color(0x55FFFFFF), pillShape)
            } else {
              Modifier
            }

          Column(
            modifier =
              Modifier.weight(1f)
                .clip(pillShape)
                .then(pillMod)
                .clickable(onClick = { onSelectTab(item.tab) })
                .padding(vertical = 7.dp)
                .testTag("tab_${item.tab.name.lowercase()}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
              contentDescription = item.label,
              tint = if (selected) selectedContentColor else palette.navInactiveTint,
              modifier = Modifier.size(21.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = item.label,
              fontSize = 11.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              color = if (selected) selectedContentColor else palette.navInactiveTint,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
