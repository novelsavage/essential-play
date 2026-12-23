# Essential Play

Nothing Phone (3a) の物理 **Essential Key** に、メディア操作（再生／一時停止・次の曲・前の曲／先頭・巻き戻し・早送り）をマルチクリックで自由に割り当てられる超軽量 Android アプリです。

## 特徴

- **マルチクリック自由割り当て**: 1回・2回・3回押しのそれぞれに、`再生 / 一時停止`・`次の曲`・`前の曲 / 先頭`・`巻き戻し`・`早送り`・`なし` をアプリ上から設定できます。
- **確定待ち時間（`ms`）調整**: アプリ内のスライダーで `150ms〜800ms`（25ms 刻み、初期値 `400ms`）に調整できます。有効な最大クリック回数に達した場合は待たずに即実行し、2回・3回押しを両方「なし」にすれば単押しは遅延ゼロで即反応します。
- **最小構成・プライバシー配慮**: 使用する権限は `VIBRATE` とユーザー補助（`flagRequestFilterKeyEvents`）のみ。画面内容の読み取り・録音・ネットワーク通信は一切行いません。
- **Nothing Phone (3a) 初期値内蔵**: 実測値（`keyCode=0` / `KEYCODE_UNKNOWN`, `scanCode=250`）を初期値として持っているため、導入後すぐに使えます（アプリ内の「キーを学習」で変更可能）。
- **アダプティブアイコン & モノクロ対応**: Nothing Phone (3a) 側面のボタン比率を反映したピュアブラック × Nothing Red アイコン（Android 13+ テーマアイコン対応）。

## 仕様

| 項目 | 内容 |
| :--- | :--- |
| パッケージ名 | `com.novelsavage.essentialplay` |
| 対象 OS | Android 10+ (`minSdk 29`, `targetSdk 35`) |
| 対象キー（初期値） | `keyCode=0`, `scanCode=250` |
| 初期割り当て | 1回押し: `KEYCODE_MEDIA_PLAY_PAUSE`（再生 / 一時停止）<br>2回押し: `KEYCODE_MEDIA_NEXT`（次の曲）<br>3回押し: `KEYCODE_MEDIA_PREVIOUS`（前の曲 / 先頭） |
| 選べるアクション | 再生 / 一時停止・次の曲・前の曲 / 先頭・巻き戻し・早送り・なし |
| 確定待ち時間 | `150ms〜800ms`（25ms 刻み、初期値 `400ms`）※有効な最大回数に達すると即送信 |
| 触覚フィードバック | `25ms`（再生/停止）/ `32ms`（次の曲・早送り・巻き戻し）/ `40ms`（前の曲/先頭）、ON/OFF 可能 |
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
