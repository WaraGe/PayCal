<div align="center">

# PayCal

[한국어](README.md) | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | **日本語** | [ไทย](README.th.md)

<img src="docs/icon.png" width="120" alt="PayCal アイコン">

カレンダーに勤務時間を記録し、韓国での給与・手当・控除額・手取りの目安を勤務先ごとに確認できます。

現在のバージョン：**v0.4.9**（`versionCode 49`）· パッケージ `dev.warage.paycal` · ライセンス GPL-3.0-only

**v0.4.9 の新機能**：更新カードに直近 3 件の確認結果（成功/失敗・時刻・理由）が残り、リリースノート全文を高さ上限 85% のダイアログで開く [체인지로그 보기] ボタンが付きます。[릴리스 페이지 열기] は単独の行、[주소 복사]・[공유] は 2 行目に分け、600 dp 横向き画面でも切れません。ホームの「지난주 복사」横に月〜日の曜日リピートチップが 1 行で並び（横スクロール）、選択した日の勤務を同じ週のその曜日へコピーします。5 秒の [되돌리기] の後には [다시 복사] 再試行バーが出ます。クロスパッチ（PadCTS v1.3.4・PadFont v1.3.2・NextStop v0.1.24）— 更新ダウンロードのホストを `objects.githubusercontent.com`・`release-assets.githubusercontent.com` の完全一致に縮小（`*.githubusercontent.com` を削除）、`DOWNLOAD_URL_MAX` 2,048、リリースノートのマーカーを線形処理、タブバーのハプティック時計逆行オーバーフロー防止、インストール済み署名フィンガープリントのプロセスキャッシュ、待機中 SHA-256 の 64 桁 hex 検証、確認例外の失敗記録、重なった Undo の競合事前検証。満杯のメインカレンダー・ワンタップ記録・取り消し(Undo)・鮮明なクリスタルガラスのタブバー・余白 5 大公式・権限 2 つ・不透明ダイアログ・アイコン 5 種・単色 `#FFFFFF`/`#000000` キャンバスはそのままです。

**v0.4.9 追加**：クロスパッチ — `AppUpdater.isAllowedDownloadUrl`・`isTrustedUpdateHost` の完全ホスト一致（raw/user-images/gist などを拒否、実際の約 945 文字の 302 署名 Location は通過）、`stripLeadingMarker` の線形スキャン、`TabBarMath.boundaryHapticDue` の now<last 先比較、`UpdateCenter.installedSignerFingerprint` プロセスキャッシュ・`pendingSha` 64 桁 hex 検証・`startCheck` 例外記録、`HomeCalendar.undo` 競合事前検証、純粋 Java `UpdateHistory`（直近 3 件・破損値拒否・4 KB 上限）。既存機能・権限 2 つ・v3 専用署名はそのままです。

## ダウンロードとインストール

<div align="left">

- リリース：<https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.4.9.apk` と `PayCal-0.4.9.apk.sha256`
- リリースノート：[docs/releases/v0.4.9.md](docs/releases/v0.4.9.md)
- インストール前に SHA-256 を確認してください。署名：APK Signature Scheme v3 のみ（minSdk 28）。

</div>

## 使い方

<div align="left">

1. 設定で勤務先、時給、締め期間の開始日、事業所規模、控除方法を登録します。
2. カレンダーで日付を選び、出退勤と休憩の時刻を入力します。よく使うシフトはテンプレートに保存できます。
3. 基本給、週休手当、時間外・深夜・休日の割増額を確認します。前月との比較も可能です。金額は概算なので給与明細と照合してください。

</div>

### 給与明細と雇用契約書のスキャン

撮影するか写真を選びます。端末内の OCR はオフラインで韓国語と英語を読み取ります。保存前に勤務先と金額を確認してください。任意の Gemini OCR では、自分のキーを入力して送信を承認した場合のみ写真を Google に送ります。

## 権限とプライバシー

<div align="left">

- 権限は **2 つのみ**：`INTERNET`（更新確認）と `REQUEST_INSTALL_PACKAGES`（更新のインストール画面）。
- ストレージ・位置情報・連絡先・カメラ権限は要求しません。写真はシステムピッカー（`ACTION_OPEN_DOCUMENT`）またはアプリ専用キャプチャファイル（`ScanProvider`、`cache/scans/capture.jpg`）のみで扱い、外部送信しません（下記の任意 Gemini API モードを除く）。
- 記録・設定は端末内（`SharedPreferences`）だけに保存。バックアップ JSON は自分で書き出したファイル/文字でのみ移動します。
- **写真 OCR と Gemini API キー（任意）**: 端末内 OCR はオフラインで写真を外部送信しません。本人の Gemini API キーを保存して `[Gemini API で読み取る]` を押したとき（確認画面あり）だけ、写真が Google Gemini API へ送信され、ご本人のキーの使用量・料金が適用されます。キーはアプリ専用 `SharedPreferences`（`paycal_secret`）にのみ保存し、バックアップ JSON・アプリ情報・更新・ログ・共有には含めず、アプリのコード・リポジトリ・APK にハードコードされたキーはありません。

</div>

<details>
<summary>計算方法</summary>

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

<div align="left">

- 時給がその年の最低賃金を下回る場合、勤務先一覧・精算サマリー・シフト編集に案内が出ます（例：2027 年の勤務で時給
  10,320 ウォン →「2027 年最低時給 10,700 ウォンより 380 ウォン低い」）。
- 出典リンク、休日表、競合ベンチマーク（한눈 계산기、알바몬、알바천국、Sigeup Note、WorkersNote など）は [docs/SOURCES.md](docs/SOURCES.md) にあります。

</div>

## 計算ルール

<div align="left">

- **週休手当**（勤務先別・月〜日の 1 週間ごと・事業場規模は無関係）：週 15 時間以上かつ欠勤なし → `min(週勤務時間, 40h) ÷ 40 × 8h × 時給`（1 ウォン単位で四捨五入）。
  例：14 時間 54 分 → 0、15h → 30,960、20h → 41,280、24h → 49,536、22.5h → 46,440、45h → 上限 40h で 82,560。複数勤務先は**別々に**判定。
- **完全な週で判定**：精算開始日 25 日などで期間が週をまたいでも、週休手当・週 40 時間超の時間外は**月〜日の 1 週間全体**で判定し、**その週の日曜日が属する精算期間（カレンダー月）に 1 回だけ**反映します。期間外の勤務は判定にだけ使い、基本給には入れません（Sigeup Note と同じ基準）。
- **割増（常時 5 人以上の事業場のみ）**：時間外（1 日 8 時間・週 40 時間超）×0.5、深夜（22:00–06:00）×0.5、休日は 8 時間以内 ×0.5（1.5 倍）・8 時間超 ×1.0（2 倍）。5 人未満は割増なし。休日・深夜・8 時間超は重なって加算され、休日勤務は週 40 時間の時間外から除外します。
- **控除**：なし / 3.3% / 四大保険（2026 年本人負担率）。各項目はウォン未満切捨て後に 10 ウォン未満切捨て。食事代は非課税として控除対象外。
- **精算開始日 1〜28**：1 なら 1 日〜月末、25 なら毎月 25 日〜翌月 24 日が 1 精算期間。2026-12-25〜2027-01-24 のように年をまたぐと 2026 年 10,320 ウォン・2027 年 10,700 ウォンを併記します。

</div>

</details>

<details>
<summary>ビルドとテスト</summary>

要件：JDK 17、Android SDK platform 35 + build-tools 35.0.0（`aapt2`・`d8`・`zipalign`・`apksigner`）。Gradle 不要。

<div align="left">

```bash
./build.sh                 # → paycal-unsigned.apk（ANDROID_HOME か /workspace/.cache/toolchain/sdk を使用）
sh tests/run-tests.sh      # デスクトップ JVM 単体テスト（2,763 チェック）
```

</div>

署名（v3 のみ）：

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.4.9.apk paycal-unsigned.apk
```

</div>

リリース用キーストアはリポジトリ外 `/workspace/paycal-keystore/` にあります（`*.jks`・`keystore.env` はコミット禁止）。

</details>

## ライセンス

GPL-3.0-only。`LICENSE` と `THIRD_PARTY_NOTICES.md` をご覧ください。

[以前の README](https://github.com/WaraGe/PayCal/blob/2098c16661cecb5aa1aa0608d969ce93923d22e4/README.ja.md)

<details>
<summary>関連リンク</summary>

[v0.3.4](docs/releases/v0.3.4.md) · [v0.3.3](docs/releases/v0.3.3.md) · [v0.3.2](docs/releases/v0.3.2.md) · [v0.3.1](docs/releases/v0.3.1.md) · [v0.3.0](docs/releases/v0.3.0.md) · [v0.2.9](docs/releases/v0.2.9.md) · [v0.2.8](docs/releases/v0.2.8.md) · [v0.2.7](docs/releases/v0.2.7.md) · [v0.2.6](docs/releases/v0.2.6.md) · [docs/BENCHMARK.md](docs/BENCHMARK.md) · [docs/OCR_DECISION.md](docs/OCR_DECISION.md)

</details>

</div>
