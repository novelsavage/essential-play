package com.novelsavage.essentialplay

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class MediaAction(
    val id: String,
    val label: String,
    val keyCode: Int?,
    val hapticDurationMs: Long,
) {
    PLAY_PAUSE("play_pause", "再生 / 一時停止", KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, 25L),
    NEXT("next", "次の曲", KeyEvent.KEYCODE_MEDIA_NEXT, 32L),
    PREVIOUS("previous", "前の曲 / 先頭", KeyEvent.KEYCODE_MEDIA_PREVIOUS, 40L),
    REWIND("rewind", "巻き戻し", KeyEvent.KEYCODE_MEDIA_REWIND, 32L),
    FAST_FORWARD("fast_forward", "早送り", KeyEvent.KEYCODE_MEDIA_FAST_FORWARD, 32L),
    NONE("none", "なし", null, 0L);

    companion object {
        fun fromId(id: String?, fallback: MediaAction): MediaAction {
            if (id == null) return fallback
            return entries.firstOrNull { it.id == id } ?: fallback
        }
    }
}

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
    private const val KEY_MULTI_CLICK_TIMEOUT_MS = "multi_click_timeout_ms"
    private const val KEY_SINGLE_ACTION = "single_action"
    private const val KEY_DOUBLE_ACTION = "double_action"
    private const val KEY_TRIPLE_ACTION = "triple_action"

    const val MIN_TIMEOUT_MS = 150L
    const val MAX_TIMEOUT_MS = 800L
    const val DEFAULT_TIMEOUT_MS = 400L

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

    private val _multiClickTimeoutMs = MutableStateFlow(DEFAULT_TIMEOUT_MS)
    val multiClickTimeoutMs: StateFlow<Long> = _multiClickTimeoutMs.asStateFlow()

    private val _singleAction = MutableStateFlow(MediaAction.PLAY_PAUSE)
    val singleAction: StateFlow<MediaAction> = _singleAction.asStateFlow()

    private val _doubleAction = MutableStateFlow(MediaAction.NEXT)
    val doubleAction: StateFlow<MediaAction> = _doubleAction.asStateFlow()

    private val _tripleAction = MutableStateFlow(MediaAction.PREVIOUS)
    val tripleAction: StateFlow<MediaAction> = _tripleAction.asStateFlow()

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
            _multiClickTimeoutMs.value = p.getLong(KEY_MULTI_CLICK_TIMEOUT_MS, DEFAULT_TIMEOUT_MS)
                .coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)
            _singleAction.value = MediaAction.fromId(p.getString(KEY_SINGLE_ACTION, null), MediaAction.PLAY_PAUSE)
            _doubleAction.value = MediaAction.fromId(p.getString(KEY_DOUBLE_ACTION, null), MediaAction.NEXT)
            _tripleAction.value = MediaAction.fromId(p.getString(KEY_TRIPLE_ACTION, null), MediaAction.PREVIOUS)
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

    fun setMultiClickTimeoutMs(context: Context, timeoutMs: Long) {
        val clamped = timeoutMs.coerceIn(MIN_TIMEOUT_MS, MAX_TIMEOUT_MS)
        prefs(context).edit().putLong(KEY_MULTI_CLICK_TIMEOUT_MS, clamped).apply()
        _multiClickTimeoutMs.value = clamped
    }

    fun setActionForClickCount(context: Context, clickCount: Int, action: MediaAction) {
        val key = when (clickCount) {
            1 -> KEY_SINGLE_ACTION
            2 -> KEY_DOUBLE_ACTION
            3 -> KEY_TRIPLE_ACTION
            else -> return
        }
        prefs(context).edit().putString(key, action.id).apply()
        when (clickCount) {
            1 -> _singleAction.value = action
            2 -> _doubleAction.value = action
            3 -> _tripleAction.value = action
        }
        _lastStatus.value = "${clickCount}回押しを「${action.label}」に変更しました"
    }

    fun actionForClickCount(clickCount: Int): MediaAction = when (clickCount) {
        1 -> _singleAction.value
        2 -> _doubleAction.value
        3 -> _tripleAction.value
        else -> MediaAction.NONE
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
