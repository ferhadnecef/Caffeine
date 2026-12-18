package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CaffeineDuration
import com.example.model.CaffeineState
import com.example.model.DeviceTelemetry
import com.example.model.formatRemainingTime
import com.example.model.formatSystemTimeout
import com.example.ui.theme.NothingRed

@Composable
fun CaffeineHomeScreen(
  state: CaffeineState,
  telemetry: DeviceTelemetry,
  isWideLayout: Boolean,
  onToggleCaffeine: () -> Unit,
  onSelectDuration: (CaffeineDuration) -> Unit,
  onIncreaseDuration: () -> Unit,
  onDecreaseDuration: () -> Unit,
  onExtendFiveMinutes: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = if (isWideLayout) 760.dp else 560.dp).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Header
      TopTelemetryHeader(
        state = state,
        onToggleCaffeine = onToggleCaffeine,
      )

      Spacer(modifier = Modifier.height(20.dp))

      ReadoutAndActions(
        state = state,
        onToggleCaffeine = onToggleCaffeine,
        onSelectDuration = onSelectDuration,
        onExtendFiveMinutes = onExtendFiveMinutes,
      )
    }
  }
}

@Composable
private fun TopTelemetryHeader(
  state: CaffeineState,
  onToggleCaffeine: () -> Unit,
) {
  val isActive = state.isActive
  val haptic = LocalHapticFeedback.current

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(if (isActive) NothingRed else MaterialTheme.colorScheme.outline)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = stringResource(R.string.widget_title),
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    Surface(
      shape = CircleShape,
      color = if (isActive) NothingRed.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
      border =
        BorderStroke(
          width = 1.dp,
          color = if (isActive) NothingRed.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline,
        ),
      modifier =
        Modifier
          .height(48.dp)
          .minimumInteractiveComponentSize()
          .clip(CircleShape)
          .clickable {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggleCaffeine()
          }
          .testTag("status_button"),
    ) {
      Box(
        modifier = Modifier.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = stringResource(if (isActive) R.string.status_awake else R.string.status_standby),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = if (isActive) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun ReadoutAndActions(
  state: CaffeineState,
  onToggleCaffeine: () -> Unit,
  onSelectDuration: (CaffeineDuration) -> Unit,
  onExtendFiveMinutes: () -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val displayReadout =
    if (state.isActive) {
      if (state.activeDuration == CaffeineDuration.INFINITE) "∞"
      else formatRemainingTime(state.remainingMs)
    } else {
      if (state.selectedDuration == CaffeineDuration.INFINITE) "∞"
      else formatRemainingTime(state.selectedDuration.durationMillis)
    }

  val activeDuration = state.activeDuration
  val activeDurationLabel =
    if (activeDuration != null) stringResource(activeDuration.labelRes).uppercase() else ""
  val selectedDurationLabel = stringResource(state.selectedDuration.labelRes).uppercase()
  val subtitleText =
    when {
      state.isActive && activeDuration == CaffeineDuration.INFINITE ->
        stringResource(R.string.home_subtitle_infinite)
      state.isActive ->
        stringResource(R.string.home_subtitle_active, activeDurationLabel)
      else ->
        stringResource(R.string.home_subtitle_ready, selectedDurationLabel)
    }

  val readoutColor =
    if (state.isActive) MaterialTheme.colorScheme.onBackground
    else MaterialTheme.colorScheme.onSurfaceVariant

  val colonId = "double_dot_colon"
  val annotatedReadout =
    remember(displayReadout) {
      buildAnnotatedString {
        displayReadout.forEach { ch ->
          if (ch == ':') {
            appendInlineContent(colonId, ":")
          } else {
            append(ch)
          }
        }
      }
    }
  val inlineContent =
    remember(readoutColor) {
      mapOf(
        colonId to
          InlineTextContent(
            Placeholder(
              width = 18.sp,
              height = 44.sp,
              placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
            )
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val dotRadius = (size.minDimension * 0.20f).coerceAtLeast(3f)
              val cx = size.width / 2f
              drawCircle(
                color = readoutColor,
                radius = dotRadius,
                center = Offset(cx, size.height * 0.34f),
              )
              drawCircle(
                color = readoutColor,
                radius = dotRadius,
                center = Offset(cx, size.height * 0.68f),
              )
            }
          }
      )
    }

  Text(
    text = annotatedReadout,
    inlineContent = inlineContent,
    style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp),
    color = readoutColor,
    textAlign = TextAlign.Center,
    modifier = Modifier.testTag("countdown_readout"),
  )

  Spacer(modifier = Modifier.height(4.dp))

  Text(
    text = subtitleText,
    style = MaterialTheme.typography.labelMedium,
    color = if (state.isActive) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )

  Spacer(modifier = Modifier.height(20.dp))

  // 5 Duration Presets Row: 15m, 30m, 45m, 1h, ∞
  PresetSelectorRow(
    state = state,
    onSelectDuration = onSelectDuration,
  )

  Spacer(modifier = Modifier.height(16.dp))

  // Primary Action Row (Toggle + optional +5m extend)
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Button(
      onClick = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        onToggleCaffeine()
      },
      modifier =
        Modifier
          .weight(1f)
          .height(54.dp)
          .testTag("primary_toggle_button"),
      shape = CircleShape,
      colors =
        ButtonDefaults.buttonColors(
          containerColor = if (state.isActive) NothingRed else MaterialTheme.colorScheme.primary,
          contentColor = if (state.isActive) Color.White else MaterialTheme.colorScheme.onPrimary,
        ),
      contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.PowerSettingsNew,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text =
          if (state.isActive) {
            stringResource(R.string.action_stop_caffeine)
          } else {
            stringResource(
              R.string.action_start_caffeine,
              stringResource(state.selectedDuration.shortLabelRes).uppercase(),
            )
          },
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    AnimatedVisibility(
      visible = state.isActive && state.activeDuration != CaffeineDuration.INFINITE,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      OutlinedButton(
        onClick = {
          haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onExtendFiveMinutes()
        },
        modifier = Modifier.height(54.dp).testTag("extend_five_min_button"),
        shape = CircleShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(horizontal = 16.dp),
      ) {
        Icon(
          imageVector = Icons.Outlined.Add,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = stringResource(R.string.action_extend_5m),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun PresetSelectorRow(
  state: CaffeineState,
  onSelectDuration: (CaffeineDuration) -> Unit,
) {
  val haptic = LocalHapticFeedback.current

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = stringResource(R.string.duration_presets_title),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CaffeineDuration.entries.forEach { preset ->
          val isCurrentActive = state.isActive && state.activeDuration == preset
          val isSelectedStandby = !state.isActive && state.selectedDuration == preset
          val isHighlighted = isCurrentActive || isSelectedStandby

          val containerColor =
            when {
              isCurrentActive && preset == CaffeineDuration.INFINITE -> NothingRed
              isCurrentActive -> MaterialTheme.colorScheme.primary
              isSelectedStandby -> MaterialTheme.colorScheme.surfaceVariant
              else -> Color.Transparent
            }

          val textColor =
            when {
              isCurrentActive && preset == CaffeineDuration.INFINITE -> Color.White
              isCurrentActive -> MaterialTheme.colorScheme.onPrimary
              isSelectedStandby -> MaterialTheme.colorScheme.onSurface
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }

          val borderColor =
            when {
              isCurrentActive -> Color.Transparent
              isSelectedStandby -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
              else -> MaterialTheme.colorScheme.outline
            }

          Box(
            modifier =
              Modifier
                .weight(1f)
                .minimumInteractiveComponentSize()
                .height(48.dp)
                .clip(CircleShape)
                .background(containerColor)
                .border(1.dp, borderColor, CircleShape)
                .clickable {
                  haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectDuration(preset)
                }
                .testTag("preset_${preset.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = stringResource(preset.shortLabelRes),
              style =
                if (preset == CaffeineDuration.INFINITE) {
                  MaterialTheme.typography.titleLarge
                } else {
                  MaterialTheme.typography.labelLarge
                },
              fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
              color = textColor,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TelemetryRow(
  state: CaffeineState,
  telemetry: DeviceTelemetry,
) {
  val context = LocalContext.current
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    TelemetryCard(
      modifier = Modifier.weight(1f),
      icon = if (telemetry.isCharging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
      label = stringResource(R.string.telemetry_battery),
      value = "${telemetry.batteryPercent}%",
      subValue =
        if (telemetry.isCharging) {
          stringResource(R.string.telemetry_battery_charging)
        } else if (state.lowBatteryGuardPercent > 0) {
          stringResource(R.string.telemetry_battery_guard, state.lowBatteryGuardPercent)
        } else {
          stringResource(R.string.telemetry_battery_guard_off)
        },
      highlightRed = !telemetry.isCharging && telemetry.batteryPercent <= 20,
    )

    TelemetryCard(
      modifier = Modifier.weight(1f),
      icon = Icons.Outlined.Timer,
      label = stringResource(R.string.telemetry_sys_timeout),
      value = formatSystemTimeout(context, telemetry.systemTimeoutSeconds),
      subValue =
        stringResource(
          if (state.isActive) R.string.telemetry_sys_overridden
          else R.string.telemetry_sys_default
        ),
      highlightRed = state.isActive,
    )

    TelemetryCard(
      modifier = Modifier.weight(1f),
      icon = Icons.Outlined.Bolt,
      label = stringResource(R.string.telemetry_sessions),
      value = state.totalSessionsCompleted.toString(),
      subValue =
        stringResource(
          if (state.autoStopOnScreenOff) R.string.telemetry_sessions_lock_stop
          else R.string.telemetry_sessions_manual
        ),
      highlightRed = false,
    )
  }
}

@Composable
private fun TelemetryCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  value: String,
  subValue: String,
  highlightRed: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = if (highlightRed) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(15.dp),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subValue,
        style = MaterialTheme.typography.labelSmall,
        color = if (highlightRed) NothingRed else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
