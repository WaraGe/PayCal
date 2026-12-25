# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

**勤務時間 · 時給 · 週休手当カレンダー** — お店・アルバイト向けの超シンプル給与計算機（pure-Java Android アプリ、minSdk 28 / targetSdk 35）

<img src="docs/icon.png" width="120" alt="PayCal アイコン">

PayCal は **Naver カレンダーのように見やすい月間カレンダー**に勤務を記録し、韓国の 2026・2027 年最低賃金、法定休日、
労働基準法の週休手当（주휴수당）・時間外・深夜・休日割増、3.3% または四大保険の控除を計算して、推定手取り額まで表示します。

現在のバージョン：**v0.0.2**（`versionCode 2`）· パッケージ `dev.warage.paycal` · ライセンス GPL-3.0-only

## タブとセクション

| タブ | セクション | 内容 |
| --- | --- | --- |
| **캘린더（カレンダー）** | 今日 · 今月サマリー · 月間カレンダー · `WEEKS` · `QUICK ADD` | 日〜土の月間グリッド。**日曜・法定休日は赤い日付**、**土曜は青**、**今日は塗りつぶしの丸**。セル内に休日名（`삼일절`、`대체·삼일절`、`추석`…）と勤務先の色バー付きシフトチップ（`6h`）、その日の推定額（`6.5만`）。サマリーカードに今月の推定手取り・総勤務時間・週休手当・勤務日数・**前月比 ±ウォン バッジ**・**次の給料日 `D-N` / `지급일!` バッジ**。週ごとのサマリーチップ（月〜日の完全な週）。日付を押すと不透明ダイアログ（シフト編集・削除、`+ 근무 추가`、**先週の同じ曜日をコピー**、今日なら `지금 출근/퇴근`）。テンプレートのワンタップ登録、**曜日まとめて繰り返し登録（月〜金など、1・2・4・8週）**、出退勤タイマー。 |
| **급여·통계（給与・統計）** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 精算月・勤務先フィルター別の精算サマリー（税込・推定手取り・控除額・日数/時間）、項目別明細（基本給・週休手当・時間外・深夜・休日割増・食事代・欠勤控除・控除）、勤務先別集計、週別週休手当表（15 時間充足・皆勤・金額）、CSV 給与明細のコピー/保存、JSON バックアップのコピー/保存/復元。 |
| **근무지·설정（勤務先・設定）** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 書類写真の添付＋貼り付け文字の自動入力（下記）、写真添付＋端末標準の文字抽出でコピーした文書のクリップボード自動検知・共有インテント・パーサー自動入力（下記）、複数勤務先の管理（色・時給・休憩・5 人以上・週休手当・税控除方式・精算開始日・**給料日**・食事代・欠勤控除）、シフトテンプレート、出退勤タイマー、テーマ（ダーク/ライト/自動）、Liquid Glass スライダー 2 本、アプリアイコン 5 種、アプリ内更新。 |

## 書類スキャン · 自動入力（v0.0.2 の範囲を正直に）

- **v0.0.2 にも写真の文字をアプリ内ですぐ読む OCR エンジンはありません。** ML Kit 韓国語バンドル（推移依存 98 個・AndroidX/Play Services/Firebase、Play Services のない端末では制約）と Tesseract4Android（AAR 12.8 MB ＋ 韓国語モデル 1.7 MB fast / 12.5 MB best、実機精度は未検証）を検討し、pure `javac/d8` ビルド・最小権限・オフライン動作を守るため採用しませんでした（[docs/OCR_DECISION.md](docs/OCR_DECISION.md)）。
- **写真の添付はそのまま**：`사진 촬영` / `사진 선택` で給与明細・労働契約書の写真をアプリ内だけに保存します（外部送信なし）。アプリ内の **[사진에서 글자 복사하는 방법]** が、端末標準の文字抽出（Galaxy テキスト抽出・OPPO/ColorOS スマートテキスト・Google レンズ・iPhone ライブテキスト）でコピーする 4 ステップを案内します。
- **クリップボード自動検知**：端末標準の文字抽出でコピーして PayCal に戻ると、パーサーが 2 項目以上を読める文書文字をクリップボードから検知し、要約バナーと `[복사한 글자로 자동 기입]` を表示します。挨拶や 1 項目だけの文は無視します。他のアプリから文字を**共有**して PayCal を選ぶと（`ACTION_SEND text/plain`）貼り付け画面がすぐ開きます。権限追加なし。
- **韓国語パーサー強化**（`DocumentParser.java`）：事業所名・時給・月給・基本給・週休手当・時間外/深夜/休日手当・食事代・国民年金/健康保険/長期療養/雇用保険・所得税/地方所得税/3.3%・控除合計・手取り・勤務時間（日またぎ含む）・曜日・休憩・支給日・精算開始日・5 人以上かどうか。v0.0.2 では OCR 誤認（`O/o→0`、`I/l/|→1`）、`10, 320` のカンマ前後空白、`원` 欠落、タブ・改行、2027 年契約書の表現、`2027년 최저시급 10,700원` の案内文を実時給と取り違えないこと、`정산 기간: 매월 25일~...`、1 行の `근무요일: 월~금 09:00~15:00` に対応しました。
- 書類にない値は**推測しません**。月給だけなら `月給 ÷ 209 時間` で逆算し、その事実を表示します。**不透明なプレビュー・確認ダイアログ**で修正して `[반영]` を押すまで保存しません。明細の食事代が月合計の可能性がある旨の注意も表示します。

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

- **週休手当**（勤務先別・月〜日の 1 週間ごと・事業場規模は無関係）：週 15 時間以上かつ欠勤なし → `min(週勤務時間, 40h) ÷ 40 × 8h × 時給`（1 ウォン単位で四捨五入）。
  例：14 時間 54 分 → 0、15h → 30,960、20h → 41,280、24h → 49,536、22.5h → 46,440、45h → 上限 40h で 82,560。複数勤務先は**別々に**判定。
- **完全な週で判定**：精算開始日 25 日などで期間が週をまたいでも、週休手当・週 40 時間超の時間外は**月〜日の 1 週間全体**で判定し、**その週の日曜日が属する精算期間（カレンダー月）に 1 回だけ**反映します。期間外の勤務は判定にだけ使い、基本給には入れません（시급노트 と同じ基準）。
- **割増（常時 5 人以上の事業場のみ）**：時間外（1 日 8 時間・週 40 時間超）×0.5、深夜（22:00–06:00）×0.5、休日は 8 時間以内 ×0.5（1.5 倍）・8 時間超 ×1.0（2 倍）。5 人未満は割増なし。休日・深夜・8 時間超は重なって加算され、休日勤務は週 40 時間の時間外から除外します。
- **控除**：なし / 3.3% / 四大保険（2026 年本人負担率）。各項目はウォン未満切捨て後に 10 ウォン未満切捨て。食事代は非課税として控除対象外。
- **精算開始日 1〜28**：1 なら 1 日〜月末、25 なら毎月 25 日〜翌月 24 日が 1 精算期間。2026-12-25〜2027-01-24 のように年をまたぐと 2026 年 10,320 ウォン・2027 年 10,700 ウォンを併記します。

## ダウンロードとインストール

- リリース：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.2.apk` と `PayCal-0.0.2.apk.sha256`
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
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（622 チェック）
```

署名（v3 のみ）：

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.2.apk paycal-unsigned.apk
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
  PayCalculator.java       週休手当 · 割増 · 控除 · 週別表（pure Java、完全な週基準）
  PaydayCountdown.java / MonthComparison.java   給料日 D-day・前月比バッジ（pure Java）
  ShiftPlanner.java        先週の同じ曜日コピー・曜日繰り返し登録（pure Java）
  ScanIntake.java          クリップボード文書検知・要約（pure Java）
  CalendarGrid.java        月間グリッド（休日・今日・シフトチップ）
  Json.java / PayStore.java            JSON バックアップ/復元、保存、CSV 給与明細
  DocumentParser.java      韓国語の給与明細/契約書テキストパーサー（pure Java）
  ScanProvider.java        カメラ撮影用のアプリ専用 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   共通 Liquid Glass フレーム
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   アプリ内アップデーター（GitHub Releases + SHA-256）
  IconChoice/LauncherIcons.java  選択可能なランチャーアイコン 5 種
res/                       values(-night) colors/styles、ベクターアイコン、5 種 mipmap アイコン
tests/                     PayCalTest.java + run-tests.sh（622 チェック）
tools/make_icons.py        5 種アイコン生成スクリプト（PIL）
docs/SOURCES.md            公式出典・休日表・ベンチマーク記録
docs/OCR_DECISION.md       OCR 検討結果と端末標準文字抽出の連携
docs/releases/v0.0.2.md    v0.0.2 リリースノート
CHANGELOG.md               v0.0.2 変更履歴
```

## v0.0.2 で未検証の事項

- 実機（OPPO Pad Mini OPD2515 など）やエミュレーターでの画面描画・タッチ動作はこのビルド環境では検証していません（KVM なし）。622 チェックの JVM 単体テスト、ビルド、署名のみ確認済み。
- 360dp 向けカレンダー圧縮ルールは数値（セル 45.7dp・チップ文字余裕 36.7dp）とソースで確認しましたが、実際のフォント描画・タッチ領域は実機確認が必要です。長い休日名はセル内で省略され、詳細ダイアログに全体が出ます。
- クリップボード自動検知、テキスト共有インテント（`ACTION_SEND`）、端末標準の文字抽出アプリとの組み合わせは実機で実行検証していません。
- アプリ内で写真を直接読む OCR は意図的に含めていません（端末標準の文字抽出でコピー・共有する方式）。
- 2028 年以降の休日と最低賃金は未告示のため未収録（最低賃金の案内は 2027 年の値を使用）。

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` をご覧ください。
