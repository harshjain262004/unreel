package app.unreel.detect

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

class ReelOverlays(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private var blockView: View? = null
    private var tabView: View? = null
    private var tabBounds: Rect? = null

    private val dark get() =
        service.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    private val bgColor get() = if (dark) Color.parseColor("#0B0B0C") else Color.parseColor("#FAFAF9")
    private val fgColor get() = if (dark) Color.parseColor("#F2F2F3") else Color.parseColor("#111113")
    private val mutedColor get() = if (dark) Color.parseColor("#8E8E93") else Color.parseColor("#6E6E73")

    fun showBlock(used: Int, limit: Int, onDismiss: () -> Unit) {
        if (blockView != null) return
        val view = blockLayout(used, limit, onDismiss)
        windowManager.addView(view, params(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT))
        blockView = view
    }

    fun hideBlock() {
        blockView?.let(windowManager::removeView)
        blockView = null
    }

    fun coverTab(bounds: Rect) {
        if (bounds == tabBounds) return
        uncoverTab()
        val view = View(service).apply { setBackgroundColor(bgColor); isClickable = true }
        val params = params(bounds.width(), bounds.height()).apply { x = bounds.left; y = bounds.top }
        windowManager.addView(view, params)
        tabView = view
        tabBounds = Rect(bounds)
    }

    fun uncoverTab() {
        tabView?.let(windowManager::removeView)
        tabView = null
        tabBounds = null
    }

    fun hideAll() {
        hideBlock()
        uncoverTab()
    }

    private fun params(width: Int, height: Int) = WindowManager.LayoutParams(
        width,
        height,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        // Not focusable, so Back always reaches Instagram and never dismisses the overlay by accident.
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
    }

    private fun blockLayout(used: Int, limit: Int, onDismiss: () -> Unit): View {
        val reelsOff = limit == 0
        return LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgColor)
            isClickable = true
            setPadding(dp(28), dp(28), dp(28), dp(56))

            addView(View(service), LinearLayout.LayoutParams(0, 0, 1f))
            addView(text(if (reelsOff) "Reels are off." else "That's today's reels.", 28f, fgColor, bold = true))
            addView(
                text(
                    if (reelsOff) "You made it through the taper. DMs and the rest of Instagram still work."
                    else "You watched $used of $limit. Your budget resets at 4 AM, and DMs still work.",
                    16f,
                    mutedColor,
                ).apply { setPadding(0, dp(12), 0, 0) },
            )
            addView(View(service), LinearLayout.LayoutParams(0, 0, 1f))
            addView(
                text("Got it", 15f, bgColor, bold = true).apply {
                    gravity = Gravity.CENTER
                    background = GradientDrawable().apply { setColor(fgColor); cornerRadius = dp(14).toFloat() }
                    setOnClickListener { onDismiss() }
                },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)),
            )
        }
    }

    private fun text(value: String, sizeSp: Float, color: Int, bold: Boolean = false) = TextView(service).apply {
        text = value
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        if (bold) typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private fun dp(value: Int) = (value * service.resources.displayMetrics.density).toInt()
}
