package com.novelsavage.essentialplay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class EssentialMediaAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var pendingClickCount = 0
    private val flushClicksRunnable = Runnable { flushPendingClicks() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppState.ensureLoaded(this)
        AppState.setServiceConnected(true)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        clearPendingClicks()
        AppState.setServiceConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        clearPendingClicks()
        AppState.setServiceConnected(false)
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 画面内容の読み取りは行わない
    }

    override fun onInterrupt() {
        // 不要
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        AppState.ensureLoaded(this)

        if (AppState.isLearningKey.value) {
            clearPendingClicks()
            if (isProtectedSystemKey(event.keyCode)) {
                return super.onKeyEvent(event)
            }
            if (event.action == KeyEvent.ACTION_DOWN) {
                val binding = KeyBinding(
                    keyCode = event.keyCode,
                    scanCode = event.scanCode,
                    label = AppState.buildKeyLabel(event.keyCode, event.scanCode),
                )
                AppState.saveKeyBinding(this, binding)
                vibrate(this, 40L)
            }
            return true
        }

        val binding = AppState.binding.value ?: return super.onKeyEvent(event)
        if (!binding.matches(event.keyCode, event.scanCode)) {
            return super.onKeyEvent(event)
        }

        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            handleEssentialKeyPress()
        }
        // DOWN/UP ともに消費して他アプリへの誤動作を防ぐ
        return true
    }

    private fun handleEssentialKeyPress() {
        handler.removeCallbacks(flushClicksRunnable)
        val maxActive = maxActiveClickCount()
        if (maxActive <= 1) {
            pendingClickCount = 0
            executeActionForClickCount(1)
            return
        }

        pendingClickCount += 1
        if (pendingClickCount >= maxActive) {
            // 有効な最大回数に達したら待たずに即座に実行
            val count = maxActive
            pendingClickCount = 0
            executeActionForClickCount(count)
            return
        }

        handler.postDelayed(flushClicksRunnable, AppState.multiClickTimeoutMs.value)
    }

    private fun flushPendingClicks() {
        val count = pendingClickCount
        pendingClickCount = 0
        if (count > 0) {
            executeActionForClickCount(count)
        }
    }

    private fun maxActiveClickCount(): Int {
        return when {
            AppState.tripleAction.value != MediaAction.NONE -> 3
            AppState.doubleAction.value != MediaAction.NONE -> 2
            else -> 1
        }
    }

    private fun executeActionForClickCount(count: Int) {
        val action = AppState.actionForClickCount(count)
        if (action == MediaAction.NONE) {
            AppState.setLastStatus("${count}回押し（なし）")
            return
        }
        performAction(this, action)
        AppState.setLastStatus("${count}回押し: ${action.label} を送信しました")
    }

    private fun clearPendingClicks() {
        handler.removeCallbacks(flushClicksRunnable)
        pendingClickCount = 0
    }

    private fun isProtectedSystemKey(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_BACK ||
            keyCode == KeyEvent.KEYCODE_HOME ||
            keyCode == KeyEvent.KEYCODE_APP_SWITCH ||
            keyCode == KeyEvent.KEYCODE_POWER ||
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
    }

    companion object {
        fun performAction(context: Context, action: MediaAction) {
            val keyCode = action.keyCode ?: return
            dispatchMediaKey(context, keyCode, action.hapticDurationMs)
        }

        private fun dispatchMediaKey(context: Context, keyCode: Int, hapticDurationMs: Long) {
            val audioManager = context.getSystemService(AudioManager::class.java) ?: return
            val eventTime = SystemClock.uptimeMillis()
            val down = KeyEvent(
                eventTime,
                eventTime,
                KeyEvent.ACTION_DOWN,
                keyCode,
                0,
            )
            val up = KeyEvent(
                eventTime,
                eventTime,
                KeyEvent.ACTION_UP,
                keyCode,
                0,
            )
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            if (AppState.hapticsEnabled.value && hapticDurationMs > 0L) {
                vibrate(context, hapticDurationMs)
            }
        }

        private fun vibrate(context: Context, durationMs: Long) {
            runCatching {
                val effect = VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.vibrate(effect)
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Vibrator::class.java)?.vibrate(effect)
                }
            }
        }
    }
}
