package com.example.capsule

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.example.R
import com.example.data.CaffeineRepository
import com.example.model.CaffeineDuration
import com.example.model.formatRemainingTime

/**
 * Floating "Magic Capsule" style pill shown near the top of the screen while Caffeine is active:
 * a small coffee cup on the left and the remaining-time timer on the right.
 *
 * Requires the SYSTEM_ALERT_WINDOW ("draw over other apps") permission and the user's
 * "Magic Capsule" toggle to be enabled.
 */
object CapsuleOverlay {

  private var rootView: View? = null
  private var timerView: TextView? = null
  private var windowManager: WindowManager? = null

  private fun isEnabled(context: Context): Boolean =
    CaffeineRepository.getInstance(context).state.value.capsuleEnabled

  private fun canDraw(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

  fun show(context: Context) {
    if (!isEnabled(context) || !canDraw(context)) return
    if (rootView == null) {
      val (root, timer) = buildPill(context)
      rootView = root
      timerView = timer
    }
    update(context)
    val view = rootView ?: return
    if (view.parent != null) return
    try {
      windowManager(context).addView(view, layoutParams(context))
    } catch (_: Exception) {
      rootView = null
      timerView = null
    }
  }

  fun update(context: Context) {
    val view = rootView ?: return
    if (!isEnabled(context) || !canDraw(context)) {
      hide(context)
      return
    }
    val state = CaffeineRepository.getInstance(context).state.value
    if (!state.isActive) {
      hide(context)
      return
    }
    timerView?.text =
      if (state.activeDuration == CaffeineDuration.INFINITE) "∞"
      else formatRemainingTime(state.remainingMs)
  }

  fun hide(context: Context) {
    val wm = windowManager ?: return
    val view = rootView ?: return
    if (view.parent != null) {
      try {
        wm.removeView(view)
      } catch (_: Exception) {
      }
    }
    rootView = null
    timerView = null
    windowManager = null
  }

  private fun windowManager(context: Context): WindowManager {
    return windowManager
      ?: (context.applicationContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
        .also { windowManager = it }
  }

  private fun buildPill(context: Context): Pair<LinearLayout, TextView> {
    val density = context.resources.displayMetrics.density
    fun dp(value: Int): Int = (value * density).toInt()

    val pill =
      LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), dp(6), dp(12), dp(6))
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(20).toFloat()
            setColor(Color.parseColor("#E6101114"))
            setStroke(dp(1), Color.parseColor("#33FFFFFF"))
          }
      }

    val icon =
      ImageView(context).apply {
        setImageResource(R.drawable.ic_caffeine_tile)
        setColorFilter(Color.WHITE)
        layoutParams = LinearLayout.LayoutParams(dp(16), dp(16))
      }
    pill.addView(icon)

    val timer =
      TextView(context).apply {
        setTextColor(Color.WHITE)
        textSize = 13f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val lp =
          LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT,
          )
        lp.marginStart = dp(6)
        layoutParams = lp
        text = "00:00"
      }
    pill.addView(timer)

    return pill to timer
  }

  private fun layoutParams(context: Context): WindowManager.LayoutParams {
    val type =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        WindowManager.LayoutParams.TYPE_PHONE
      }
    val y = statusBarHeight(context) + (8 * context.resources.displayMetrics.density).toInt()
    return WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        type,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
      )
      .apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        this.y = y
      }
  }

  private fun statusBarHeight(context: Context): Int {
    val resId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
    return if (resId > 0) context.resources.getDimensionPixelSize(resId) else 0
  }
}
