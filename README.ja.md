# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

**勤務時間 · 時給 · 週休手当カレンダー** — お店・アルバイト向けの超シンプル給与計算機（pure-Java Android アプリ、minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal アイコン">

PayCal は **Naver カレンダーのように見やすい月間カレンダー**に勤務を記録し、韓国の 2026・2027 年最低賃金、法定休日、
労働基準法の週休手当（주휴수당）・時間外・深夜・休日割増、3.3% または四大保険の控除を計算して、推定手取り額まで表示します。

現在のバージョン：**v0.0.1**（`versionCode 1`）· パッケージ `dev.warage.paycal` · ライセンス GPL-3.0-only

## タブとセクション

| タブ | セクション | 内容 |
| --- | --- | --- |
| **캘린더（カレンダー）** | 今日 · 今月サマリー · 月間カレンダー · `WEEKS` · `QUICK ADD` | 日〜土の月間グリッド。**日曜・法定休日は赤い日付**、**土曜は青**、**今日は塗りつぶしの丸**。セル内に休日名（`삼일절`、`대체·삼일절`、`추석`…）と勤務先の色バー付きシフトチップ（`6h`）、その日の推定額（`6.5만`）。サマリーカードに今月の推定手取り・総勤務時間・週休手当・勤務日数。週ごとのサマリーチップ。日付を押すと不透明ダイアログ（シフト編集・削除、`+ 근무 추가`、今日なら `지금 출근/퇴근`）。テンプレートのワンタップ登録、出退勤タイマー。 |
| **급여·통계（給与・統計）** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 精算月・勤務先フィルター別の精算サマリー（税込・推定手取り・控除額・日数/時間）、項目別明細（基本給・週休手当・時間外・深夜・休日割増・食事代・欠勤控除・控除）、勤務先別集計、週別週休手当表（15 時間充足・皆勤・金額）、CSV 給与明細のコピー/保存、JSON バックアップのコピー/保存/復元。 |
| **근무지·설정（勤務先・設定）** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 書類写真の添付＋貼り付け文字の自動入力（下記）、複数勤務先の管理（色・時給・休憩・5 人以上・週休手当・税控除方式・精算開始日・食事代・欠勤控除）、シフトテンプレート、出退勤タイマー、テーマ（ダーク/ライト/自動）、Liquid Glass スライダー 2 本、アプリアイコン 5 種、アプリ内更新。 |

## 書類スキャン · 自動入力（v0.0.1 の範囲を正直に）

- **v0.0.1 には写真の文字認識（OCR）はありません。** `사진 촬영`（カメラ）/ `사진 선택`（ギャラリー）で給与明細や
  労働契約書の写真をアプリ内に添付できます（アプリ専用、外部送信なし）。アプリ内に「사진 인식(OCR)은 v0.0.2에서 연결됩니다」と
  明記しています。オンデバイス OCR / Vision エンジンは v0.0.2 で接続予定です。
- **今すぐ使える自動入力**：iPhone のライブテキストや Galaxy のテキスト抽出でコピーした給与明細・契約書の文字を
  `[글자 붙여넣기로 자동 기입]` に貼り付けると、pure-Java の韓国語パーサー（`DocumentParser.java`）が
  事業所名・時給・月給・基本給・週休手当・時間外/深夜/休日手当・食事代・国民年金/健康保険/長期療養/雇用保険・
  所得税/地方所得税/3.3%・控除合計・手取り額・勤務時間（日またぎ含む）・勤務曜日・休憩時間・支給日・精算開始日・
  5 人以上かどうかを読み取り、**不透明なプレビュー・確認ダイアログ**に埋め込みます。
- 書類にない値は**推測しません**。月給だけの場合は `月給 ÷ 209 時間` で時給を逆算し、その事実を表示します。
  値を確認・修正して `[반영]` を押すまで保存されません。

## 検証済みの法定数値（公式出典）

| 項目 | 値 | 出典 |
| --- | --- | --- |
| 2026 年最低賃金 | **10,320 ウォン/時間** · 月換算 2,156,880 ウォン（209 時間） | 雇用労働部告示 第 2025-47 号（2025-08-05） |
| 2027 年最低賃金 | **10,700 ウォン/時間** · 月換算 2,236,300 ウォン（209 時間） | 雇用労働部告示 第 2026-60 号（2026-08-05） |
| 国民年金（本人） | 4.75%（合計 9.5%） | 国民年金公団 / 4insure.or.kr |
| 健康保険（本人） | 3.595%（合計 7.19%） | 国民健康保険公団 2026 年保険料率通知 |
| 長期療養保険 | 健康保険料の 13.14%（賃金の 0.9448%） | 国民健康保険公団 |
| 雇用保険（本人） | 0.9%（失業給付） | 国民年金公団 / 4insure.or.kr |
| 3.3% 控除 | 所得税 3% + 地方所得税 0.3% | 所得税法 / 地方税法 |
| 休日 | 2026 年 22 日（振替 4）· 2027 年 24 日（振替 7） | 「官公署の休日に関する規定」大統領令 第 36290 号（2026-04-30 改正、**労働節・制憲節を休日に追加**）、2026-06-03 地方選挙日、暦要項 |

- 時給がその年の最低賃金を下回る場合、勤務先一覧・精算サマリー・シフト編集に案内が出ます（例：2027 年の勤務で時給
  10,320 ウォン →「2027 年最低時給 10,700 ウォンより 380 ウォン低い」）。
- 出典リンク、休日表、競合ベンチマーク（한눈 계산기、알바몬、알바천국、시급노트、WorkersNote など）は [docs/SOURCES.md](docs/SOURCES.md) にあります。

## 計算ルール

- **週休手当**（勤務先別・月〜日の 1 週間ごと・事業場規模は無関係）：週 15 時間以上かつ欠勤なし → `min(週勤務時間, 40h) ÷ 40 × 8h × 時給`。
  例：14 時間 54 分 → 0、15h → 30,960、20h → 41,280、24h → 49,536、22.5h → 46,440、45h → 上限 40h で 82,560。複数勤務先は**別々に**判定。
- **割増（常時 5 人以上の事業場のみ）**：時間外（1 日 8 時間・週 40 時間超）×0.5、深夜（22:00–06:00）×0.5、休日は 8 時間以内 ×0.5（1.5 倍）・8 時間超 ×1.0（2 倍）。5 人未満は割増なし。
- **控除**：なし / 3.3% / 四大保険（2026 年本人負担率）。各項目はウォン未満切捨て後に 10 ウォン未満切捨て。食事代は非課税として控除対象外。
- **精算開始日 1〜28**：1 なら 1 日〜月末、25 なら毎月 25 日〜翌月 24 日が 1 精算期間。

## ダウンロードとインストール

- リリース：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.1.apk` と `PayCal-0.0.1.apk.sha256`
- インストール前に SHA-256 を確認してください。署名：APK Signature Scheme v3 のみ（minSdk 28）。
- アプリ内 `[근무지 · 설정] → 앱 업데이트` が GitHub `WaraGe/PayCal` を確認し、SHA-256 検証後にのみインストーラーを開きます。

## 権限とプライバシー

- 権限は **2 つのみ**：`INTERNET`（更新確認）と `REQUEST_INSTALL_PACKAGES`（更新のインストール画面）。
- ストレージ・位置情報・連絡先・カメラ権限は要求しません。写真はシステムピッカー（`ACTION_OPEN_DOCUMENT`）またはアプリ専用キャプチャファイル（`ScanProvider`、`cache/scans/capture.jpg`）のみで扱い、外部送信しません。
- 記録・設定は端末内（`SharedPreferences`）だけに保存。バックアップ JSON は自分で書き出したファイル/文字でのみ移動します。

## ビルドとテスト

要件：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`・`d8`・`zipalign`・`apksigner`）。Gradle 不要。

```bash
./build.sh                 # → paycal-unsigned.apk（ANDROID_HOME か /workspace/.cache/toolchain/sdk を使用）
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（488 チェック）
```

署名（v3 のみ）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.1.apk paycal-unsigned.apk
```

リリース用キーストアはリポジトリ外 `/workspace/paycal-keystore/` にあります（`*.jks`・`keystore.env` はコミット禁止）。

## デザインルール

- **純粋なニュートラル単色背景のみ**：ライト `#F5F6F8`、ダーク `#0E1014`。グラデーション・オーブ・色付き背景なし。勤務先の色チップと休日の赤・土曜の青はカレンダーセルとバッジの中だけ。
- **Liquid Glass フレーム**：ドック `dock_glass_pct` とカード `card_glass_pct` の 2 本の独立スライダー（0% 不透明 → 100% 完全透明）、外側シャドウはガラスパスの外でクリップ。
- **すべてのダイアログは常に不透明**（`GlassOpacity.DIALOG_PERCENT = 0`）— 2 本のスライダーとは無関係。

## プロジェクト構成

```
AndroidManifest.xml        package dev.warage.paycal · 5 つの <activity-alias> ランチャーアイコン
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/paycal/
  MainActivity.java        3 タブ Liquid Glass UI（カレンダー · 給与/統計 · 勤務先/設定）
  PayRules.java            2026·2027 最低賃金、保険/3.3% 料率、定数（pure Java）
  Holiday.java             2026·2027 韓国の休日表（pure Java）
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   モデル
  PayCycle.java            精算開始日 1〜28、月〜日の週区間
  PayCalculator.java       週休手当 · 割増 · 控除 · 週別表（pure Java）
  CalendarGrid.java        月間グリッド（休日・今日・シフトチップ）
  Json.java / PayStore.java            JSON バックアップ/復元、保存、CSV 給与明細
  DocumentParser.java      韓国語の給与明細/契約書テキストパーサー（pure Java）
  ScanProvider.java        カメラ撮影用のアプリ専用 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   共通 Liquid Glass フレーム
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   アプリ内アップデーター（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  選択可能なランチャーアイコン 5 種
res/                       values(-night) colors/styles、ベクターアイコン、5 種 mipmap アイコン
tests/                     PayCalTest.java + run-tests.sh（488 チェック）
tools/make_icons.py        5 種アイコン生成スクリプト（PIL）
docs/SOURCES.md            公式出典・休日表・ベンチマーク記録
CHANGELOG.md               v0.0.1 変更履歴
```

## v0.0.1 で未検証の事項

- 実機（OPPO Pad Mini OPD2515 など）やエミュレーターでの画面描画・タッチ動作はこのビルド環境では検証していません（KVM なし）。488 チェックの JVM 単体テスト、ビルド、署名のみ確認済み。
- 狭いスマホ画面でのカレンダーセル密度（幅約 44dp に日付・休日・シフトチップ・給与）とタブレットでの余裕は実機確認が必要です。
- 写真の OCR は未実装（v0.0.2 予定）。カメラ撮影・ギャラリー選択・文字貼り付け解析は実装済み。
- 2028 年以降の休日と最低賃金は未告示のため未収録（最低賃金の案内は 2027 年の値を使用）。

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` をご覧ください。
