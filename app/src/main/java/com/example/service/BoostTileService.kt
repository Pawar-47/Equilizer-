package com.example.service

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.ClearBoostApp
import com.example.R
import com.example.data.EqPreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class BoostTileService : TileService() {

  private var tileScope: CoroutineScope? = null

  private val controller: AudioEngineController?
    get() = (application as? ClearBoostApp)?.container?.engineController

  override fun onStartListening() {
    super.onStartListening()
    tileScope?.cancel()
    tileScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val ctrl = controller
    if (ctrl == null) {
      updateTileState(isMasterEnabled = false, boostPercent = 0, preset = EqPreset.FLAT)
      return
    }

    tileScope?.launch {
      ctrl.snapshot.collect { snap ->
        updateTileState(
          isMasterEnabled = snap.isMasterEnabled,
          boostPercent = snap.profile.boostPercent,
          preset = snap.profile.preset,
        )
      }
    }
  }

  override fun onStopListening() {
    tileScope?.cancel()
    tileScope = null
    super.onStopListening()
  }

  override fun onClick() {
    super.onClick()
    val ctrl = controller ?: return
    val scope = tileScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    scope.launch {
      val nextEnabled = ctrl.toggleMasterFromTile()
      val currentSnap = ctrl.snapshot.value
      updateTileState(
        isMasterEnabled = nextEnabled,
        boostPercent = currentSnap.profile.boostPercent,
        preset = currentSnap.profile.preset,
      )
    }
  }

  private fun updateTileState(
    isMasterEnabled: Boolean,
    boostPercent: Int,
    preset: EqPreset,
  ) {
    val tile = qsTile ?: return
    tile.label = getString(R.string.tile_label)
    tile.state = if (isMasterEnabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val presetText =
        when (preset) {
          EqPreset.FLAT -> getString(R.string.preset_flat)
          EqPreset.CLEAR_VOICE -> getString(R.string.preset_clear_voice)
          EqPreset.MOVIES -> getString(R.string.preset_movies)
          EqPreset.DEEP_BASS -> getString(R.string.preset_deep_bass)
          EqPreset.CUSTOM -> getString(R.string.preset_custom)
        }
      tile.subtitle =
        if (isMasterEnabled) {
          getString(R.string.tile_subtitle_on, boostPercent, presetText)
        } else {
          getString(R.string.tile_subtitle_off)
        }
    }

    tile.updateTile()
  }
}
