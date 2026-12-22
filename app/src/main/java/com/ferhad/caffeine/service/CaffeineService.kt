package com.ferhad.caffeine.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.PowerManager
import android.service.quicksettings.TileService
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ferhad.caffeine.MainActivity
import com.ferhad.caffeine.R
import com.ferhad.caffeine.data.CaffeineRepository
import com.ferhad.caffeine.model.CaffeineDuration
import com.ferhad.caffeine.model.CaffeineState
import com.ferhad.caffeine.model.formatRemainingTime
import com.ferhad.caffeine.tile.CaffeineTileService
import com.ferhad.caffeine.ui.util.CaffeineHaptics
import com.ferhad.caffeine.widget.CaffeineWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class CaffeineService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var tickerJob: Job? = null
  private var wakeLock: PowerManager.WakeLock? = null
  private var screenOffReceiverRegistered = false
  private var isInForeground = false

  private val repository by lazy { CaffeineRepository.getInstance(applicationContext) }
  private val notificationManager by lazy {
    getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
  }
  private val powerManager by lazy {
    getSystemService(Context.POWER_SERVICE) as PowerManager
  }
  private val contentPendingIntent by lazy {
    val openAppIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      }
    PendingIntent.getActivity(
      this,
      100,
      openAppIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
  private val stopPendingIntent by lazy {
    buildInServiceActionPendingIntent(
      context = this,
      requestCode = 101,
      action = ACTION_STOP,
    )
  }
  private val extendPendingIntent by lazy {
    buildInServiceActionPendingIntent(
      context = this,
      requestCode = 102,
      action = ACTION_EXTEND,
    )
  }

  private val screenOffReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_SCREEN_OFF && repository.state.value.autoStopOnScreenOff) {
          stopCaffeineSession()
        }
      }
    }

  override fun onCreate() {
    super.onCreate()
    isServiceRunning = true
    createNotificationChannel()
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    CaffeineWidgetProvider.updateAllWidgets(this, force = true)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    // Guarantee startForeground() is ALWAYS called on every startForegroundService() /
    // PendingIntent.getForegroundService() invocation before any branch can stopSelf().
    if (!isInForeground) {
      promoteToForeground(repository.state.value)
    }

    val action = intent?.action ?: ACTION_START
    val durationId = intent?.getStringExtra(EXTRA_DURATION_ID)
    val fromWidget = intent?.getBooleanExtra(EXTRA_FROM_WIDGET, false) == true

    when (action) {
      ACTION_STOP -> {
        stopCaffeineSession()
        return START_NOT_STICKY
      }

      ACTION_EXTEND -> {
        if (repository.state.value.isActive) {
          val updated = repository.extendByMinutes(5)
          promoteToForeground(updated)
          syncExternalSurfaces()
        } else {
          stopCaffeineSession()
        }
        return START_NOT_STICKY
      }

      ACTION_TOGGLE -> {
        val current = repository.state.value
        val turningOn = !current.isActive
        if (fromWidget) {
          CaffeineHaptics.performWidgetTapVibration(applicationContext, turningOn = turningOn)
        }
        if (current.isActive) {
          stopCaffeineSession()
        } else {
          startOrUpdateSession(current.selectedDuration)
        }
        return START_NOT_STICKY
      }

      ACTION_SELECT_PRESET -> {
        val requested = CaffeineDuration.fromId(durationId)
        val current = repository.state.value
        if (current.isActive && current.activeDuration == requested) {
          stopCaffeineSession()
        } else {
          startOrUpdateSession(requested)
        }
        return START_NOT_STICKY
      }

      ACTION_SYNC_STATE -> {
        val current = repository.state.value
        if (current.isActive) {
          acquireScreenWakeLock()
          registerScreenOffReceiver()
          promoteToForeground(current)
          syncExternalSurfaces()
          startTickerLoop()
        } else {
          stopCaffeineSession()
        }
        return START_NOT_STICKY
      }

      ACTION_START -> {
        val duration =
          if (durationId != null) CaffeineDuration.fromId(durationId)
          else repository.state.value.selectedDuration
        startOrUpdateSession(duration)
        return START_NOT_STICKY
      }

      else -> {
        stopCaffeineSession()
        return START_NOT_STICKY
      }
    }
  }

  private fun startOrUpdateSession(duration: CaffeineDuration) {
    val state = repository.activate(duration)
    acquireScreenWakeLock()
    registerScreenOffReceiver()
    promoteToForeground(state)
    syncExternalSurfaces()
    startTickerLoop()
  }

  private fun stopCaffeineSession() {
    tickerJob?.cancel()
    tickerJob = null
    releaseScreenWakeLock()
    unregisterScreenOffReceiver()
    repository.deactivate()
    syncExternalSurfaces()
    isInForeground = false
    isServiceRunning = false
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun startTickerLoop() {
    tickerJob?.cancel()
    tickerJob =
      serviceScope.launch {
        var batteryCheckCounter = 0
        while (isActive) {
          val preTickState = repository.state.value
          val isInfinite = preTickState.activeDuration == CaffeineDuration.INFINITE
          val delayMs =
            if (isInfinite) {
              10_000L
            } else {
              val rem = preTickState.remainingMs ?: 1_000L
              if (rem <= 1_000L) {
                rem.coerceAtLeast(1L)
              } else {
                val mod = rem % 1_000L
                if (mod < 50L) 1_000L + mod else mod
              }
            }
          delay(delayMs)

          val stillRunning = repository.tick()
          if (!stillRunning) {
            stopCaffeineSession()
            break
          }

          val current = repository.state.value
          val guardPercent = current.lowBatteryGuardPercent
          batteryCheckCounter = (batteryCheckCounter + 1) % 10
          if (guardPercent > 0 && (isInfinite || batteryCheckCounter == 0)) {
            val (batteryPercent, isCharging) = repository.readBatteryStatus(this@CaffeineService)
            if (!isCharging && batteryPercent <= guardPercent) {
              stopCaffeineSession()
              break
            }
          }

          if (!isInfinite && powerManager.isInteractive) {
            notificationManager.notify(NOTIFICATION_ID, buildNotification(current))
            CaffeineWidgetProvider.updateAllWidgets(this@CaffeineService)
          }
        }
      }
  }

  private fun promoteToForeground(state: CaffeineState) {
    val notification = buildNotification(state)
    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
      } else {
        0
      }
    ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
    isInForeground = true
  }

  @SuppressLint("WakelockTimeout")
  @Suppress("DEPRECATION")
  private fun acquireScreenWakeLock() {
    if (wakeLock?.isHeld == true) return
    wakeLock =
      powerManager
        .newWakeLock(
          PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
          WAKE_LOCK_TAG,
        )
        .apply {
          setReferenceCounted(false)
          acquire()
        }
  }

  private fun releaseScreenWakeLock() {
    try {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
    } catch (_: Exception) {
    } finally {
      wakeLock = null
    }
  }

  private fun registerScreenOffReceiver() {
    if (!screenOffReceiverRegistered) {
      val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
      ContextCompat.registerReceiver(
        this,
        screenOffReceiver,
        filter,
        ContextCompat.RECEIVER_NOT_EXPORTED,
      )
      screenOffReceiverRegistered = true
    }
  }

  private fun unregisterScreenOffReceiver() {
    if (screenOffReceiverRegistered) {
      try {
        unregisterReceiver(screenOffReceiver)
      } catch (_: Exception) {
      } finally {
        screenOffReceiverRegistered = false
      }
    }
  }

  private fun syncExternalSurfaces() {
    CaffeineWidgetProvider.updateAllWidgets(this)
    requestTileSync(this)
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
          }
      notificationManager.createNotificationChannel(channel)
    }
  }

  private var cachedLargeIcon: Bitmap? = null
  private val cachedActionIcon: Icon by lazy {
    Icon.createWithResource(this, R.drawable.ic_caffeine_tile)
  }
  private val promotedOngoingExtras: Bundle by lazy {
    Bundle().apply { putBoolean("android.requestPromotedOngoing", true) }
  }

  private fun buildNotification(state: CaffeineState): Notification {
    val activeDuration = state.activeDuration ?: state.selectedDuration
    val isInfinite = activeDuration == CaffeineDuration.INFINITE
    val contentText =
      if (isInfinite) {
        getString(R.string.notification_text_infinite)
      } else {
        getString(
          R.string.notification_text_active,
          formatRemainingTime(state.remainingMs),
          getString(activeDuration.labelRes),
        )
      }

    val builder =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Notification.Builder(this, CHANNEL_ID)
      } else {
        @Suppress("DEPRECATION")
        Notification.Builder(this)
      }

    builder
      .setSmallIcon(R.drawable.ic_caffeine_tile)
      .setContentTitle(getString(R.string.notification_title_active))
      .setContentText(contentText)
      .setContentIntent(contentPendingIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setCategory(Notification.CATEGORY_STOPWATCH)
      .setVisibility(Notification.VISIBILITY_PUBLIC)
      .setColor(0xFF1667FF.toInt())

    if (!isInfinite) {
      builder.setUsesChronometer(true).setWhen(System.currentTimeMillis() + (state.remainingMs ?: 0L))
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        builder.setChronometerCountDown(true)
      }
    }

    buildLargeIconBitmap()?.let { builder.setLargeIcon(it) }

    val actionIcon = cachedActionIcon
    if (!isInfinite) {
      builder.addAction(
        Notification.Action.Builder(
          actionIcon,
          getString(R.string.notification_action_extend),
          extendPendingIntent,
        ).build()
      )
    }
    builder.addAction(
      Notification.Action.Builder(
        actionIcon,
        getString(R.string.notification_action_stop),
        stopPendingIntent,
      ).build()
    )

    if (Build.VERSION.SDK_INT >= 36) {
      val chip = if (isInfinite) "∞" else formatChipText(state)
      builder.setShortCriticalText(chip)
      // Запрос повышения до Live Updates («капсула»). Пишем extra напрямую — он читается
      // системой на любой версии Android 16, тогда как setRequestPromotedOngoing() доступен
      // только с Android 16 QPR1 (API 36.1).
      builder.addExtras(promotedOngoingExtras)
      if (sdkIntMinor >= 1) {
        builder.setRequestPromotedOngoing(true)
      }
    }

    return builder.build()
  }

  private fun formatChipText(state: CaffeineState): String {
    val activeDuration = state.activeDuration ?: state.selectedDuration
    if (activeDuration == CaffeineDuration.INFINITE) return "∞"
    val remMs = state.remainingMs ?: 0L
    val minutes = ((remMs + 59_999L) / 60_000L).coerceAtLeast(1)
    return getString(R.string.notification_chip_minutes, minutes)
  }

  private fun buildLargeIconBitmap(): Bitmap? {
    cachedLargeIcon?.let { if (!it.isRecycled) return it }
    return try {
      val size = 144
      val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bmp)
      val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1C1C20.toInt() }
      canvas.drawCircle(size / 2f, size / 2f, size / 2f, bg)
      val ring =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = 3f
          color = 0x2EFFFFFF
        }
      canvas.drawCircle(size / 2f, size / 2f, size / 2f - 1.5f, ring)
      getDrawable(R.drawable.ic_caffeine_tile)?.mutate()?.let { dr ->
        dr.setTint(0xFFF2F2F7.toInt())
        val pad = (size * 0.30f).toInt()
        dr.setBounds(pad, pad, size - pad, size - pad)
        dr.draw(canvas)
      }
      cachedLargeIcon = bmp
      bmp
    } catch (_: Exception) {
      null
    }
  }

  override fun onDestroy() {
    tickerJob?.cancel()
    releaseScreenWakeLock()
    unregisterScreenOffReceiver()
    isInForeground = false
    isServiceRunning = false
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  companion object {
    const val CHANNEL_ID = "caffeine_active_channel"
    const val NOTIFICATION_ID = 3001
    private const val WAKE_LOCK_TAG = "Caffeine:ScreenWakeLock"

    const val ACTION_START = "com.ferhad.caffeine.action.CAFFEINE_START"
    const val ACTION_STOP = "com.ferhad.caffeine.action.CAFFEINE_STOP"
    const val ACTION_TOGGLE = "com.ferhad.caffeine.action.CAFFEINE_TOGGLE"
    const val ACTION_SELECT_PRESET = "com.ferhad.caffeine.action.CAFFEINE_SELECT_PRESET"
    const val ACTION_EXTEND = "com.ferhad.caffeine.action.CAFFEINE_EXTEND"
    const val ACTION_SYNC_STATE = "com.ferhad.caffeine.action.CAFFEINE_SYNC_STATE"
    const val EXTRA_DURATION_ID = "extra_duration_id"
    const val EXTRA_FROM_WIDGET = "extra_from_widget"

    // SDK_INT_MINOR is @hide in the SDK stubs, so read it via reflection at runtime.
    // Android 16 QPR1 (minor >= 1) is the first release with setRequestPromotedOngoing().
    private val sdkIntMinor: Int by lazy {
      try {
        Build.VERSION::class.java.getField("SDK_INT_MINOR").getInt(null)
      } catch (_: Exception) {
        0
      }
    }

    @Volatile var isServiceRunning: Boolean = false
      private set

    fun requestTileSync(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        try {
          TileService.requestListeningState(
            context,
            ComponentName(context, CaffeineTileService::class.java),
          )
        } catch (_: Exception) {
        }
      }
    }

    fun syncToRepositoryState(context: Context) {
      val state = CaffeineRepository.getInstance(context).state.value
      if (state.isActive) {
        val intent = Intent(context, CaffeineService::class.java).apply { action = ACTION_SYNC_STATE }
        if (isServiceRunning) {
          try {
            context.startService(intent)
            return
          } catch (_: Exception) {
          }
        }
        ContextCompat.startForegroundService(context, intent)
      } else {
        stop(context)
      }
    }

    fun startWithDuration(context: Context, duration: CaffeineDuration) {
      val intent =
        Intent(context, CaffeineService::class.java).apply {
          action = ACTION_START
          putExtra(EXTRA_DURATION_ID, duration.id)
        }
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, CaffeineService::class.java).apply { action = ACTION_STOP }
      if (isServiceRunning) {
        try {
          context.startService(intent)
          return
        } catch (_: Exception) {
          try {
            context.stopService(intent)
          } catch (_: Exception) {
          }
        }
      }
      CaffeineRepository.getInstance(context).deactivate()
      CaffeineWidgetProvider.updateAllWidgets(context)
      requestTileSync(context)
    }

    fun extendFiveMinutes(context: Context) {
      val intent = Intent(context, CaffeineService::class.java).apply { action = ACTION_EXTEND }
      if (isServiceRunning) {
        try {
          context.startService(intent)
          return
        } catch (_: Exception) {
        }
      }
      ContextCompat.startForegroundService(context, intent)
    }

    private fun buildInServiceActionPendingIntent(
      context: Context,
      requestCode: Int,
      action: String,
    ): PendingIntent {
      val intent = Intent(context, CaffeineService::class.java).apply { this.action = action }
      val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      return PendingIntent.getService(context, requestCode, intent, flags)
    }

    fun buildServicePendingIntent(
      context: Context,
      requestCode: Int,
      action: String,
      durationId: String?,
      fromWidget: Boolean = false,
    ): PendingIntent {
      val intent =
        Intent(context, CaffeineService::class.java).apply {
          this.action = action
          if (durationId != null) {
            putExtra(EXTRA_DURATION_ID, durationId)
          }
          if (fromWidget) {
            putExtra(EXTRA_FROM_WIDGET, true)
          }
        }
      val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        PendingIntent.getForegroundService(context, requestCode, intent, flags)
      } else {
        PendingIntent.getService(context, requestCode, intent, flags)
      }
    }
  }
}
