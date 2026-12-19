package com.ferhad.caffeine.ui.screens

import android.app.PendingIntent
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.AddToHomeScreen
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.NotificationsActive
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ferhad.caffeine.R
import com.ferhad.caffeine.model.CaffeineState
import com.ferhad.caffeine.model.QuickTileMode
import com.ferhad.caffeine.tile.CaffeineTileService
import com.ferhad.caffeine.ui.theme.CaffeineBlue
import com.ferhad.caffeine.ui.util.CaffeineHaptics
import com.ferhad.caffeine.widget.CaffeineWidgetProvider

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
              tint = CaffeineBlue,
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
                color = if (activeWidgetCount > 0) CaffeineBlue else MaterialTheme.colorScheme.onSurfaceVariant,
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
                      if (selected) CaffeineBlue else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                      width = 1.dp,
                      color = if (selected) CaffeineBlue else MaterialTheme.colorScheme.outline,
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
          color = CaffeineBlue.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, CaffeineBlue.copy(alpha = 0.45f)),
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
              tint = CaffeineBlue,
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
              border = BorderStroke(1.dp, CaffeineBlue),
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Text(
                stringResource(R.string.allow),
                style = MaterialTheme.typography.labelMedium,
                color = CaffeineBlue,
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
                  checkedTrackColor = CaffeineBlue,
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
              .background(CaffeineBlue)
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
          color = CaffeineBlue,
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
