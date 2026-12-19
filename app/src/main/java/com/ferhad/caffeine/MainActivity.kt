package com.ferhad.caffeine

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ferhad.caffeine.ui.CaffeineViewModel
import com.ferhad.caffeine.ui.screens.AboutScreen
import com.ferhad.caffeine.ui.screens.CaffeineHomeScreen
import com.ferhad.caffeine.ui.screens.LicensesScreen
import com.ferhad.caffeine.ui.screens.WidgetSetupScreen
import com.ferhad.caffeine.ui.theme.CaffeineTheme
import com.ferhad.caffeine.ui.theme.CaffeineBlue

private enum class CaffeineTab(@StringRes val labelRes: Int) {
  CAFFEINE(R.string.tab_caffeine),
  WIDGET(R.string.tab_widget),
}

class MainActivity : ComponentActivity() {

  private val viewModel: CaffeineViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    setContent {
      val state by viewModel.state.collectAsStateWithLifecycle()
      val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
      val widgetCount by viewModel.activeWidgetCount.collectAsStateWithLifecycle()

      // Keep window screen-on flag synced while Activity is foregrounded and Caffeine is active
      LaunchedEffect(state.isActive) {
        if (state.isActive) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }

      val lifecycleOwner = LocalLifecycleOwner.current
      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          when (event) {
            Lifecycle.Event.ON_START -> viewModel.setForegroundPolling(true)
            Lifecycle.Event.ON_STOP -> viewModel.setForegroundPolling(false)
            else -> Unit
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
          lifecycleOwner.lifecycle.removeObserver(observer)
          viewModel.setForegroundPolling(false)
        }
      }

      CaffeineTheme {
        CaffeineAppShell(
          viewModel = viewModel,
          state = state,
          telemetry = telemetry,
          widgetCount = widgetCount,
        )
      }
    }
  }

  override fun onResume() {
    super.onResume()
    viewModel.refreshTelemetryAndWidgets()
  }
}

@Composable
private fun CaffeineAppShell(
  viewModel: CaffeineViewModel,
  state: com.ferhad.caffeine.model.CaffeineState,
  telemetry: com.ferhad.caffeine.model.DeviceTelemetry,
  widgetCount: Int,
) {
  val context = LocalContext.current
  var currentTab by rememberSaveable { mutableStateOf(CaffeineTab.CAFFEINE) }
  var showAbout by rememberSaveable { mutableStateOf(false) }
  var showLicenses by rememberSaveable { mutableStateOf(false) }
  var hasNotificationPermission by rememberSaveable {
    mutableStateOf(
      Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
    )
  }

  val notificationPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasNotificationPermission = granted
    }

  val requestNotifIfNeeded: () -> Unit = {
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
          PackageManager.PERMISSION_GRANTED
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  // Handle back gesture: licenses -> about -> secondary tab
  BackHandler(enabled = showLicenses) { showLicenses = false }
  BackHandler(enabled = !showLicenses && showAbout) { showAbout = false }
  BackHandler(enabled = !showLicenses && !showAbout && currentTab != CaffeineTab.CAFFEINE) {
    currentTab = CaffeineTab.CAFFEINE
  }

  if (showLicenses) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      LicensesScreen(
        onBack = { showLicenses = false },
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      )
    }
    return
  }

  if (showAbout) {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      AboutScreen(
        onBack = { showAbout = false },
        onOpenLicenses = { showLicenses = true },
        modifier = Modifier.fillMaxSize().padding(innerPadding),
      )
    }
    return
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 600.dp

    if (isExpanded) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
          ) {
            CaffeineTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector =
                      if (tab == CaffeineTab.CAFFEINE) {
                        if (selected) Icons.Filled.Coffee else Icons.Outlined.Coffee
                      } else {
                        if (selected) Icons.Filled.Widgets else Icons.Outlined.Widgets
                      },
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelSmall) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = CaffeineBlue,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            TabContent(
              currentTab = currentTab,
              isWideLayout = true,
              state = state,
              telemetry = telemetry,
              widgetCount = widgetCount,
              hasNotificationPermission = hasNotificationPermission,
              viewModel = viewModel,
              onRequestNotificationIfNeeded = requestNotifIfNeeded,
              onOpenLicenses = { showLicenses = true },
              onOpenAbout = { showAbout = true },
            )
          }
        }
      }
    } else {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            windowInsets = WindowInsets.navigationBars,
          ) {
            CaffeineTab.entries.forEach { tab ->
              val selected = currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { currentTab = tab },
                icon = {
                  Icon(
                    imageVector =
                      if (tab == CaffeineTab.CAFFEINE) {
                        if (selected) Icons.Filled.Coffee else Icons.Outlined.Coffee
                      } else {
                        if (selected) Icons.Filled.Widgets else Icons.Outlined.Widgets
                      },
                    contentDescription = stringResource(tab.labelRes),
                  )
                },
                label = { Text(stringResource(tab.labelRes), style = MaterialTheme.typography.labelSmall) },
                colors =
                  NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = CaffeineBlue,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
              )
            }
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          TabContent(
            currentTab = currentTab,
            isWideLayout = false,
            state = state,
            telemetry = telemetry,
            widgetCount = widgetCount,
            hasNotificationPermission = hasNotificationPermission,
            viewModel = viewModel,
            onRequestNotificationIfNeeded = requestNotifIfNeeded,
            onOpenLicenses = { showLicenses = true },
            onOpenAbout = { showAbout = true },
          )
        }
      }
    }
  }
}

@Composable
private fun TabContent(
  currentTab: CaffeineTab,
  isWideLayout: Boolean,
  state: com.ferhad.caffeine.model.CaffeineState,
  telemetry: com.ferhad.caffeine.model.DeviceTelemetry,
  widgetCount: Int,
  hasNotificationPermission: Boolean,
  viewModel: CaffeineViewModel,
  onRequestNotificationIfNeeded: () -> Unit,
  onOpenLicenses: () -> Unit,
  onOpenAbout: () -> Unit,
) {
  when (currentTab) {
    CaffeineTab.CAFFEINE ->
      CaffeineHomeScreen(
        state = state,
        telemetry = telemetry,
        isWideLayout = isWideLayout,
        onToggleCaffeine = {
          if (!state.isActive) onRequestNotificationIfNeeded()
          viewModel.onToggleCaffeine()
        },
        onSelectDuration = { duration ->
          if (state.isActive) onRequestNotificationIfNeeded()
          viewModel.onSelectDuration(duration)
        },
        onIncreaseDuration = viewModel::onIncreaseDuration,
        onDecreaseDuration = viewModel::onDecreaseDuration,
        onExtendFiveMinutes = viewModel::onExtendFiveMinutes,
        onOpenAbout = onOpenAbout,
      )

    CaffeineTab.WIDGET ->
      WidgetSetupScreen(
        state = state,
        activeWidgetCount = widgetCount,
        hasNotificationPermission = hasNotificationPermission,
        onIncreaseDuration = viewModel::onIncreaseDuration,
        onDecreaseDuration = viewModel::onDecreaseDuration,
        onToggleCaffeine = {
          if (!state.isActive) onRequestNotificationIfNeeded()
          viewModel.onToggleCaffeine()
        },
        onToggleAutoStopScreenOff = viewModel::onToggleAutoStopScreenOff,
        onSelectLowBatteryGuard = viewModel::onSelectLowBatteryGuard,
        onSelectQuickTileMode = viewModel::onSelectQuickTileMode,
        onRequestNotificationPermission = onRequestNotificationIfNeeded,
        onRefreshWidgets = viewModel::refreshTelemetryAndWidgets,
        onOpenLicenses = onOpenLicenses,
      )
  }
}
