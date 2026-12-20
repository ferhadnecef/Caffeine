package com.ferhad.caffeine.tile

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.ferhad.caffeine.R
import com.ferhad.caffeine.data.CaffeineRepository
import com.ferhad.caffeine.model.CaffeineDuration
import com.ferhad.caffeine.model.CaffeineState
import com.ferhad.caffeine.model.QuickTileMode
import com.ferhad.caffeine.service.CaffeineService
import com.ferhad.caffeine.ui.util.CaffeineHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class CaffeineTileService : TileService() {

  private var tileScope: CoroutineScope? = null
  private var stateJob: Job? = null

  override fun onStartListening() {
    super.onStartListening()
    isTileListening = true
    val repo = CaffeineRepository.getInstance(applicationContext)
    syncTile(repo.state.value)

    stateJob?.cancel()
    tileScope?.cancel()
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    tileScope = scope
    stateJob =
      scope.launch {
        repo.state.collect { latest -> syncTile(latest) }
      }
  }

  override fun onStopListening() {
    isTileListening = false
    stateJob?.cancel()
    tileScope?.cancel()
    stateJob = null
    tileScope = null
    super.onStopListening()
  }

  override fun onClick() {
    super.onClick()
    val repo = CaffeineRepository.getInstance(applicationContext)
    val state = repo.state.value

    when (state.quickTileMode) {
      QuickTileMode.DIALOG_2X1 -> {
        CaffeineHaptics.performWidgetTapVibration(applicationContext, turningOn = !state.isActive)
        if (isLocked) {
          unlockAndRun { openDurationDialog() }
        } else {
          openDurationDialog()
        }
      }

      QuickTileMode.CYCLE_1X1 -> {
        val updated =
          if (!state.isActive) {
            CaffeineHaptics.performWidgetTapVibration(applicationContext, turningOn = true)
            repo.activate(CaffeineDuration.FIFTEEN_MIN)
          } else {
            val next = state.activeDuration?.nextInCycleOrNull()
            if (next != null) {
              CaffeineHaptics.performWidgetTapVibration(applicationContext, turningOn = true)
              repo.activate(next)
            } else {
              CaffeineHaptics.performWidgetTapVibration(applicationContext, turningOn = false)
              repo.deactivate()
            }
          }
        syncTile(updated)
        CaffeineService.syncToRepositoryState(applicationContext)
      }

      QuickTileMode.TOGGLE -> {
        val turningOn = !state.isActive
        CaffeineHaptics.performWidgetTapVibration(applicationContext, turningOn = turningOn)
        val updated =
          if (state.isActive) {
            repo.deactivate()
          } else {
            repo.activate(state.selectedDuration)
          }
        syncTile(updated)
        CaffeineService.syncToRepositoryState(applicationContext)
      }
    }
  }

  private fun openDurationDialog() {
    try {
      val dialog =
        CaffeineTileDialog.create(
          context = this,
          onStateChanged = { updated -> syncTile(updated) },
        )
      showDialog(dialog)
    } catch (_: Exception) {
      // Fallback: launch transparent dialog activity if showDialog fails on an OEM skin
      TilePreferencesActivity.launch(applicationContext)
    }
  }

  private fun formatRemainingMinutes(state: CaffeineState): String {
    val remMs = state.remainingMs ?: 0L
    val minutes = ((remMs + 59_999L) / 60_000L).coerceAtLeast(1)
    return getString(R.string.tile_remaining_minutes, minutes)
  }

  private fun syncTile(state: CaffeineState) {
    val tile = qsTile ?: return
    val appName = getString(R.string.tile_label)

    val statusText: String
    if (state.isActive) {
      tile.state = Tile.STATE_ACTIVE
      // Оставшееся время — в самой плитке (надпись), меняется раз в минуту.
      if (state.activeDuration == CaffeineDuration.INFINITE) {
        tile.label = "∞"
        statusText = getString(R.string.tile_status_infinite)
      } else {
        val remaining = formatRemainingMinutes(state)
        tile.label = remaining
        statusText = remaining
      }
    } else {
      tile.state = Tile.STATE_INACTIVE
      tile.label = appName
      statusText =
        when (state.quickTileMode) {
          QuickTileMode.DIALOG_2X1 -> getString(R.string.tile_status_off_tap)
          QuickTileMode.CYCLE_1X1 -> getString(R.string.tile_status_off)
          QuickTileMode.TOGGLE ->
            getString(
              R.string.tile_status_off_duration,
              getString(state.selectedDuration.shortLabelRes),
            )
        }
    }

    val subtitle = if (state.isActive) appName else statusText
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      tile.subtitle = subtitle
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      tile.stateDescription = subtitle
    }
    tile.contentDescription = getString(R.string.tile_content_desc, appName, statusText)
    tile.updateTile()
  }

  companion object {
    @Volatile var isTileListening: Boolean = false
      private set
  }
}
