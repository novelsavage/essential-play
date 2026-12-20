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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val BgBlack = Color(0xFF000000)
private val CardDark = Color(0xFF141414)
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
                onTestPlayPause = {
                    EssentialMediaAccessibilityService.toggleMediaPlayPause(this)
                    AppState.setLastStatus("テスト送信しました（再生 / 一時停止）")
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
    onTestPlayPause: () -> Unit,
) {
    val serviceConnected by AppState.serviceConnected.collectAsStateWithLifecycle()
    val isLearning by AppState.isLearningKey.collectAsStateWithLifecycle()
    val binding by AppState.binding.collectAsStateWithLifecycle()
    val haptics by AppState.hapticsEnabled.collectAsStateWithLifecycle()
    val lastStatus by AppState.lastStatus.collectAsStateWithLifecycle()

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = BgBlack,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 48.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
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
                    text = "Essential Key → メディア再生 / 一時停止",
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

            // 2. キー登録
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

            // 3. 触覚フィードバック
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

            // 4. テスト送信
            OutlinedButton(
                onClick = onTestPlayPause,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = "テスト: 再生 / 一時停止を送信",
                    color = TextPrimary,
                    fontSize = 14.sp,
                )
            }

            if (lastStatus != null) {
                Text(
                    text = lastStatus!!,
                    color = TextMuted,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "画面の読み取り・通信・録音は一切行いません。",
                color = TextMuted,
                fontSize = 11.sp,
            )
        }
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
