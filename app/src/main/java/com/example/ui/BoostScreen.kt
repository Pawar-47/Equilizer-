package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccentTheme
import com.example.data.BoostTab
import com.example.data.BoostUiState
import com.example.data.CuratedProfile
import com.example.data.CustomUserPreset
import com.example.data.EqMode
import com.example.data.HeadphoneTargetTuning
import com.example.data.MbcDynamicsPreset
import com.example.data.OutputRoute
import com.example.data.ThemeMode
import com.example.ui.components.AtmosphericSilkBackground
import com.example.ui.components.BassStudioScreen
import com.example.ui.components.EqualizerScreen
import com.example.ui.components.FloatingGlassBottomNav
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroGlassDial
import com.example.ui.components.LocalGlassPalette
import com.example.ui.components.SettingsScreen
import com.example.ui.components.SoundProfilesScreen
import com.example.ui.components.VoiceScreen
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BoostScreen(
  uiState: BoostUiState,
  onSelectTab: (BoostTab) -> Unit,
  onSelectThemeMode: (ThemeMode) -> Unit,
  onSelectAccentTheme: (AccentTheme) -> Unit,
  onToggleMaster: (Boolean) -> Unit,
  onBoostChange: (Int) -> Unit,
  onSelectCuratedProfile: (CuratedProfile) -> Unit,
  onSelectCustomPreset: (CustomUserPreset) -> Unit,
  onSaveCustomPreset: (String) -> Unit,
  onDeleteCustomPreset: (String) -> Unit,
  onSelectEqMode: (EqMode) -> Unit,
  onToggleEqEnabled: (Boolean) -> Unit,
  onBandChange: (Int, Float) -> Unit,
  onToggleAutoPreAmp: (Boolean) -> Unit,
  onSelectTargetTuning: (HeadphoneTargetTuning) -> Unit,
  onToggleVoiceEnhancement: (Boolean) -> Unit,
  onVoiceClarityChange: (Int) -> Unit,
  onVoiceNoiseReductionChange: (Int) -> Unit,
  onVoicePresenceChange: (Int) -> Unit,
  onBassLevelChange: (Int) -> Unit,
  onSubBassChange: (Float) -> Unit,
  onPunchChange: (Float) -> Unit,
  onWarmthChange: (Float) -> Unit,
  onToggleDeepBassMode: (Boolean) -> Unit,
  onSelectMbcPreset: (MbcDynamicsPreset) -> Unit,
  onBalanceChange: (Float) -> Unit,
  onToggleIsoLoudness: (Boolean) -> Unit,
  onSelectSafeCeiling: (Int) -> Unit,
  onStartSleepTimer: (Int) -> Unit,
  onResetFlat: () -> Unit,
  onResetEngine: () -> Unit,
  onRefreshRoute: () -> Unit,
  onNotificationPermissionResult: (Boolean) -> Unit,
  onDismissNotificationBanner: () -> Unit,
  onClearToast: () -> Unit,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showDevicesSheet by remember { mutableStateOf(false) }

  val notificationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      onNotificationPermissionResult(granted)
    }

  LaunchedEffect(uiState.statusToastMessage) {
    val msg = uiState.statusToastMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      onClearToast()
    }
  }

  BackHandler(enabled = uiState.selectedTab != BoostTab.BOOST) {
    if (uiState.selectedTab == BoostTab.PROFILES) {
      onSelectTab(BoostTab.EQUALIZER)
    } else {
      onSelectTab(BoostTab.BOOST)
    }
  }

  fun openBatterySettings() {
    val intent =
      Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    val fallbackIntent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    runCatching { context.startActivity(intent) }
      .onFailure { runCatching { context.startActivity(fallbackIntent) } }
  }

  fun openMusicPlayer() {
    val musicIntent =
      Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
      }
    val soundSettingsFallback =
      Intent(Settings.ACTION_SOUND_SETTINGS).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
    runCatching { context.startActivity(musicIntent) }
      .onFailure { runCatching { context.startActivity(soundSettingsFallback) } }
  }

  AtmosphericSilkBackground(themeMode = uiState.themeMode) {
    val palette = LocalGlassPalette.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val isWideLayout = maxWidth >= 820.dp

      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          if (!isWideLayout) {
            FloatingGlassBottomNav(
              selectedTab = uiState.selectedTab,
              onSelectTab = { tab ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectTab(tab)
              },
            )
          }
        },
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          if (isWideLayout) {
            NavigationRail(
              containerColor =
                if (palette.isDark) Color(0x880B1322) else Color(0xCCFFFFFF),
              modifier = Modifier.fillMaxHeight(),
            ) {
              Spacer(modifier = Modifier.height(12.dp))
              val railItems =
                listOf(
                  Triple(BoostTab.BOOST, "Home", Icons.Rounded.Speaker),
                  Triple(BoostTab.EQUALIZER, "EQ", Icons.Rounded.Equalizer),
                  Triple(BoostTab.VOICE, "Voice", Icons.Rounded.Mic),
                  Triple(BoostTab.BASS, "Bass", Icons.Rounded.Headphones),
                  Triple(BoostTab.STUDIO, "More", Icons.Outlined.Settings),
                )
              railItems.forEach { (tab, label, icon) ->
                NavigationRailItem(
                  selected = uiState.selectedTab == tab,
                  onClick = { onSelectTab(tab) },
                  icon = { Icon(icon, contentDescription = label) },
                  label = { Text(label) },
                )
              }
            }
          }

          Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
          ) {
            Box(modifier = Modifier.fillMaxSize().widthIn(max = 620.dp)) {
              AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = {
                  fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                },
                label = "clearboost_screen_transition",
              ) { tab ->
                when (tab) {
                  BoostTab.BOOST ->
                    HomeControlScreen(
                      uiState = uiState,
                      onOpenSettings = { onSelectTab(BoostTab.STUDIO) },
                      onOpenDevicesSheet = {
                        onRefreshRoute()
                        showDevicesSheet = true
                      },
                      onBoostChange = onBoostChange,
                      onToggleMaster = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleMaster(!uiState.isMasterEnabled)
                      },
                      onNavigateEqualizer = { onSelectTab(BoostTab.EQUALIZER) },
                      onNavigateVoice = { onSelectTab(BoostTab.VOICE) },
                      onNavigateBass = { onSelectTab(BoostTab.BASS) },
                      onOpenMediaPlayer = { openMusicPlayer() },
                      onRequestNotificationPermission = {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                      },
                      onDismissNotificationBanner = onDismissNotificationBanner,
                    )

                  BoostTab.EQUALIZER ->
                    EqualizerScreen(
                      profile = uiState.profile,
                      customPresets = uiState.customPresets,
                      mediaVolumeRatio = uiState.mediaVolumeRatio,
                      isMasterEnabled = uiState.isMasterEnabled,
                      onBackClick = { onSelectTab(BoostTab.BOOST) },
                      onToggleEqEnabled = onToggleEqEnabled,
                      onSelectEqMode = onSelectEqMode,
                      onOpenPresetsScreen = { onSelectTab(BoostTab.PROFILES) },
                      onBandChange = onBandChange,
                      onResetFlat = onResetFlat,
                      onSaveCustomPreset = onSaveCustomPreset,
                    )

                  BoostTab.VOICE ->
                    VoiceScreen(
                      profile = uiState.profile,
                      isMasterEnabled = uiState.isMasterEnabled,
                      onBackClick = { onSelectTab(BoostTab.BOOST) },
                      onToggleVoiceEnhancement = onToggleVoiceEnhancement,
                      onVoiceClarityChange = onVoiceClarityChange,
                      onNoiseReductionChange = onVoiceNoiseReductionChange,
                      onVocalPresenceChange = onVoicePresenceChange,
                    )

                  BoostTab.BASS ->
                    BassStudioScreen(
                      profile = uiState.profile,
                      isMasterEnabled = uiState.isMasterEnabled,
                      onBackClick = { onSelectTab(BoostTab.BOOST) },
                      onBassLevelChange = onBassLevelChange,
                      onSubBassChange = onSubBassChange,
                      onPunchChange = onPunchChange,
                      onWarmthChange = onWarmthChange,
                      onToggleDeepBassMode = onToggleDeepBassMode,
                    )

                  BoostTab.PROFILES ->
                    SoundProfilesScreen(
                      profile = uiState.profile,
                      customPresets = uiState.customPresets,
                      onBackClick = { onSelectTab(BoostTab.EQUALIZER) },
                      onSelectCuratedProfile = onSelectCuratedProfile,
                      onSelectCustomPreset = onSelectCustomPreset,
                      onSaveCustomPreset = onSaveCustomPreset,
                      onDeleteCustomPreset = onDeleteCustomPreset,
                    )

                  BoostTab.STUDIO ->
                    SettingsScreen(
                      uiState = uiState,
                      onSelectThemeMode = onSelectThemeMode,
                      onSelectAccentTheme = onSelectAccentTheme,
                      onSelectMbcPreset = onSelectMbcPreset,
                      onSelectTargetTuning = onSelectTargetTuning,
                      onToggleAutoPreAmp = onToggleAutoPreAmp,
                      onBalanceChange = onBalanceChange,
                      onToggleIsoLoudness = onToggleIsoLoudness,
                      onSelectSafeCeiling = onSelectSafeCeiling,
                      onStartSleepTimer = onStartSleepTimer,
                      onResetEngine = onResetEngine,
                      onOpenBatterySettings = { openBatterySettings() },
                    )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showDevicesSheet) {
    val routeName =
      when (uiState.routeState.route) {
        OutputRoute.SPEAKER -> stringResource(R.string.route_speaker)
        OutputRoute.WIRED ->
          uiState.routeState.deviceName ?: stringResource(R.string.route_wired)
        OutputRoute.BLUETOOTH ->
          uiState.routeState.deviceName ?: stringResource(R.string.route_bluetooth)
      }
    ModalBottomSheet(onDismissRequest = { showDevicesSheet = false }) {
      Column(
        modifier =
          Modifier.fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text("Audio Output Device", style = MaterialTheme.typography.titleLarge)
        Text(
          text = "Active Route: $routeName",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text =
            "ClearBoost maintains separate EQ, Boost, Voice, and Bass profiles for Phone Speaker, Wired Headphones, and Bluetooth Audio so Bluetooth earbuds never receive a speaker profile.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (uiState.routeState.isBluetoothAbsoluteVolumeNote) {
          Text(
            text = stringResource(R.string.bluetooth_absolute_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
        Text(
          text =
            String.format(
              Locale.US,
              "Boost Gain: +%1$.1f dB · Limiter: %2$.1f dB ceiling",
              uiState.profile.boostDb,
              uiState.dspStatus.limiterCeilingDb,
            ),
          style = MaterialTheme.typography.bodySmall,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          TextButton(
            onClick = {
              onRefreshRoute()
              showDevicesSheet = false
            },
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Refresh Route")
          }
          TextButton(
            onClick = {
              onResetEngine()
              showDevicesSheet = false
            },
          ) {
            Text("Reset Audio Engine")
          }
        }
        Spacer(modifier = Modifier.height(10.dp))
      }
    }
  }
}

@Composable
private fun HomeControlScreen(
  uiState: BoostUiState,
  onOpenSettings: () -> Unit,
  onOpenDevicesSheet: () -> Unit,
  onBoostChange: (Int) -> Unit,
  onToggleMaster: () -> Unit,
  onNavigateEqualizer: () -> Unit,
  onNavigateVoice: () -> Unit,
  onNavigateBass: () -> Unit,
  onOpenMediaPlayer: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onDismissNotificationBanner: () -> Unit,
) {
  val palette = LocalGlassPalette.current
  val routePillLabel =
    when (uiState.routeState.route) {
      OutputRoute.SPEAKER -> "Sound Studio"
      OutputRoute.WIRED -> uiState.routeState.deviceName ?: "Wired Studio"
      OutputRoute.BLUETOOTH -> uiState.routeState.deviceName ?: "Bluetooth Audio"
    }
  val routePillIcon =
    when (uiState.routeState.route) {
      OutputRoute.BLUETOOTH -> Icons.Rounded.BluetoothAudio
      OutputRoute.WIRED -> Icons.Rounded.Headphones
      OutputRoute.SPEAKER -> Icons.Rounded.Speaker
    }

  Column(
    modifier =
      Modifier.fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Spacer(modifier = Modifier.height(6.dp))

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "CLEARBOOST",
          fontSize = 23.sp,
          fontWeight = FontWeight.SemiBold,
          letterSpacing = 0.6.sp,
          color = palette.textPrimary,
        )
        Text(
          text = stringResource(R.string.brand_subtitle),
          fontSize = 12.sp,
          color = palette.textSecondary,
        )
      }
      IconButton(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("home_settings_gear"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Settings,
          contentDescription = "Settings",
          tint = palette.iconTint,
        )
      }
    }

    Spacer(modifier = Modifier.height(6.dp))

    Box(
      modifier =
        Modifier.minimumInteractiveComponentSize()
          .height(48.dp)
          .clip(RoundedCornerShape(999.dp))
          .clickable(onClick = onOpenDevicesSheet)
          .testTag("output_route_pill"),
      contentAlignment = Alignment.Center,
    ) {
      GlassCard(
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.widthIn(min = 148.dp).height(32.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = routePillIcon,
            contentDescription = null,
            tint = palette.iconTint,
            modifier = Modifier.size(15.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = routePillLabel,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(8.dp))

    HeroGlassDial(
      percent = uiState.profile.clampedBoostPercent,
      subtitleLabel = stringResource(R.string.hero_sound_boost),
      isActive = uiState.isMasterEnabled,
      maxCeilingPercent = uiState.profile.maxSafeBoostPercent,
      onPercentChange = onBoostChange,
      dialDiameter = 218.dp,
      showDockedPowerButton = true,
      isPowerOn = uiState.isMasterEnabled,
      onPowerToggle = onToggleMaster,
    )

    Spacer(modifier = Modifier.height(14.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      HomeQuickTile(
        icon = Icons.Rounded.Equalizer,
        label = stringResource(R.string.screen_equalizer),
        onClick = onNavigateEqualizer,
        tag = "home_tile_equalizer",
        modifier = Modifier.weight(1f),
      )
      HomeQuickTile(
        icon = Icons.Rounded.Mic,
        label = stringResource(R.string.screen_voice),
        onClick = onNavigateVoice,
        tag = "home_tile_voice",
        modifier = Modifier.weight(1f),
      )
      HomeQuickTile(
        icon = Icons.Rounded.GraphicEq,
        label = stringResource(R.string.nav_bass),
        onClick = onNavigateBass,
        tag = "home_tile_bass",
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(12.dp))

    GlassCard(
      shape = RoundedCornerShape(18.dp),
      onClick = onOpenMediaPlayer,
      modifier = Modifier.fillMaxWidth().height(68.dp).testTag("home_media_card"),
    ) {
      Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Canvas(
          modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)),
        ) {
          drawRect(
            brush =
              Brush.linearGradient(
                listOf(Color(0xFF1A2948), Color(0xFF422C1D), Color(0xFF0E1626)),
              )
          )
          drawCircle(
            color = Color(0x88E5A96D),
            radius = size.minDimension * 0.34f,
            center = Offset(size.width * 0.62f, size.height * 0.38f),
          )
          val silhouette =
            Path().apply {
              moveTo(size.width * 0.25f, size.height)
              quadraticTo(
                size.width * 0.50f,
                size.height * 0.28f,
                size.width * 0.78f,
                size.height,
              )
              close()
            }
          drawPath(silhouette, color = Color(0xFF0B111E))
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (uiState.isMusicActive) "Active Audio Stream"
              else "Feel the Music",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
          )
          Text(
            text =
              if (uiState.isMusicActive) "$routePillLabel · Tap for player"
              else "Android Audio Engine · Tap for music",
            fontSize = 12.sp,
            color = palette.textSecondary,
            maxLines = 1,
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

    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !uiState.isNotificationPermissionGranted &&
        !uiState.isNotificationBannerDismissed
    ) {
      Spacer(modifier = Modifier.height(10.dp))
      GlassCard(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint = palette.glowingIconTint,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Allow notification for shade controls",
            fontSize = 12.sp,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f),
          )
          TextButton(onClick = onRequestNotificationPermission) { Text("Allow") }
          TextButton(onClick = onDismissNotificationBanner) { Text("Hide") }
        }
      }
    }

    Spacer(modifier = Modifier.height(12.dp))
  }
}

@Composable
private fun HomeQuickTile(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  tag: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalGlassPalette.current
  GlassCard(
    shape = RoundedCornerShape(20.dp),
    onClick = onClick,
    modifier = modifier.height(92.dp).testTag(tag),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = palette.iconTint,
        modifier = Modifier.size(25.dp),
      )
      Spacer(modifier = Modifier.height(7.dp))
      Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = palette.textPrimary,
      )
    }
  }
}
