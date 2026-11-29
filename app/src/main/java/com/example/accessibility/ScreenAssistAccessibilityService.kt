package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.pm.PackageManager
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.content.Intent
import android.util.Log
import android.widget.TextView
import android.widget.Toast
import com.example.MainActivity

private const val TAG = "MaimScreenAssist"
private const val MAX_CAPTURED_CHARS = 4_000
private const val MAX_VISITED_NODES = 120

class ScreenAssistAccessibilityService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private var bubble: TextView? = null
    private var currentExternalPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val eventPackage = event?.packageName?.toString() ?: return
        if (eventPackage == packageName) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                currentExternalPackage = null
                removeBubble()
            }
            return
        }
        if (eventPackage.startsWith("com.android.systemui") ||
            eventPackage.contains("inputmethod", ignoreCase = true)
        ) return

        currentExternalPackage = eventPackage
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED,
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED,
            AccessibilityEvent.TYPE_WINDOWS_CHANGED -> showBubble()
        }
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        removeBubble()
        super.onDestroy()
    }

    private fun showBubble() {
        if (bubble != null || !::windowManager.isInitialized) return
        val view = TextView(this).apply {
            text = "M"
            textSize = 20f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            contentDescription = "MAIM: review the current app screen"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(0, 220, 245))
                setStroke(2, Color.WHITE)
            }
            elevation = 12f
            isClickable = true
            isFocusable = false
            setOnClickListener { openMaimWithScreenContext() }
        }
        val layoutParams = WindowManager.LayoutParams(
            dp(56),
            dp(56),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = dp(10)
        }
        try {
            windowManager.addView(view, layoutParams)
            bubble = view
        } catch (error: WindowManager.BadTokenException) {
            Log.w(TAG, "Unable to show the screen helper bubble.", error)
        }
    }

    private fun openMaimWithScreenContext() {
        val sourcePackage = currentExternalPackage ?: return
        val root = rootInActiveWindow
        if (root?.packageName?.toString() != sourcePackage) {
            bubble?.contentDescription =
                "MAIM could not read this screen. Return to the app page and try again."
            Toast.makeText(this, "MAIM could not read this app screen.", Toast.LENGTH_SHORT).show()
            return
        }
        val screenText = readVisibleText(root)
        if (screenText.isBlank()) {
            bubble?.contentDescription =
                "MAIM could not read this screen. Try a page with visible text."
            Toast.makeText(this, "No accessible screen text found.", Toast.LENGTH_SHORT).show()
            return
        }

        val appName = try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(sourcePackage, 0)
            ).toString()
        } catch (error: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Could not resolve app label for $sourcePackage.", error)
            sourcePackage
        }
        ScreenAssistHandoff.capture(
            ScreenAssistSnapshot(
                packageName = sourcePackage,
                appName = appName,
                visibleText = screenText,
                researchTopic = null
            )
        )
        removeBubble()
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
        )
    }

    private fun readVisibleText(root: AccessibilityNodeInfo): String {
        val output = StringBuilder()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        val seen = HashSet<String>()

        while (queue.isNotEmpty() && visited < MAX_VISITED_NODES &&
            output.length < MAX_CAPTURED_CHARS
        ) {
            val node = queue.removeFirst()
            visited++
            if (!node.isPassword && !node.isEditable) {
                listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                    .map { it.trim() }
                    .filter { it.length >= 2 && seen.add(it) }
                    .forEach { text ->
                        if (output.length < MAX_CAPTURED_CHARS) {
                            if (output.isNotEmpty()) output.append('\n')
                            output.append(text.take(MAX_CAPTURED_CHARS - output.length))
                        }
                    }
            }
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let(queue::addLast)
            }
        }
        return output.toString().trim()
    }

    private fun removeBubble() {
        bubble?.let { view ->
            if (::windowManager.isInitialized) {
                try {
                    windowManager.removeView(view)
                } catch (error: IllegalArgumentException) {
                    Log.w(TAG, "The MAIM helper bubble was already detached.", error)
                }
            }
        }
        bubble = null
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
