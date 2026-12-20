package com.novelsavage.essentialplay

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class EssentialMediaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        AppState.ensureLoaded(this)
        AppState.setServiceConnected(true)
    }

    override fun onUnbind(intent: Intent?): Boolean {
        AppState.setServiceConnected(false)
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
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
            toggleMediaPlayPause(this)
            AppState.setLastStatus("再生 / 一時停止を送信しました")
        }
        // DOWN/UP ともに消費して他アプリへの誤動作を防ぐ
        return true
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
        fun toggleMediaPlayPause(context: Context) {
            val audioManager = context.getSystemService(AudioManager::class.java) ?: return
            val eventTime = SystemClock.uptimeMillis()
            val down = KeyEvent(
                eventTime,
                eventTime,
                KeyEvent.ACTION_DOWN,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                0,
            )
            val up = KeyEvent(
                eventTime,
                eventTime,
                KeyEvent.ACTION_UP,
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                0,
            )
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
            if (AppState.hapticsEnabled.value) {
                vibrate(context, 25L)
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
