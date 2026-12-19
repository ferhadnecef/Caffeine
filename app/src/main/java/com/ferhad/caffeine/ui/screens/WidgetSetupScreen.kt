package com.ferhad.caffeine.ui.screens

import android.app.PendingIntent
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ferhad.caffeine.R
import com.ferhad.caffeine.model.CaffeineDuration
import com.ferhad.caffeine.model.CaffeineState
import com.ferhad.caffeine.model.QuickTileMode
import com.ferhad.caffeine.model.formatRemainingTime
import com.ferhad.caffeine.tile.CaffeineTileService
import com.ferhad.caffeine.ui.components.CoffeeCupFillIcon
import com.ferhad.caffeine.ui.theme.NothingBorderDark
import com.ferhad.caffeine.ui.theme.NothingBorderLight
import com.ferhad.caffeine.ui.theme.NothingCharcoal
import com.ferhad.caffeine.ui.theme.NothingPaperCard
import com.ferhad.caffeine.ui.theme.MagicBlue
import com.ferhad.caffeine.ui.util.CaffeineHaptics
import com.ferhad.caffeine.widget.CaffeineWidgetProvider
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun WidgetSetupScreen(
  state: CaffeineState,
  activeWidgetCount: Int,
  hasNotificationPermission: Boolean,
  onIncreaseDuration: () -> Unit,
  onDecreaseDuration: () -> Unit,
  onToggleCaffeine: () -> Unit,
  onToggleAutoStopScreenOff: (Boolean) -> Unit,
  onSelectLowBatteryGuard: (Int) -> Unit,
  onSelectQuickTileMode: (QuickTileMode) -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onRefreshWidgets: () -> Unit,
  onOpenLicenses: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scrollState = rememberScrollState()
  var pinFeedback by remember { mutableStateOf<String?>(null) }
  var tileFeedback by remember { mutableStateOf<String?>(null) }
  var showHelpDialog by rememberSaveable { mutableStateOf(false) }

  if (showHelpDialog) {
    CaffeineHelpDialog(onDismiss = { showHelpDialog = false })
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 12.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.tab_widget),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.widget_header_subtitle),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        IconButton(
          onClick = { showHelpDialog = true },
          modifier =
            Modifier
              .minimumInteractiveComponentSize()
              .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
              .testTag("help_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.HelpOutline,
            contentDescription = stringResource(R.string.help_title),
            tint = MaterialTheme.colorScheme.onSurface,
          )
        }
      }

      // Live Interactive 2x2 Home Screen Widget Preview
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.Widgets,
              contentDescription = null,
              tint = MagicBlue,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.widget_preview_title),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.weight(1f),
              maxLines = 1,
            )
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.surfaceVariant,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
              Text(
                text =
                  if (activeWidgetCount > 0) {
                    stringResource(R.string.widget_pinned_count, activeWidgetCount)
                  } else {
                    stringResource(R.string.widget_badge_2x2)
                  },
                style = MaterialTheme.typography.labelSmall,
                color = if (activeWidgetCount > 0) MagicBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                maxLines = 1,
              )
            }
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = stringResource(R.string.widget_preview_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(14.dp))

          Button(
            onClick = {
              pinFeedback = tryPinWidgetToHome(context)
              onRefreshWidgets()
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pin_widget_button"),
            shape = CircleShape,
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Icon(
              imageVector = Icons.Outlined.AddToHomeScreen,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.widget_pin_button),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          if (pinFeedback != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = pinFeedback!!,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // Quick Settings Tile Mode & Placement Card
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        val view = LocalView.current
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Tune,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.quick_tile_title),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          Text(
            text = stringResource(R.string.quick_tile_behavior_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            QuickTileMode.entries.forEach { mode ->
              val selected = state.quickTileMode == mode
              Box(
                modifier =
                  Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(
                      if (selected) MagicBlue else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                      width = 1.dp,
                      color = if (selected) MagicBlue else MaterialTheme.colorScheme.outline,
                      shape = CircleShape,
                    )
                    .clickable {
                      CaffeineHaptics.performSwipeDetent(view, hitBoundary = false)
                      onSelectQuickTileMode(mode)
                    }
                    .testTag("tile_mode_${mode.id}"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = stringResource(mode.shortLabelRes),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                  color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.Center,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 6.dp),
                )
              }
            }
          }

          Text(
            text = stringResource(state.quickTileMode.descriptionRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )

          Text(
            text = stringResource(R.string.quick_tile_note),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            OutlinedButton(
              onClick = {
                val sbm = context.getSystemService(StatusBarManager::class.java)
                if (sbm == null) {
                  tileFeedback = context.getString(R.string.tile_feedback_manual)
                  return@OutlinedButton
                }
                sbm.requestAddTileService(
                  ComponentName(context, CaffeineTileService::class.java),
                  context.getString(R.string.tile_label),
                  Icon.createWithResource(context, R.drawable.ic_caffeine_tile),
                  context.mainExecutor,
                ) { resultCode ->
                  tileFeedback =
                    when (resultCode) {
                      StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                        context.getString(R.string.tile_feedback_added)
                      StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        context.getString(R.string.tile_feedback_already)
                      else ->
                        context.getString(R.string.tile_feedback_manual)
                    }
                }
              },
              shape = CircleShape,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_qs_tile_button"),
            ) {
              Text(
                text = stringResource(R.string.quick_tile_add),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }

            if (tileFeedback != null) {
              Text(
                text = tileFeedback!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Notification Permission Banner (Android 13+)
      if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = MagicBlue.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, MagicBlue.copy(alpha = 0.45f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Outlined.NotificationsActive,
              contentDescription = null,
              tint = MagicBlue,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.notif_banner_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.notif_banner_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            OutlinedButton(
              onClick = onRequestNotificationPermission,
              shape = CircleShape,
              border = BorderStroke(1.dp, MagicBlue),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text(
                stringResource(R.string.allow),
                style = MaterialTheme.typography.labelMedium,
                color = MagicBlue,
              )
            }
          }
        }
      }

      // Hardware Safeguards & Appearance Settings
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          Text(
            text = stringResource(R.string.safeguards_title),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
              Text(
                text = stringResource(R.string.auto_stop_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.auto_stop_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = state.autoStopOnScreenOff,
              onCheckedChange = onToggleAutoStopScreenOff,
              modifier = Modifier.testTag("auto_stop_switch"),
              colors =
                SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = MagicBlue,
                ),
            )
          }

          Column {
            Text(
              text = stringResource(R.string.battery_guard_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              val offLabel = stringResource(R.string.battery_off)
              listOf(0 to offLabel, 10 to "10%", 15 to "15%", 20 to "20%").forEach { (pct, label) ->
                val selected = state.lowBatteryGuardPercent == pct
                Box(
                  modifier =
                    Modifier
                      .weight(1f)
                      .minimumInteractiveComponentSize()
                      .height(44.dp)
                      .clip(CircleShape)
                      .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                      )
                      .clickable { onSelectLowBatteryGuard(pct) }
                      .testTag("battery_guard_$pct"),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color =
                      if (selected) MaterialTheme.colorScheme.onPrimary
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          }
        }
      }

      // Licenses
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Code,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.open_source_title),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = stringResource(R.string.open_source_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          OutlinedButton(
            onClick = onOpenLicenses,
            shape = CircleShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("licenses_button"),
          ) {
            Text(
              text = context.getString(R.string.licenses_button),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
    }
  }
}

@Composable
private fun NothingWidget2x2LiveMirror(
  state: CaffeineState,
  onToggle: () -> Unit,
  onSwipeLeftIncrease: () -> Unit,
  onSwipeRightDecrease: () -> Unit,
) {
  val view = LocalView.current
  val density = LocalDensity.current
  val stepThresholdPx = remember(density) { with(density) { 24.dp.toPx() } }
  val minFlickPx = remember(density) { with(density) { 9.dp.toPx() } }

  val shownDuration =
    if (state.isActive) (state.activeDuration ?: state.selectedDuration) else state.selectedDuration
  val currentDuration by rememberUpdatedState(shownDuration)
  val currentIncrease by rememberUpdatedState(onSwipeLeftIncrease)
  val currentDecrease by rememberUpdatedState(onSwipeRightDecrease)
  val currentToggle by rememberUpdatedState(onToggle)
  val currentActive by rememberUpdatedState(state.isActive)

  val timerInsideCup =
    when {
      !state.isActive -> stringResource(shownDuration.shortLabelRes)
      shownDuration == CaffeineDuration.INFINITE -> "∞"
      else -> formatRemainingTime(state.remainingMs)
    }

  var dragAccumulator by remember { mutableFloatStateOf(0f) }
  var isDragging by remember { mutableStateOf(false) }
  // -1 = swiped left / stepped up (slides out left, enters from right)
  // +1 = swiped right / stepped down (slides out right, enters from left)
  var slideDirection by remember { mutableIntStateOf(-1) }

  val animatedCupTranslation by
    animateFloatAsState(
      targetValue = if (isDragging) dragAccumulator.coerceIn(-44f, 44f) else 0f,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f),
      label = "widget_cup_drag_follow",
    )

  val animatedScale by
    animateFloatAsState(
      targetValue = if (isDragging) 0.96f else 1f,
      animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
      label = "widget_swipe_scale",
    )

  val triggerIncrease = {
    val atMax = currentDuration == CaffeineDuration.INFINITE
    slideDirection = -1
    CaffeineHaptics.performSwipeDetent(view, hitBoundary = atMax)
    if (!atMax) currentIncrease()
  }

  val triggerDecrease = {
    val atMin = currentDuration == CaffeineDuration.FIFTEEN_MIN
    slideDirection = 1
    CaffeineHaptics.performSwipeDetent(view, hitBoundary = atMin)
    if (!atMin) currentDecrease()
  }

  val isDark = isSystemInDarkTheme()
  val widgetBg = if (isDark) NothingCharcoal else NothingPaperCard
  val widgetBorder =
    if (state.isActive) MagicBlue.copy(alpha = 0.55f)
    else if (isDark) NothingBorderDark else NothingBorderLight
  val chevronEnabledColor = if (isDark) Color(0xFF9E9EA7) else Color(0xFF4A4A54)
  val chevronDisabledColor = if (isDark) Color(0xFF45454D) else Color(0xFFC4C4CC)
  val inactiveDotColor = if (isDark) Color(0xFF3A3A40) else Color(0xFFCFCFD6)

  Box(
    modifier =
      Modifier
        .size(196.dp)
        .aspectRatio(1f)
        .scale(animatedScale)
        .clip(RoundedCornerShape(26.dp))
        .background(widgetBg)
        .border(
          width = 1.dp,
          color = widgetBorder,
          shape = RoundedCornerShape(26.dp),
        )
        .padding(horizontal = 10.dp, vertical = 10.dp)
        .testTag("widget_preview_2x2"),
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Nothing Music Player style horizontally-sliding cup carousel with unified tap+swipe
      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .pointerInput(stepThresholdPx, minFlickPx) {
              val touchSlop = viewConfiguration.touchSlop
              awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var dragX = 0f
                var dragY = 0f
                var stepAccum = 0f
                var isHorizontal = false
                var movedBeyondSlop = false
                var stepped = false

                while (true) {
                  val event = awaitPointerEvent()
                  val change = event.changes.firstOrNull { it.id == down.id }
                  if (change == null) {
                    isDragging = false
                    dragAccumulator = 0f
                    break
                  }

                  if (!change.pressed) {
                    if (isHorizontal) {
                      change.consume()
                      if (!stepped && abs(dragX) >= minFlickPx) {
                        if (dragX < 0f) triggerIncrease() else triggerDecrease()
                      }
                    } else if (!movedBeyondSlop && !change.isConsumed) {
                      change.consume()
                      CaffeineHaptics.performHeatingToggle(view, turningOn = !currentActive)
                      currentToggle()
                    }
                    isDragging = false
                    dragAccumulator = 0f
                    break
                  }

                  val delta = change.positionChange()
                  dragX += delta.x
                  dragY += delta.y

                  if (!movedBeyondSlop && hypot(dragX, dragY) > touchSlop * 0.65f) {
                    movedBeyondSlop = true
                    if (abs(dragX) >= abs(dragY)) {
                      isHorizontal = true
                      isDragging = true
                    } else {
                      isDragging = false
                      dragAccumulator = 0f
                      break
                    }
                  }

                  if (isHorizontal) {
                    change.consume()
                    stepAccum += delta.x
                    dragAccumulator = stepAccum
                    while (stepAccum <= -stepThresholdPx) {
                      stepAccum += stepThresholdPx
                      stepped = true
                      triggerIncrease()
                    }
                    while (stepAccum >= stepThresholdPx) {
                      stepAccum -= stepThresholdPx
                      stepped = true
                      triggerDecrease()
                    }
                  }
                }
              }
            }
            .graphicsLayer {
              translationX = animatedCupTranslation * 0.55f
              alpha = (1f - (abs(animatedCupTranslation) / 140f)).coerceIn(0.75f, 1f)
            },
        contentAlignment = Alignment.Center,
      ) {
        AnimatedContent(
          targetState = shownDuration,
          transitionSpec = {
            val dir = slideDirection
            if (dir <= 0) {
              (slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                initialOffsetX = { fullWidth -> (fullWidth * 0.55f).toInt() },
              ) +
                fadeIn(animationSpec = tween(220)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(220))) togetherWith
                (slideOutHorizontally(
                  animationSpec = tween(200),
                  targetOffsetX = { fullWidth -> -(fullWidth * 0.55f).toInt() },
                ) +
                  fadeOut(animationSpec = tween(180)) +
                  scaleOut(targetScale = 0.88f, animationSpec = tween(180)))
            } else {
              (slideInHorizontally(
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 420f),
                initialOffsetX = { fullWidth -> -(fullWidth * 0.55f).toInt() },
              ) +
                fadeIn(animationSpec = tween(220)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(220))) togetherWith
                (slideOutHorizontally(
                  animationSpec = tween(200),
                  targetOffsetX = { fullWidth -> (fullWidth * 0.55f).toInt() },
                ) +
                  fadeOut(animationSpec = tween(180)) +
                  scaleOut(targetScale = 0.88f, animationSpec = tween(180)))
            }
          },
          label = "nothing_music_cup_slide",
        ) { targetDuration ->
          val targetShortLabel = stringResource(targetDuration.shortLabelRes)
          val slotTimer =
            when {
              !state.isActive -> targetShortLabel
              targetDuration == CaffeineDuration.INFINITE -> "∞"
              targetDuration == shownDuration -> formatRemainingTime(state.remainingMs)
              else -> targetShortLabel
            }
          CoffeeCupFillIcon(
            isActive = state.isActive,
            isInfiniteMode = targetDuration == CaffeineDuration.INFINITE,
            progressFraction = if (targetDuration == shownDuration) state.progressFraction else 1f,
            timerText = slotTimer,
            isDark = isDark,
            modifier = Modifier.fillMaxSize().padding(4.dp),
          )
        }
      }

      // Minimal Nothing Music Player bottom bar: ‹  • • • • •  ›
      Row(
        modifier = Modifier.fillMaxWidth().height(34.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .clickable { triggerDecrease() }
              .testTag("widget_preview_prev"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.widget_prev_cd),
            tint =
              if (shownDuration == CaffeineDuration.FIFTEEN_MIN) chevronDisabledColor
              else chevronEnabledColor,
            modifier = Modifier.size(16.dp),
          )
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CaffeineDuration.entries.forEach { preset ->
            val activeDot = preset == shownDuration
            val dotSize by animateDpAsState(if (activeDot) 6.dp else 5.dp, label = "dot_size")
            val dotColor by
              animateColorAsState(
                if (activeDot) MagicBlue else inactiveDotColor,
                label = "dot_color",
              )
            Box(modifier = Modifier.size(dotSize).clip(CircleShape).background(dotColor))
          }
        }

        Box(
          modifier =
            Modifier
              .size(34.dp)
              .clip(CircleShape)
              .clickable { triggerIncrease() }
              .testTag("widget_preview_next"),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = stringResource(R.string.widget_next_cd),
            tint =
              if (shownDuration == CaffeineDuration.INFINITE) chevronDisabledColor
              else chevronEnabledColor,
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}

private fun tryPinWidgetToHome(context: Context): String {
  if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
    return context.getString(R.string.pin_feedback_old_android)
  }
  val appWidgetManager = AppWidgetManager.getInstance(context)
  if (!appWidgetManager.isRequestPinAppWidgetSupported) {
    return context.getString(R.string.pin_feedback_unsupported)
  }
  val provider = ComponentName(context, CaffeineWidgetProvider::class.java)
  val callbackIntent = Intent(context, CaffeineWidgetProvider::class.java)
  val successCallback =
    PendingIntent.getBroadcast(
      context,
      400,
      callbackIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  val requested = appWidgetManager.requestPinAppWidget(provider, null, successCallback)
  return if (requested) {
    context.getString(R.string.pin_feedback_prompt_sent)
  } else {
    context.getString(R.string.pin_feedback_manual)
  }
}


@Composable
private fun CaffeineHelpDialog(onDismiss: () -> Unit) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
    titleContentColor = MaterialTheme.colorScheme.onSurface,
    textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    shape = RoundedCornerShape(24.dp),
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier =
            Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(MagicBlue)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.help_title),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = stringResource(R.string.help_intro),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        HelpStepItem(
          title = stringResource(R.string.help_step1_title),
          body = stringResource(R.string.help_step1_body),
        )
        HelpStepItem(
          title = stringResource(R.string.help_step2_title),
          body = stringResource(R.string.help_step2_body),
        )
        HelpStepItem(
          title = stringResource(R.string.help_step3_title),
          body = stringResource(R.string.help_step3_body),
        )
        HelpStepItem(
          title = stringResource(R.string.help_step4_title),
          body = stringResource(R.string.help_step4_body),
        )
        HelpStepItem(
          title = stringResource(R.string.help_step5_title),
          body = stringResource(R.string.help_step5_body),
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("help_close_button"),
      ) {
        Text(
          text = stringResource(R.string.help_close),
          style = MaterialTheme.typography.labelLarge,
          color = MagicBlue,
        )
      }
    },
  )
}

@Composable
private fun HelpStepItem(title: String, body: String) {
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(
      text = title,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
