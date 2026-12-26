package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.ClearBoostApp
import com.example.MainActivity
import com.example.R
import com.example.data.EqPreset
import com.example.data.OutputRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

class AudioEngineService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var observerJob: Job? = null

  private val controller: AudioEngineController
    get() = (application as ClearBoostApp).container.engineController

  override fun onCreate() {
    super.onCreate()
    isRunning = true
    ensureNotificationChannel()
    observeSnapshotUpdates()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val action = intent?.action ?: ACTION_SYNC
    val snapshot = controller.snapshot.value

    startForegroundWithNotification(buildNotification(snapshot))

    when (action) {
      ACTION_TURN_OFF -> {
        serviceScope.launch {
          controller.turnOffMaster()
          stopCleanly()
        }
      }
      ACTION_STOP -> {
        stopCleanly()
      }
      ACTION_RESET_DSP -> {
        controller.resetDspEngine()
        if (!controller.snapshot.value.shouldRunService) {
          stopCleanly()
        } else {
          updateNotification(controller.snapshot.value)
        }
      }
      ACTION_SYNC -> {
        if (!snapshot.shouldRunService) {
          stopCleanly()
        } else {
          controller.dspEngine.apply(
            enabled = snapshot.isMasterEnabled,
            profile = snapshot.profile,
            mediaVolumeRatio = snapshot.mediaVolumeRatio,
            isAbBypass = snapshot.isAbBypassActive,
          )
        }
      }
    }

    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onDestroy() {
    isRunning = false
    observerJob?.cancel()
    serviceScope.cancel()
    if (!controller.snapshot.value.shouldRunService) {
      controller.dspEngine.release()
    }
    super.onDestroy()
  }

  private fun observeSnapshotUpdates() {
    observerJob?.cancel()
    observerJob =
      serviceScope.launch {
        controller.snapshot.collect { snapshot ->
          if (!snapshot.shouldRunService) {
            stopCleanly()
          } else {
            updateNotification(snapshot)
          }
        }
      }
  }

  private fun stopCleanly() {
    isRunning = false
    controller.dspEngine.release()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun startForegroundWithNotification(notification: Notification) {
    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
  }

  private fun updateNotification(snapshot: ActiveAudioSnapshot) {
    val manager = getSystemService(NotificationManager::class.java) ?: return
    manager.notify(NOTIFICATION_ID, buildNotification(snapshot))
  }

  private fun buildNotification(snapshot: ActiveAudioSnapshot): Notification {
    val openAppIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openAppPendingIntent =
      PendingIntent.getActivity(
        this,
        REQ_OPEN_APP,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val turnOffIntent =
      Intent(this, AudioEngineService::class.java).apply { action = ACTION_TURN_OFF }
    val turnOffPendingIntent =
      PendingIntent.getService(
        this,
        REQ_TURN_OFF,
        turnOffIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val resetIntent =
      Intent(this, AudioEngineService::class.java).apply { action = ACTION_RESET_DSP }
    val resetPendingIntent =
      PendingIntent.getService(
        this,
        REQ_RESET_DSP,
        resetIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val routeLabel =
      when (snapshot.routeState.route) {
        OutputRoute.SPEAKER -> getString(R.string.route_speaker)
        OutputRoute.WIRED ->
          snapshot.routeState.deviceName ?: getString(R.string.route_wired)
        OutputRoute.BLUETOOTH ->
          snapshot.routeState.deviceName ?: getString(R.string.route_bluetooth)
      }

    val presetLabel =
      when (snapshot.profile.preset) {
        EqPreset.FLAT -> getString(R.string.preset_flat)
        EqPreset.CLEAR_VOICE -> getString(R.string.preset_clear_voice)
        EqPreset.MOVIES -> getString(R.string.preset_movies)
        EqPreset.DEEP_BASS -> getString(R.string.preset_deep_bass)
        EqPreset.CUSTOM -> getString(R.string.preset_custom)
      }

    val title =
      if (snapshot.isAbBypassActive) {
        getString(R.string.limiter_bypass_ab_title)
      } else {
        getString(
          R.string.notification_title_active,
          snapshot.profile.boostDb,
          snapshot.profile.clampedBoostPercent,
        )
      }

    val baseContent = getString(R.string.notification_text_active, presetLabel, routeLabel)
    val content =
      snapshot.sleepTimerRemainingSec?.let { secs ->
        val mins = secs / 60
        val rem = secs % 60
        val timerStr = String.format(Locale.US, "%d:%02d", mins, rem)
        getString(R.string.notification_text_timer, routeLabel, timerStr)
      } ?: baseContent

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_tile_boost)
      .setContentTitle(title)
      .setContentText(content)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setContentIntent(openAppPendingIntent)
      .addAction(0, getString(R.string.notification_action_off), turnOffPendingIntent)
      .addAction(0, getString(R.string.notification_action_reset), resetPendingIntent)
      .build()
  }

  private fun ensureNotificationChannel() {
    val manager = getSystemService(NotificationManager::class.java) ?: return
    if (manager.getNotificationChannel(CHANNEL_ID) != null) return

    val channel =
      NotificationChannel(
          CHANNEL_ID,
          getString(R.string.notification_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        )
        .apply {
          description = getString(R.string.notification_channel_desc)
          setShowBadge(false)
          enableVibration(false)
          setSound(null, null)
        }
    manager.createNotificationChannel(channel)
  }

  companion object {
    const val CHANNEL_ID = "clearboost_audio_engine"
    const val NOTIFICATION_ID = 4102

    const val ACTION_SYNC = "com.example.action.SYNC_AUDIO_ENGINE"
    const val ACTION_STOP = "com.example.action.STOP_AUDIO_ENGINE"
    const val ACTION_TURN_OFF = "com.example.action.TURN_OFF_AUDIO_ENGINE"
    const val ACTION_RESET_DSP = "com.example.action.RESET_DSP_ENGINE"

    private const val REQ_OPEN_APP = 100
    private const val REQ_TURN_OFF = 101
    private const val REQ_RESET_DSP = 102

    @Volatile var isRunning: Boolean = false
      private set
  }
}
