package com.concept.music.ui.components

import android.app.Activity
import android.app.Application
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.lang.ref.WeakReference

/**
 * 带边框卡片的轻提示：圆角 + 描边 + 投影 + 左侧光点，替代系统黑底 Toast。
 * 直接加到当前 Activity 的 decorView 上，不需要悬浮窗权限；没有前台 Activity 时回落到系统 Toast。
 */
object ConceptToast {

    private var currentActivity = WeakReference<Activity>(null)
    private var currentView: View? = null
    private val main = Handler(Looper.getMainLooper())

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                currentActivity = WeakReference(activity)
            }

            override fun onActivityPaused(activity: Activity) {
                if (currentActivity.get() === activity) currentActivity = WeakReference(null)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    fun show(message: String, accent: Int = 0xFF4D7CFF.toInt()) {
        main.post {
            val activity = currentActivity.get()
            if (activity == null || activity.isFinishing) {
                Toast.makeText(com.concept.music.data.vip.VipManager.appContext, message, Toast.LENGTH_SHORT).show()
                return@post
            }
            val ctx = activity
            val density = ctx.resources.displayMetrics.density
            fun dp(value: Float) = (value * density).toInt()

            val root = (ctx.window?.decorView as? ViewGroup) ?: run {
                Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
                return@post
            }

            currentView?.let { old -> runCatching { root.removeView(old) } }

            val container = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14f), dp(10f), dp(16f), dp(10f))
                background = GradientDrawable().apply {
                    cornerRadius = dp(15f).toFloat()
                    setColor(0xF2141A24.toInt())
                    setStroke(dp(1.2f).coerceAtLeast(1), accent)
                }
                elevation = dp(10f).toFloat()
                alpha = 0f
            }

            val dot = View(ctx).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(accent)
                }
                layoutParams = LinearLayout.LayoutParams(dp(6f), dp(6f)).apply {
                    marginEnd = dp(9f)
                }
            }
            container.addView(dot)
            container.addView(
                TextView(ctx).apply {
                    text = message
                    setTextColor(0xFFF3F6FB.toInt())
                    textSize = 12.5f
                    maxLines = 3
                    setLineSpacing(dp(2f).toFloat(), 1f)
                }
            )

            val lp = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                bottomMargin = dp(132f)
                leftMargin = dp(20f)
                rightMargin = dp(20f)
            }
            runCatching { root.addView(container, lp) }
            currentView = container

            container.animate().alpha(1f).setDuration(170).start()
            main.postDelayed({
                container.animate().alpha(0f).setDuration(220).withEndAction {
                    runCatching { (container.parent as? ViewGroup)?.removeView(container) }
                    if (currentView === container) currentView = null
                }.start()
            }, 2400)
        }
    }

    /** 深色/浅色都用的中性边框色，按语义给不同 accent。 */
    const val ACCENT_INFO = 0xFF4D7CFF.toInt()
    const val ACCENT_WARN = 0xFFFFB300.toInt()
    const val ACCENT_VIP = 0xFFFFC341.toInt()
    const val ACCENT_OK = 0xFF28C76F.toInt()
    const val ACCENT_ERROR = 0xFFEA5455.toInt()
}
