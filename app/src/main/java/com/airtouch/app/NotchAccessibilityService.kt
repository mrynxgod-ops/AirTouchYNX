package com.airtouch.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.graphics.PixelFormat
import android.graphics.Color
import android.widget.FrameLayout
import android.widget.Toast

class NotchAccessibilityService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private var touchView: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var longTriggered = false
    private var pendingSingle: Runnable? = null
    private var torchOn = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showTouchZone()
    }

    private fun showTouchZone() {
        if (touchView != null) return
        val density = resources.displayMetrics.density
        val view = FrameLayout(this).apply {
            // Transparent hit target; no camera feed or camera recording is used.
            setBackgroundColor(Color.TRANSPARENT)
            isClickable = true
            setOnTouchListener { _, event -> handleTouch(event); true }
        }
        val width = (76 * density).toInt()
        val height = (42 * density).toInt()
        val params = WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = 0
        }
        try {
            windowManager.addView(view, params)
            touchView = view
        } catch (_: Exception) {
            Toast.makeText(this, "AirTouch could not create the notch touch zone", Toast.LENGTH_LONG).show()
        }
    }

    private fun handleTouch(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                downAt = SystemClock.elapsedRealtime()
                longTriggered = false
                handler.postDelayed({
                    if (downAt != 0L && !longTriggered) {
                        longTriggered = true
                        runMappedAction("long")
                    }
                }, android.view.ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacksAndMessages(null)
                if (event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    downAt = 0L
                    return
                }
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val elapsed = SystemClock.elapsedRealtime() - downAt
                downAt = 0L
                if (longTriggered) return
                if (kotlin.math.abs(dx) > 28 * resources.displayMetrics.density && kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                    runMappedAction(if (dx < 0) "left" else "right")
                } else {
                    val doubleTap = Runnable { runMappedAction("single") }
                    pendingSingle?.let {
                        handler.removeCallbacks(it)
                        pendingSingle = null
                        runMappedAction("double")
                    } ?: run {
                        pendingSingle = doubleTap
                        handler.postDelayed(doubleTap, android.view.ViewConfiguration.getDoubleTapTimeout().toLong())
                    }
                }
            }
        }
    }

    private fun runMappedAction(gesture: String) {
        val key = when (gesture) {
            "single" -> "single"
            "double" -> "double"
            "long" -> "long"
            "left" -> "left"
            else -> "right"
        }
        val action = getSharedPreferences("airtouch", Context.MODE_PRIVATE).getString(key, "none") ?: "none"
        try {
            when (action) {
                "torch" -> toggleTorch()
                "screenshot" -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
                "home" -> performGlobalAction(GLOBAL_ACTION_HOME)
                "back" -> performGlobalAction(GLOBAL_ACTION_BACK)
                "recents" -> performGlobalAction(GLOBAL_ACTION_RECENTS)
                "media" -> dispatchMediaKey()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Action not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleTorch() {
        val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        torchOn = !torchOn
        manager.setTorchMode(cameraId, torchOn)
    }

    private fun dispatchMediaKey() {
        val down = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        val up = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        val audio = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        audio.dispatchMediaKeyEvent(down)
        audio.dispatchMediaKeyEvent(up)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        pendingSingle?.let { handler.removeCallbacks(it) }
        touchView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        touchView = null
        super.onDestroy()
    }
}
