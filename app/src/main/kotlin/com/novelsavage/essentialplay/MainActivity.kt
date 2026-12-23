package com.novelsavage.essentialplay

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToLong

private val BgBlack = Color(0xFF000000)
private val CardDark = Color(0xFF141414)
private val MenuDark = Color(0xFF1F1F1F)
private val BorderDim = Color(0xFF2B2B2B)
private val AccentRed = Color(0xFFD71921)
private val TextPrimary = Color(0xFFF5F5F5)
private val TextMuted = Color(0xFF8E8E93)
private val OkGreen = Color(0xFF34C759)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppState.ensureLoaded(this)
        setContent {
            EssentialPlayScreen(
                onOpenAccessibilitySettings = {
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                onToggleLearning = { isLearning ->
                    if (isLearning) {
                        AppState.cancelKeyLearning()
                    } else {
                        AppState.startKeyLearning()
                    }
                },
                onClearKey = { AppState.clearKeyBinding(this) },
                onToggleHaptics = { AppState.setHapticsEnabled(this, it) },
                onChangeTimeoutMs = { AppState.setMultiClickTimeoutMs(this, it) },
                onSelectAction = { clickCount, action ->
                    AppState.setActionForClickCount(this, clickCount, action)
                },
                onTestAction = { clickCount, action ->
                    if (action == MediaAction.NONE) {
                        AppState.setLastStatus("${clickCount}回押しは「なし」に設定されています")
                    } else {
                        EssentialMediaAccessibilityService.performAction(this, action)
                        AppState.setLastStatus("テスト送信しました（${action.label}）")
                    }
                },
            )
        }
    }
}

@Composable
private fun EssentialPlayScreen(
    onOpenAccessibilitySettings: () -> Unit,
    onToggleLearning: (Boolean) -> Unit,
    onClearKey: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onChangeTimeoutMs: (Long) -> Unit,
    onSelectAction: (Int, MediaAction) -> Unit,
    onTestAction: (Int, MediaAction) -> Unit,
) {
    val serviceConnected by AppState.serviceConnected.collectAsStateWithLifecycle()
    val isLearning by AppState.isLearningKey.collectAsStateWithLifecycle()
    val binding by AppState.binding.collectAsStateWithLifecycle()
    val haptics by AppState.hapticsEnabled.collectAsStateWithLifecycle()
    val timeoutMs by AppState.multiClickTimeoutMs.collectAsStateWithLifecycle()
    val singleAction by AppState.singleAction.collectAsStateWithLifecycle()
    val doubleAction by AppState.doubleAction.collectAsStateWithLifecycle()
    val tripleAction by AppState.tripleAction.collectAsStateWithLifecycle()
    val lastStatus by AppState.lastStatus.collectAsStateWithLifecycle()

    val hasMultiClick = doubleAction != MediaAction.NONE || tripleAction != MediaAction.NONE

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BgBlack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "ESSENTIAL PLAY",
                    color = TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                )
                Text(
                    text = "Essential Key のマルチクリックを自由に割り当て",
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            }

            // 1. ユーザー補助サービス状態
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(if (serviceConnected) OkGreen else AccentRed),
                        )
                        Text(
                            text = if (serviceConnected) "ユーザー補助: 有効" else "ユーザー補助: 無効",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenAccessibilitySettings,
                        shape = RoundedCornerShape(999.dp),
                    ) {
                        Text(
                            text = "設定を開く",
                            color = TextPrimary,
                            fontSize = 12.sp,
                        )
                    }
                }
            }

            // 2. クリック回数ごとの機能割り当て
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "クリック割り当て",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    ActionPickerRow(
                        label = "1回押し",
                        selected = singleAction,
                        onSelect = { onSelectAction(1, it) },
                    )
                    ActionPickerRow(
                        label = "2回押し",
                        selected = doubleAction,
                        onSelect = { onSelectAction(2, it) },
                    )
                    ActionPickerRow(
                        label = "3回押し",
                        selected = tripleAction,
                        onSelect = { onSelectAction(3, it) },
                    )
                }
            }

            // 3. 確定待ち時間 (ms)
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "確定待ち時間",
                            color = TextMuted,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "$timeoutMs ms",
                                color = if (hasMultiClick) TextPrimary else TextMuted,
                                fontSize = 16.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                            )
                            if (timeoutMs != AppState.DEFAULT_TIMEOUT_MS) {
                                TextButton(onClick = { onChangeTimeoutMs(AppState.DEFAULT_TIMEOUT_MS) }) {
                                    Text(
                                        text = "400ms",
                                        color = AccentRed,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }
                    Slider(
                        value = timeoutMs.toFloat(),
                        onValueChange = { raw ->
                            val snapped = ((raw / 25f).roundToLong() * 25L)
                                .coerceIn(AppState.MIN_TIMEOUT_MS, AppState.MAX_TIMEOUT_MS)
                            onChangeTimeoutMs(snapped)
                        },
                        valueRange = AppState.MIN_TIMEOUT_MS.toFloat()..AppState.MAX_TIMEOUT_MS.toFloat(),
                        enabled = hasMultiClick,
                        colors = SliderDefaults.colors(
                            thumbColor = TextPrimary,
                            activeTrackColor = AccentRed,
                            inactiveTrackColor = BorderDim,
                            disabledThumbColor = TextMuted,
                            disabledActiveTrackColor = BorderDim,
                        ),
                    )
                    Text(
                        text = if (hasMultiClick) {
                            "短いほど反応が速く、長いほど連続押ししやすくなります。有効な最大回数に達すると待たずに即実行します。"
                        } else {
                            "2回・3回押しが両方「なし」のため、単押しは待ち時間ゼロで即反応します。"
                        },
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                }
            }

            // 4. キー登録
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "割り当てキー",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = when {
                            isLearning -> "物理キーを押して登録..."
                            binding != null -> binding!!.label
                            else -> "未登録"
                        },
                        color = if (isLearning) AccentRed else TextPrimary,
                        fontSize = 16.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onToggleLearning(isLearning) },
                            modifier = Modifier.weight(1f),
                            enabled = serviceConnected,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLearning) CardDark else AccentRed,
                                contentColor = TextPrimary,
                            ),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(text = if (isLearning) "キャンセル" else "キーを学習")
                        }
                        if (binding != null && !isLearning) {
                            OutlinedButton(
                                onClick = onClearKey,
                                shape = RoundedCornerShape(999.dp),
                            ) {
                                Text(text = "解除", color = TextMuted)
                            }
                        }
                    }
                }
            }

            // 5. 触覚フィードバック
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "触覚フィードバック",
                        color = TextPrimary,
                        fontSize = 15.sp,
                    )
                    Switch(
                        checked = haptics,
                        onCheckedChange = onToggleHaptics,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = TextPrimary,
                            checkedTrackColor = AccentRed,
                        ),
                    )
                }
            }

            // 6. テスト送信（現在の割り当てに連動）
            SectionCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "テスト送信",
                        color = TextMuted,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TestPillButton(
                            title = "1回",
                            enabled = singleAction != MediaAction.NONE,
                            modifier = Modifier.weight(1f),
                            onClick = { onTestAction(1, singleAction) },
                        )
                        TestPillButton(
                            title = "2回",
                            enabled = doubleAction != MediaAction.NONE,
                            modifier = Modifier.weight(1f),
                            onClick = { onTestAction(2, doubleAction) },
                        )
                        TestPillButton(
                            title = "3回",
                            enabled = tripleAction != MediaAction.NONE,
                            modifier = Modifier.weight(1f),
                            onClick = { onTestAction(3, tripleAction) },
                        )
                    }
                }
            }

            if (lastStatus != null) {
                Text(
                    text = lastStatus!!,
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "画面の読み取り・通信・録音は一切行いません。",
                color = TextMuted,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun ActionPickerRow(
    label: String,
    selected: MediaAction,
    onSelect: (MediaAction) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 15.sp,
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = selected.label,
                    color = if (selected == MediaAction.NONE) TextMuted else TextPrimary,
                    fontSize = 12.sp,
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(MenuDark),
            ) {
                MediaAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = action.label,
                                color = if (action == selected) AccentRed else TextPrimary,
                                fontSize = 14.sp,
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(action)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TestPillButton(
    title: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = title,
            color = if (enabled) TextPrimary else TextMuted,
            fontSize = 13.sp,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardDark)
            .border(1.dp, BorderDim, RoundedCornerShape(20.dp))
            .padding(18.dp),
    ) {
        content()
    }
}
