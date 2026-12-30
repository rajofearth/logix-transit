package com.logix.transit.ui

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/**
 * Full-screen progress shown over the ride apps during a scan the user started. It names the app
 * being checked, offers Cancel, and keeps touches away from booking buttons underneath.
 */
internal class RideScanCover(private val service: AccessibilityService, private val onCancel: () -> Unit) {
    private val windows = service.getSystemService(WindowManager::class.java)
    private var view: LinearLayout? = null
    private var status: TextView? = null
    private var mr = false

    fun show(marathi: Boolean) {
        hide()
        mr = marathi
        val dp = service.resources.displayMetrics.density
        fun px(v: Int) = (v * dp).toInt()
        fun label(size: Float, color: Int, bold: Boolean = false) = TextView(service).apply {
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val title = label(22f, INK, bold = true).apply { text = if (mr) "भाड्यांची तुलना करत आहे" else "Comparing fares" }
        val line = label(16f, MUTED)
        val note = label(14f, MUTED).apply {
            text = if (mr) "राइड अ‍ॅप्स मागे उघडत आहेत. काहीही बुक होत नाही." else "Ride apps are opening behind this screen. Nothing is booked."
        }
        val cancel = Button(service).apply {
            text = if (mr) "रद्द करा" else "Cancel"
            isAllCaps = false
            textSize = 16f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply { setColor(INK); cornerRadius = 16 * dp }
            setOnClickListener { onCancel() }
        }
        val root = LinearLayout(service).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.WHITE)
            setPadding(px(32), px(32), px(32), px(32))
            contentDescription = MARKER
            isClickable = true
            addView(ProgressBar(service).apply { indeterminateTintList = android.content.res.ColorStateList.valueOf(TEAL) },
                LinearLayout.LayoutParams(px(44), px(44)))
            addView(title, params(px(20)))
            addView(line, params(px(8)))
            addView(note, params(px(20)))
            addView(cancel, LinearLayout.LayoutParams(px(180), px(52)).apply { topMargin = px(28) })
        }
        val layout = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Not focusable, so the ride app stays the active window and Back/Home still work.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE
        )
        // The scan still works without the cover, so a refused window is not an error.
        if (runCatching { windows.addView(root, layout) }.isSuccess) {
            view = root
            status = line
        }
    }

    fun checking(app: String) {
        status?.text = if (mr) "$app तपासत आहे…" else "Checking $app…"
    }

    fun hide() {
        view?.let { runCatching { windows.removeViewImmediate(it) } }
        view = null
        status = null
    }

    private fun params(top: Int) = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = top }

    companion object {
        private const val MARKER = "Logix fare comparison in progress"
        private val INK = Color.rgb(11, 16, 32)
        private val MUTED = Color.rgb(71, 85, 105)
        private val TEAL = Color.rgb(15, 118, 110)

        /** Touching the cover briefly makes it the active window. That is not the user leaving. */
        fun isCover(root: AccessibilityNodeInfo?): Boolean = root?.contentDescription?.toString() == MARKER
    }
}
