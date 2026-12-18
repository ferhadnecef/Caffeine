package com.example.model

import android.content.Context
import androidx.annotation.StringRes
import com.example.R
enum class CaffeineDuration(
  val id: String,
  @StringRes val labelRes: Int,
  @StringRes val shortLabelRes: Int,
  val durationMillis: Long?,
) {
  FIFTEEN_MIN(
    id = "15m",
    labelRes = R.string.duration_15m_label,
    shortLabelRes = R.string.preset_15m_short,
    durationMillis = 15 * 60 * 1000L,
  ),
  THIRTY_MIN(
    id = "30m",
    labelRes = R.string.duration_30m_label,
    shortLabelRes = R.string.preset_30m_short,
    durationMillis = 30 * 60 * 1000L,
  ),
  FORTY_FIVE_MIN(
    id = "45m",
    labelRes = R.string.duration_45m_label,
    shortLabelRes = R.string.preset_45m_short,
    durationMillis = 45 * 60 * 1000L,
  ),
  ONE_HOUR(
    id = "1h",
    labelRes = R.string.duration_1h_label,
    shortLabelRes = R.string.preset_1h_short,
    durationMillis = 60 * 60 * 1000L,
  ),
  INFINITE(
    id = "inf",
    labelRes = R.string.duration_infinite_label,
    shortLabelRes = R.string.preset_inf_short,
    durationMillis = null,
  );

  fun increaseDuration(): CaffeineDuration =
    when (this) {
      FIFTEEN_MIN -> THIRTY_MIN
      THIRTY_MIN -> FORTY_FIVE_MIN
      FORTY_FIVE_MIN -> ONE_HOUR
      ONE_HOUR -> INFINITE
      INFINITE -> INFINITE
    }

  fun decreaseDuration(): CaffeineDuration =
    when (this) {
      INFINITE -> ONE_HOUR
      ONE_HOUR -> FORTY_FIVE_MIN
      FORTY_FIVE_MIN -> THIRTY_MIN
      THIRTY_MIN -> FIFTEEN_MIN
      FIFTEEN_MIN -> FIFTEEN_MIN
    }

  fun nextInCycleOrNull(): CaffeineDuration? =
    when (this) {
      FIFTEEN_MIN -> THIRTY_MIN
      THIRTY_MIN -> FORTY_FIVE_MIN
      FORTY_FIVE_MIN -> ONE_HOUR
      ONE_HOUR -> INFINITE
      INFINITE -> null
    }

  companion object {
    fun fromId(id: String?): CaffeineDuration =
      entries.firstOrNull { it.id == id } ?: FIFTEEN_MIN
  }
}

enum class QuickTileMode(
  val id: String,
  @StringRes val shortLabelRes: Int,
  @StringRes val descriptionRes: Int,
) {
  TOGGLE(
    id = "toggle",
    shortLabelRes = R.string.quick_tile_mode_toggle_short,
    descriptionRes = R.string.quick_tile_mode_toggle_desc,
  ),
  CYCLE_1X1(
    id = "cycle_1x1",
    shortLabelRes = R.string.quick_tile_mode_cycle_short,
    descriptionRes = R.string.quick_tile_mode_cycle_desc,
  ),
  DIALOG_2X1(
    id = "dialog_2x1",
    shortLabelRes = R.string.quick_tile_mode_dialog_short,
    descriptionRes = R.string.quick_tile_mode_dialog_desc,
  );

  companion object {
    fun fromId(id: String?): QuickTileMode =
      entries.firstOrNull { it.id == id } ?: TOGGLE
  }
}

enum class ThemeMode {
  DARK,
  LIGHT,
  SYSTEM,
}

data class CaffeineState(
  val isActive: Boolean = false,
  val selectedDuration: CaffeineDuration = CaffeineDuration.FIFTEEN_MIN,
  val activeDuration: CaffeineDuration? = null,
  val endTimeElapsedMs: Long? = null,
  val totalSessionDurationMs: Long? = null,
  val remainingMs: Long? = null,
  val autoStopOnScreenOff: Boolean = true,
  val lowBatteryGuardPercent: Int = 15,
  val themeMode: ThemeMode = ThemeMode.DARK,
  val quickTileMode: QuickTileMode = QuickTileMode.TOGGLE,
  val totalSessionsCompleted: Int = 0,
  val capsuleEnabled: Boolean = true,
) {
  val progressFraction: Float
    get() {
      if (!isActive) return 0f
      val total = totalSessionDurationMs ?: return 1f
      val remaining = remainingMs ?: return 0f
      if (total <= 0L) return 0f
      return (remaining.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }
}

data class DeviceTelemetry(
  val batteryPercent: Int = 100,
  val isCharging: Boolean = false,
  val systemTimeoutSeconds: Int = 30,
  val deviceLabel: String = "Nothing Phone (3)",
  val isNothingDevice: Boolean = false,
)

fun formatRemainingTime(millis: Long?): String {
  if (millis == null) return "∞"
  val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
  val hours = totalSeconds / 3600L
  val minutes = (totalSeconds % 3600L) / 60L
  val seconds = totalSeconds % 60L
  return if (hours > 0L) {
    String.format("%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format("%02d:%02d", minutes, seconds)
  }
}

fun formatSystemTimeout(context: Context, seconds: Int): String {
  if (seconds <= 0) return context.getString(R.string.timeout_unknown)
  return if (seconds >= 60) {
    val mins = seconds / 60
    val rem = seconds % 60
    if (rem == 0) {
      context.getString(R.string.timeout_minutes, mins)
    } else {
      context.getString(R.string.timeout_minutes_seconds, mins, rem)
    }
  } else {
    context.getString(R.string.timeout_seconds, seconds)
  }
}
