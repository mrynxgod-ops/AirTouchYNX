package com.airtouch.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.Toast
import kotlin.math.abs

class NotchAccessibilityService : AccessibilityService() {
    private lateinit var windowManager: WindowManager
    private var touchView: View? = null
    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var downAt = 0L
    private var longTriggered = false
    private var pendingSingle: Runnable? = null
    private var longPressRunnable: Runnable? = null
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
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            isClickable = true
            setOnTouchListener { _, event -> handleTouch(event); true }
        }
        val params = WindowManager.LayoutParams(
            (76 * density).toInt(), (42 * density).toInt(),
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
                longPressRunnable = Runnable {
                    if (downAt != 0L && !longTriggered) {
                        longTriggered = true
                        pendingSingle?.let { handler.removeCallbacks(it); pendingSingle = null }
                        runMappedAction("long")
                    }
                }
                handler.postDelayed(longPressRunnable!!, android.view.ViewConfiguration.getLongPressTimeout().toLong())
            }
            MotionEvent.ACTION_UP -> {
                longPressRunnable?.let { handler.removeCallbacks(it) }
                longPressRunnable = null
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                downAt = 0L
                if (longTriggered) return
                if (abs(dx) > 28 * resources.displayMetrics.density && abs(dx) > abs(dy)) {
                    pendingSingle?.let { handler.removeCallbacks(it); pendingSingle = null }
                    runMappedAction(if (dx < 0) "left" else "right")
                } else {
                    if (pendingSingle != null) {
                        pendingSingle?.let { handler.removeCallbacks(it) }
                        pendingSingle = null
                        runMappedAction("double")
                    } else {
                        val singleAction = Runnable {
                            pendingSingle = null
                            runMappedAction("single")
                        }
                        pendingSingle = singleAction
                        handler.postDelayed(singleAction, android.view.ViewConfiguration.getDoubleTapTimeout().toLong())
                    }
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                longPressRunnable?.let { handler.removeCallbacks(it) }
                longPressRunnable = null
                downAt = 0L
            }
        }
    }

    private fun runMappedAction(gesture: String) {
        val action = getSharedPreferences("airtouch", Context.MODE_PRIVATE).getString(gesture, "none") ?: "none"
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
            Toast.makeText(this, "Action unavailable. Check AirTouch permissions.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun toggleTorch() {
        val manager = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull { id ->
            manager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return
        torchOn = !torchOn
        manager.setTorchMode(cameraId, torchOn)
    }

    private fun dispatchMediaKey() {
        val audio = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        touchView?.let { try { windowManager.removeView(it) } catch (_: Exception) {} }
        touchView = null
        super.onDestroy()
    }
}
