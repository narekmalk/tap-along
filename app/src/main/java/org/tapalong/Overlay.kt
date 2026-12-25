package org.tapalong

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.*
import android.view.WindowManager.LayoutParams
import android.widget.*

class Overlay(private val context: Context, ask: () -> Unit, repeat: () -> Unit, stop: () -> Unit) {
    private val wm = context.getSystemService(WindowManager::class.java)
    private val teal = Color.rgb(0, 87, 78)
    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
    private fun shape(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(20).toFloat()
    }

    private fun button(label: Int, action: () -> Unit) = Button(context).apply {
        setText(label)
        isAllCaps = false
        textSize = 19f
        minHeight = dp(58)
        setPadding(dp(14), dp(8), dp(14), dp(8))
        background = shape(teal)
        setTextColor(Color.WHITE)
        setOnClickListener { action() }
    }

    private val help = button(R.string.help, ask)
    private val instruction = TextView(context).apply { textSize = 21f; setTextColor(Color.BLACK) }
    private val warning = TextView(context).apply {
        visibility = View.GONE
        setText(R.string.no_voice)
        setTextColor(Color.DKGRAY)
        textSize = 16f
    }
    private val card = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = shape(Color.WHITE)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(instruction)
        addView(warning)
        addView(LinearLayout(context).apply {
            setPadding(0, dp(8), 0, 0)
            addView(button(R.string.repeat, repeat), LinearLayout.LayoutParams(0, -2, 1f))
            addView(Space(context), dp(10), 1)
            addView(button(R.string.stop, stop), LinearLayout.LayoutParams(0, -2, 1f))
        })
    }
    private val panel = ScrollView(context).apply { addView(card) }
    private val ring = View(context).apply {
        background = shape(Color.TRANSPARENT).apply { setStroke(dp(5), Color.rgb(207, 67, 0)) }
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private fun params(width: Int = -2, height: Int = -2) = LayoutParams(
        width, height, LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT
    ).apply { gravity = Gravity.TOP or Gravity.LEFT }

    private val bubble = params().apply {
        gravity = Gravity.BOTTOM or Gravity.END
        x = dp(14)
        y = dp(90)
    }
    private val sheet = params(-1).apply { gravity = Gravity.BOTTOM }
    private var current: Box? = null

    init {
        wm.addView(help, bubble)
        var down = 0f
        var original = 0
        var dragging = false
        help.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    down = event.rawY
                    original = bubble.y
                    dragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = (down - event.rawY).toInt()
                    if (kotlin.math.abs(delta) > dp(8)) dragging = true
                    if (dragging) {
                        bubble.y = (original + delta).coerceIn(0,
                            (context.resources.displayMetrics.heightPixels - v.height).coerceAtLeast(0))
                        wm.updateViewLayout(help, bubble)
                    }
                }
                MotionEvent.ACTION_UP -> if (!dragging) v.performClick()
            }
            true
        }
    }

    fun showButton(show: Boolean) {
        clearTarget()
        if (panel.parent != null) wm.removeViewImmediate(panel)
        help.visibility = if (show) View.VISIBLE else View.GONE
    }

    fun clearTarget() {
        current = null
        if (ring.parent != null) wm.removeViewImmediate(ring)
    }

    fun noVoice() { warning.visibility = View.VISIBLE }

    fun display(hint: Hint) {
        help.visibility = View.GONE
        val text = context.getString(hint.step.message(), hint.label)
        if (instruction.text != text) instruction.text = text
        val target = hint.target
        val gravity = if (target != null && target.y > context.resources.displayMetrics.heightPixels / 2)
            Gravity.TOP else Gravity.BOTTOM
        val moved = gravity != sheet.gravity
        sheet.gravity = gravity
        if (panel.parent == null) wm.addView(panel, sheet)
        else if (moved) wm.updateViewLayout(panel, sheet)
        if (target == current) return
        clearTarget()
        if (target == null) return
        current = target
        wm.addView(ring, params(target.width, target.height).apply {
            flags = flags or LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN
            if (android.os.Build.VERSION.SDK_INT >= 30) fitInsetsTypes = 0
            x = target.x
            y = target.y
        })
    }

    fun close() {
        clearTarget()
        if (panel.parent != null) wm.removeViewImmediate(panel)
        if (help.parent != null) wm.removeViewImmediate(help)
    }
}
