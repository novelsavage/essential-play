# Essential Play

Nothing Phone (3a) の物理 **Essential Key** を、遅延ゼロの **メディア再生／一時停止ボタン** に割り当てる超軽量 Android アプリです。

## 特徴

- **単押し・即反応**: Essential Key を押した瞬間に `AudioManager.dispatchMediaKeyEvent` で `KEYCODE_MEDIA_PLAY_PAUSE` を送信します（ダブルタップ待ちによる遅延なし）。
- **最小構成・プライバシー配慮**: 使用する権限は `VIBRATE` とユーザー補助（`flagRequestFilterKeyEvents`）のみ。画面内容の読み取り・録音・ネットワーク通信は一切行いません。
- **Nothing Phone (3a) 初期値内蔵**: 実測値（`keyCode=0` / `KEYCODE_UNKNOWN`, `scanCode=250`）を初期値として持っているため、導入後すぐに使えます（アプリ内の「キーを学習」で変更可能）。
- **アダプティブアイコン & モノクロ対応**: Nothing Phone (3a) 側面のボタン比率を反映したピュアブラック × Nothing Red アイコン（Android 13+ テーマアイコン対応）。

## 仕様

| 項目 | 内容 |
| :--- | :--- |
| パッケージ名 | `com.novelsavage.essentialplay` |
| 対象 OS | Android 10+ (`minSdk 29`, `targetSdk 35`) |
| 対象キー（初期値） | `keyCode=0`, `scanCode=250` |
| 送信イベント | `KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE` (`ACTION_DOWN` → `ACTION_UP`) |
| 触覚フィードバック | 押下時に `25ms` のバイブレーション（ON/OFF 可能） |
| 設定保存 | `SharedPreferences` (`essential_play_prefs`) |

## 複数メディアアプリが重なったときの挙動

Bluetooth イヤホンの再生／一時停止ボタンと同じ仕組みで、Android の `MediaSession` が対象アプリを自動選択します。

- 基本は **最後に再生・操作したアプリ**（アクティブなメディアセッション）が反応します。
- どちらも停止中の場合は、直前に聴いていた音楽アプリ（Spotify 等）が再開されることが多いです（アプリ側の仕様依存）。

## ロック画面 / 画面オフ時の挙動

- **ロック画面（画面オン）**: そのまま動作します。
- **画面オフ（スリープ中）**: アプリ側では画面状態を制限していません。OS がスリープ中に `AccessibilityService.onKeyEvent()` へキーイベントを渡すかどうか（端末仕様）に依存します。

## セットアップ（Nothing Phone (3a)）

### 1. ビルド & インストール

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### 2. 純正 Essential パッケージの無効化（任意・未実施の場合）

```bash
adb shell pm disable-user --user 0 com.nothing.ntessentialspace
adb shell pm disable-user --user 0 com.nothing.ntessentialrecorder
```

元に戻す場合：

```bash
adb shell pm enable --user 0 com.nothing.ntessentialspace
adb shell pm enable --user 0 com.nothing.ntessentialrecorder
```

### 3. ユーザー補助を有効化

1. アプリを開き **「設定を開く」** をタップ
2. **「Essential Play」** を **ON** にする
   - 「制限された設定」で有効化できない場合は、先に *設定 → アプリ → Essential Play → 右上メニュー「⋮」→「制限付き設定を許可」* を実行してください。
