package com.ferhad.caffeine.tile

import android.app.Dialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import com.ferhad.caffeine.R
import com.ferhad.caffeine.data.CaffeineRepository
import com.ferhad.caffeine.model.CaffeineDuration
import com.ferhad.caffeine.model.CaffeineState
import com.ferhad.caffeine.model.formatRemainingTime
import com.ferhad.caffeine.service.CaffeineService
import com.ferhad.caffeine.ui.util.CaffeineHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

object CaffeineTileDialog {

  private const val ACCENT_BLUE = 0xFF1667FF.toInt()

  fun create(
    context: Context,
    onStateChanged: (CaffeineState) -> Unit,
    onClosed: () -> Unit = {},
  ): Dialog {
    val isDark =
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    val themeRes =
      if (isDark) android.R.style.Theme_DeviceDefault_Dialog_NoActionBar
      else android.R.style.Theme_DeviceDefault_Light_Dialog_NoActionBar
    val themedContext = ContextThemeWrapper(context, themeRes)
    val appContext = context.applicationContext
    val repo = CaffeineRepository.getInstance(appContext)

    val bgCard = if (isDark) 0xFF0B0B0D.toInt() else 0xFFF8F8FA.toInt()
    val bgSubtle = if (isDark) 0xFF16161A.toInt() else 0xFFEAEAEE.toInt()
    val borderColor = if (isDark) 0xFF262629.toInt() else 0xFFDCDCE2.toInt()
    val textPrimary = if (isDark) 0xFFF5F5F7.toInt() else 0xFF0B0B0D.toInt()
    val textSecondary = if (isDark) 0xFF9E9EA7.toInt() else 0xFF5A5A64.toInt()
    val pillActiveBg = if (isDark) 0xFFF5F5F7.toInt() else 0xFF0B0B0D.toInt()
    val pillActiveText = if (isDark) 0xFF0B0B0D.toInt() else 0xFFF5F5F7.toInt()

    val dotoFont = Typeface.DEFAULT_BOLD
    val monoFont = Typeface.DEFAULT
    val bodyFont = Typeface.DEFAULT

    fun dp(value: Int): Int =
      TypedValue.applyDimension(
          TypedValue.COMPLEX_UNIT_DIP,
          value.toFloat(),
          context.resources.displayMetrics,
        )
        .toInt()

    fun roundedBg(fill: Int, strokeColor: Int = Color.TRANSPARENT, strokePx: Int = 0, radiusDp: Int): GradientDrawable {
      return GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        setColor(fill)
        if (strokePx > 0) {
          setStroke(strokePx, strokeColor)
        }
      }
    }

    val dialog = Dialog(themedContext)
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
    dialog.setCanceledOnTouchOutside(true)

    val root =
      LinearLayout(themedContext).apply {
        orientation = LinearLayout.VERTICAL
        background = roundedBg(bgCard, borderColor, dp(1), 26)
        setPadding(dp(20), dp(18), dp(20), dp(18))
      }

    // Header row: status dot + CAFFEINE dot headline + live status chip
    val headerRow =
      LinearLayout(themedContext).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
      }

    val statusDot =
      android.view.View(themedContext).apply {
        layoutParams = LinearLayout.LayoutParams(dp(9), dp(9)).apply { marginEnd = dp(8) }
      }

    val titleView =
      TextView(themedContext).apply {
        text = context.getString(R.string.widget_title)
        typeface = dotoFont
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
        letterSpacing = 0.08f
        setTextColor(textPrimary)
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
      }

    val statusChip =
      TextView(themedContext).apply {
        typeface = monoFont
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        setPadding(dp(10), dp(5), dp(10), dp(5))
        gravity = Gravity.CENTER
      }

    headerRow.addView(statusDot)
    headerRow.addView(titleView)
    headerRow.addView(statusChip)
    root.addView(headerRow)

    val subtitleView =
      TextView(themedContext).apply {
        text = context.getString(R.string.tile_dialog_subtitle)
        typeface = monoFont
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        letterSpacing = 0.06f
        setTextColor(textSecondary)
        setPadding(0, dp(10), 0, dp(12))
      }
    root.addView(subtitleView)

    // 5 duration preset pills: 15m, 30m, 45m, 1h, ∞
    val presetsRow =
      LinearLayout(themedContext).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams =
          LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
          )
      }

    val presetButtons = mutableMapOf<CaffeineDuration, TextView>()
    CaffeineDuration.entries.forEachIndexed { index, duration ->
      val pill =
        TextView(themedContext).apply {
          text = context.getString(duration.shortLabelRes)
          typeface = monoFont
          setTextSize(
            TypedValue.COMPLEX_UNIT_SP,
            if (duration == CaffeineDuration.INFINITE) 17f else 13f,
          )
          gravity = Gravity.CENTER
          minHeight = dp(48)
          contentDescription =
            context.getString(
              R.string.tile_set_duration_cd,
              context.getString(duration.labelRes),
            )
          isClickable = true
          isFocusable = true
          layoutParams =
            LinearLayout.LayoutParams(0, dp(48), 1f).apply {
              if (index > 0) marginStart = dp(6)
            }
          setOnClickListener { view ->
            CaffeineHaptics.performHeatingToggle(view, turningOn = true)
            val updated = repo.activate(duration)
            onStateChanged(updated)
            CaffeineService.syncToRepositoryState(appContext)
            dialog.dismiss()
          }
        }
      presetButtons[duration] = pill
      presetsRow.addView(pill)
    }
    root.addView(presetsRow)

    // Bottom action row: [+5 MIN] (when timed & active) + [TURN OFF / START]
    val actionRow =
      LinearLayout(themedContext).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        layoutParams =
          LinearLayout.LayoutParams(
              ViewGroup.LayoutParams.MATCH_PARENT,
              ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            .apply { topMargin = dp(14) }
      }

    val extendButton =
      TextView(themedContext).apply {
        text = context.getString(R.string.tile_extend_button)
        typeface = monoFont
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        setTextColor(textPrimary)
        gravity = Gravity.CENTER
        minHeight = dp(48)
        background = roundedBg(bgSubtle, borderColor, dp(1), 24)
        contentDescription = context.getString(R.string.tile_extend_cd)
        layoutParams = LinearLayout.LayoutParams(dp(76), dp(48)).apply { marginEnd = dp(8) }
        setOnClickListener { view ->
          CaffeineHaptics.performSwipeDetent(view, hitBoundary = false)
          val updated = repo.extendByMinutes(5)
          onStateChanged(updated)
          CaffeineService.syncToRepositoryState(appContext)
        }
      }

    val toggleButton =
      TextView(themedContext).apply {
        typeface = bodyFont
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        letterSpacing = 0.05f
        gravity = Gravity.CENTER
        minHeight = dp(48)
        layoutParams = LinearLayout.LayoutParams(0, dp(48), 1f)
        setOnClickListener { view ->
          val current = repo.state.value
          val turningOn = !current.isActive
          CaffeineHaptics.performHeatingToggle(view, turningOn = turningOn)
          val updated =
            if (current.isActive) {
              repo.deactivate()
            } else {
              repo.activate(current.selectedDuration)
            }
          onStateChanged(updated)
          CaffeineService.syncToRepositoryState(appContext)
          dialog.dismiss()
        }
      }

    actionRow.addView(extendButton)
    actionRow.addView(toggleButton)
    root.addView(actionRow)

    fun bindState(state: CaffeineState) {
      statusDot.background =
        GradientDrawable().apply {
          shape = GradientDrawable.OVAL
          setColor(if (state.isActive) ACCENT_BLUE else textSecondary)
        }

      if (state.isActive) {
        val activeDur = state.activeDuration ?: state.selectedDuration
        val label =
          if (activeDur == CaffeineDuration.INFINITE) {
            context.getString(R.string.tile_status_active_infinite)
          } else {
            context.getString(
              R.string.tile_status_active,
              formatRemainingTime(state.remainingMs),
            )
          }
        statusChip.text = label
        statusChip.setTextColor(Color.WHITE)
        statusChip.background = roundedBg(ACCENT_BLUE, Color.TRANSPARENT, 0, 16)
      } else {
        statusChip.text = context.getString(R.string.status_standby)
        statusChip.setTextColor(textSecondary)
        statusChip.background = roundedBg(bgSubtle, borderColor, dp(1), 16)
      }

      val highlighted = if (state.isActive) state.activeDuration else state.selectedDuration
      presetButtons.forEach { (duration, pill) ->
        val isSelected = highlighted == duration
        val isActiveMatch = state.isActive && state.activeDuration == duration
        when {
          isActiveMatch -> {
            pill.background = roundedBg(ACCENT_BLUE, ACCENT_BLUE, dp(1), 24)
            pill.setTextColor(Color.WHITE)
          }
          isSelected -> {
            pill.background = roundedBg(pillActiveBg, pillActiveBg, dp(1), 24)
            pill.setTextColor(pillActiveText)
          }
          else -> {
            pill.background = roundedBg(bgSubtle, borderColor, dp(1), 24)
            pill.setTextColor(textPrimary)
          }
        }
      }

      val showExtend = state.isActive && state.activeDuration != CaffeineDuration.INFINITE
      extendButton.visibility = if (showExtend) android.view.View.VISIBLE else android.view.View.GONE

      if (state.isActive) {
        toggleButton.text = context.getString(R.string.tile_turn_off)
        toggleButton.setTextColor(textPrimary)
        toggleButton.background = roundedBg(bgSubtle, borderColor, dp(1), 24)
        toggleButton.contentDescription = context.getString(R.string.tile_turn_off_cd)
      } else {
        val shortLabel = context.getString(state.selectedDuration.shortLabelRes)
        toggleButton.text = context.getString(R.string.tile_turn_on, shortLabel)
        toggleButton.setTextColor(Color.WHITE)
        toggleButton.background = roundedBg(ACCENT_BLUE, Color.TRANSPARENT, 0, 24)
        toggleButton.contentDescription =
          context.getString(
            R.string.tile_turn_on_cd,
            context.getString(state.selectedDuration.labelRes),
          )
      }
    }

    bindState(repo.state.value)
    dialog.setContentView(root)

    dialog.window?.apply {
      setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
      val widthPx =
        (context.resources.displayMetrics.widthPixels * 0.90f)
          .toInt()
          .coerceAtMost(dp(400))
      setLayout(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
    }

    var dialogScope: CoroutineScope? = null
    var collectorJob: Job? = null

    dialog.setOnShowListener {
      dialogScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
      collectorJob =
        dialogScope?.launch {
          repo.state.collect { latest -> bindState(latest) }
        }
    }

    dialog.setOnDismissListener {
      collectorJob?.cancel()
      dialogScope?.cancel()
      collectorJob = null
      dialogScope = null
      onClosed()
    }

    return dialog
  }
}
