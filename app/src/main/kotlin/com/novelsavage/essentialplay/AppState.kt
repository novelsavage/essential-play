package com.novelsavage.essentialplay

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class KeyBinding(
    val keyCode: Int,
    val scanCode: Int,
    val label: String,
) {
    fun matches(eventKeyCode: Int, eventScanCode: Int): Boolean {
        return if (keyCode != KeyEvent.KEYCODE_UNKNOWN) {
            eventKeyCode == keyCode && (scanCode == 0 || eventScanCode == 0 || eventScanCode == scanCode)
        } else {
            scanCode != 0 && eventScanCode == scanCode
        }
    }
}

object AppState {
    private const val PREFS_NAME = "essential_play_prefs"
    private const val KEY_CODE = "key_code"
    private const val KEY_SCAN_CODE = "scan_code"
    private const val KEY_LABEL = "key_label"
    private const val KEY_HAPTICS = "haptics_enabled"

    @Volatile
    private var loaded = false

    private val _serviceConnected = MutableStateFlow(false)
    val serviceConnected: StateFlow<Boolean> = _serviceConnected.asStateFlow()

    private val _isLearningKey = MutableStateFlow(false)
    val isLearningKey: StateFlow<Boolean> = _isLearningKey.asStateFlow()

    private val _binding = MutableStateFlow<KeyBinding?>(null)
    val binding: StateFlow<KeyBinding?> = _binding.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _lastStatus = MutableStateFlow<String?>(null)
    val lastStatus: StateFlow<String?> = _lastStatus.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val p = prefs(context)
            if (p.contains(KEY_CODE) || p.contains(KEY_SCAN_CODE)) {
                val code = p.getInt(KEY_CODE, KeyEvent.KEYCODE_UNKNOWN)
                val scan = p.getInt(KEY_SCAN_CODE, 0)
                val label = p.getString(KEY_LABEL, null) ?: buildKeyLabel(code, scan)
                _binding.value = KeyBinding(code, scan, label)
            } else {
                // Nothing Phone (3a) Essential Key の実測値を初期値に設定
                _binding.value = KeyBinding(
                    keyCode = KeyEvent.KEYCODE_UNKNOWN,
                    scanCode = 250,
                    label = "Essential Key (scan=250)",
                )
            }
            _hapticsEnabled.value = p.getBoolean(KEY_HAPTICS, true)
            loaded = true
        }
    }

    fun setServiceConnected(connected: Boolean) {
        _serviceConnected.value = connected
    }

    fun startKeyLearning() {
        _isLearningKey.value = true
        _lastStatus.value = "割り当てたい物理キーを押してください"
    }

    fun cancelKeyLearning() {
        _isLearningKey.value = false
        _lastStatus.value = null
    }

    fun saveKeyBinding(context: Context, binding: KeyBinding) {
        prefs(context).edit()
            .putInt(KEY_CODE, binding.keyCode)
            .putInt(KEY_SCAN_CODE, binding.scanCode)
            .putString(KEY_LABEL, binding.label)
            .apply()
        _binding.value = binding
        _isLearningKey.value = false
        _lastStatus.value = "登録しました: ${binding.label}"
    }

    fun clearKeyBinding(context: Context) {
        prefs(context).edit()
            .remove(KEY_CODE)
            .remove(KEY_SCAN_CODE)
            .remove(KEY_LABEL)
            .apply()
        _binding.value = null
        _isLearningKey.value = false
        _lastStatus.value = "登録を解除しました"
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HAPTICS, enabled).apply()
        _hapticsEnabled.value = enabled
    }

    fun setLastStatus(message: String) {
        _lastStatus.value = message
    }

    fun buildKeyLabel(keyCode: Int, scanCode: Int): String {
        return if (keyCode == KeyEvent.KEYCODE_UNKNOWN) {
            "scan=$scanCode"
        } else {
            "${KeyEvent.keyCodeToString(keyCode)} (scan=$scanCode)"
        }
    }
}
