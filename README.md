# PayCal

한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**근무시간 · 시급 · 주휴수당 캘린더** — 가게·알바용 초심플 급여 계산기 (pure-Java Android 앱, minSdk 28 / targetSdk 35)

<img src="docs/icon.png" width="120" alt="PayCal 아이콘">

PayCal은 **네이버 캘린더처럼 한눈에 들어오는 월간 달력**에 근무를 기록하고, 2026·2027 대한민국 최저임금과
법정공휴일, 근로기준법의 주휴수당·연장·야간·휴일 가산, 3.3%·4대보험 공제를 계산해 예상 실수령액까지 보여 주는 앱입니다.

현재 버전: **v0.0.2** (`versionCode 2`) · 패키지 `dev.warage.paycal` · 라이선스 GPL-3.0-only

## 탭과 섹션

| 탭 | 섹션 | 하는 일 |
| --- | --- | --- |
| **캘린더** | `오늘` · 이달 요약 · 월간 달력 · `WEEKS` · `QUICK ADD` | 네이버 캘린더풍 격자(일~토). **일요일·공휴일은 빨간 날짜**, **토요일은 파란 날짜**, **오늘은 진한 원형 강조**. 날짜 칸 안에 공휴일 이름(`삼일절`, `대체·삼일절`, `추석`…)과 근무지 색 막대가 붙은 근무 칩(`6h`)·예상 급여(`6.5만`). 요약 카드에 이달 예상 실수령액·총 근무시간·주휴수당·근무일 + **지난달 대비 ±N원 배지** + **다음 급여일 `D-N`/`지급일!` 배지**. 주별 요약 칩(월~일 온전한 주). 날짜 상세에서 근무 수정/삭제, `+ 근무 추가`, **지난주 같은 요일 복사**, 오늘이면 `지금 출근/퇴근`. 템플릿 원탭 등록·**요일 반복 등록(월~금 등, 1·2·4·8주)**, 출퇴근 타이머. |
| **급여·통계** | `SUMMARY` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` · `EXPORT · BACKUP` | 정산 월·근무지 필터 기준 정산 요약(세전·예상 실수령액·공제액·근무일/시간·지난달 대비), 항목별 상세(기본급·주휴수당·연장·야간·휴일 가산·식대·결근 차감·공제), 근무지별 집계, 주차별 주휴수당 표(온전한 주 기준 15시간·개근·금액), 해 넘기는 정산 기간의 연도별 최저임금 안내, CSV 급여명세서 복사/파일 저장, JSON 백업 복사/저장/복원. |
| **근무지·설정** | `DOCUMENT SCAN` · `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` | 사진 첨부 + 기기 기본 글자 추출로 복사한 문서 글자 자동 감지·공유 인텐트·파서 자동 기입(아래 참고), 다중 근무지 CRUD(색상·시급·휴게·5인 이상·주휴수당·공제 방식·정산 시작일·**급여 지급일**·식대·결근 차감), 근무 템플릿, 출퇴근 타이머, 테마(다크/라이트/자동), 리퀴드 글래스 슬라이더 2개, 앱 아이콘 5종, 앱 업데이트. |

## 문서 스캔 · 자동 기입 (v0.0.2 범위를 솔직하게)

- **v0.0.2에도 사진 속 글자를 앱 안에서 바로 읽는 OCR 엔진은 없습니다.** ML Kit 한국어 번들(전이 의존성 98개·AndroidX/Play Services/Firebase, Play Services 없는 기기 제약)과 Tesseract4Android(AAR 12.8 MB + 한국어 모델 1.7 MB fast/12.5 MB best, 실기기 정확도 미검증)를 검토한 결과 순수 `javac/d8` 빌드·최소 권한·오프라인 조건을 지키려고 넣지 않았습니다([docs/OCR_DECISION.md](docs/OCR_DECISION.md)).
- **사진은 그대로 첨부**: `사진 촬영`/`사진 선택`으로 명세서·근로계약서 사진을 앱 안에만 보관합니다(외부 전송 없음). 앱 안의 **[사진에서 글자 복사하는 방법]**이 기기 기본 글자 추출(갤럭시 텍스트 추출·OPPO/ColorOS 스마트 텍스트·Google 렌즈·아이폰 라이브 텍스트)로 복사하는 4단계를 안내합니다.
- **클립보드 자동 감지**: 기기 기본 글자 추출로 글자를 복사한 뒤 PayCal로 돌아오면, 파서가 서로 다른 항목을 2개 이상 읽은 문서 글자를 클립보드에서 감지해 요약 배너와 `[복사한 글자로 자동 기입]`을 띄웁니다. 인사말이나 한 항목만 복사한 글은 무시합니다. 다른 앱에서 글자를 **공유**해 PayCal을 고르면 붙여넣기 창이 바로 열립니다(권한 추가 없음).
- **문서 파서 강화**: 사업장명 · 시급 · 월급 · 기본급 · 주휴수당 · 연장/야간/휴일수당 · 식대 · 국민연금/건강보험/장기요양/고용보험 · 소득세/지방소득세/3.3% · 공제 합계 · 실수령액 · 근무 시간(자정 넘김 포함) · 근무 요일 · 휴게시간 · 급여 지급일 · 정산 시작일 · 5인 이상 여부를 읽습니다. OCR 오인(`O/o→0`, `I/l/|→1`), `10, 320` 콤마 공백, `원` 누락, 탭·줄바꿈, 2027년 계약서 문구, `2027년 최저시급 10,700원` 안내 문구와 실제 시급 구분, `정산 기간: 매월 25일~...`, 한 줄 `근무요일: 월~금 09:00~15:00`을 처리합니다.
- 문서에 없는 값은 **추측하지 않습니다**. 월급만 있고 시급이 없으면 `월급 ÷ 209시간`으로 역산하되 그 사실을 표시합니다. 결과는 **불투명 미리보기·확인 다이얼로그**에서 직접 고친 뒤 `[반영]`을 눌러야 저장됩니다. 명세서 식대가 월 합계일 수 있다는 확인 안내도 표시합니다.

## 검증한 법정 숫자 (공식 출처)

| 항목 | 값 | 출처 |
| --- | --- | --- |
| 2026년 최저임금 | **10,320원/시간** · 월 환산 2,156,880원(209h) | 고용노동부고시 제2025-47호 (2025-08-05) |
| 2027년 최저임금 | **10,700원/시간** · 월 환산 2,236,300원(209h) | 고용노동부고시 제2026-60호 (2026-08-05) |
| 국민연금 (근로자) | 4.75% (전체 9.5%) | 국민연금공단 / 4대사회보험 정보연계센터 |
| 건강보험 (근로자) | 3.595% (전체 7.19%) | 국민건강보험공단 2026년도 보험료율 안내 |
| 장기요양보험 | 건강보험료의 13.14% (보수월액의 0.9448%) | 국민건강보험공단 |
| 고용보험 (근로자) | 0.9% (실업급여) | 국민연금공단 / 4대사회보험 정보연계센터 |
| 3.3% 공제 | 소득세 3% + 지방소득세 0.3% | 소득세법·지방세법 |
| 공휴일 | 2026년 22일(대체 4) · 2027년 24일(대체 7) | 「관공서의 공휴일에 관한 규정」 대통령령 제36290호(2026-04-30 개정, **노동절·제헌절 공휴일 추가**), 2026-06-03 지방선거일, 월력요항 |

- 시급이 그 해 최저임금보다 낮으면 근무지 목록·정산 요약·근무 편집에 안내가 뜹니다(2027년 근무에 시급
  10,320원 → "2027년 최저시급 10,700원보다 380원 낮습니다").
- 전체 출처 링크와 공휴일 표는 [docs/SOURCES.md](docs/SOURCES.md)에 있습니다.
- 참고 앱 벤치마크(한눈 계산기, 알바몬, 알바천국, 시급노트, WorkersNote 등)에서 채택한 기능도 `docs/SOURCES.md`에 정리했습니다.

## 계산 규칙

- **주휴수당**(근무지별·주(월~일)별 · 사업장 규모 무관): 1주 15시간 이상 + 결근 없음 → `min(주 근무시간, 40h) ÷ 40 × 8h × 시급`(원 단위 반올림).
  예: 14h 54m → 0원, 15h → 30,960원, 20h → 41,280원, 24h → 49,536원, 22.5h → 46,440원, 45h → 40h 상한 82,560원. 근무지가 여러 곳이면 **근무지별로 따로** 판정합니다.
- **온전한 주 기준**: 정산 시작일 25일 등으로 기간이 걸쳐도 주휴·주 40시간은 **월~일 한 주 전체**로 판정하고, 그 주 **일요일이 속한 정산 기간(달력 월)에 한 번만** 반영합니다. 기간 밖 근무는 판정에만 쓰고 기본급에는 넣지 않습니다(시급노트와 같은 기준).
- **가산(상시 5인 이상 사업장만)**: 연장(1일 8시간·주 40시간 초과) ×0.5, 야간(22:00~06:00) ×0.5,
  휴일(공휴일) 8시간 이내 ×0.5(1.5배)·8시간 초과 ×1.0(2배). 5인 미만은 가산 없음. 휴일+야간+8시간 초과는 각각 더해지고, 휴일 근무는 주 40시간 연장에서 제외합니다.
- **공제**: 없음 / 3.3% / 4대보험(2026 근로자 요율). 각 항목 원 단위 버림 후 10원 미만 버림. 식대·수당은 비과세로 보고 공제 대상에서 제외.
- **정산 시작일 1~28일**: 1이면 1일~말일, 25면 매월 25일~다음 달 24일을 한 정산 기간으로 계산합니다. 2026-12-25~2027-01-24처럼 해를 넘기면 2026년 10,320원·2027년 10,700원을 함께 안내합니다.

## 다운로드 · 설치

- 릴리스: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.0.2.apk` 와 `PayCal-0.0.2.apk.sha256`
- 릴리스 노트: [docs/releases/v0.0.2.md](docs/releases/v0.0.2.md)
- SHA-256 확인 후 설치하세요. 서명: APK Signature Scheme v3 전용(minSdk 28).
- 앱 안 `[근무지 · 설정] → 앱 업데이트`에서 새 버전을 확인할 수 있습니다(GitHub `WaraGe/PayCal`, SHA-256 검증 후 설치 화면).

## 권한과 개인정보

- 선언한 권한은 **`INTERNET`**(앱 업데이트 확인)과 **`REQUEST_INSTALL_PACKAGES`**(업데이트 설치 화면 여는 용도) **2개뿐**입니다.
- 저장소·위치·연락처·카메라 권한을 요청하지 않습니다. 사진은 시스템 사진 선택창(`ACTION_OPEN_DOCUMENT`) 또는
  앱 전용 임시 파일(`ScanProvider`, `cache/scans/capture.jpg`)로만 다루며 외부로 보내지 않습니다.
- 모든 근무 기록·설정은 기기 안(`SharedPreferences`)에만 저장됩니다. 백업 JSON은 사용자가 직접 내보낸 파일/글자로만 옮겨집니다.

## 빌드 · 테스트

요구: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

```bash
./build.sh                 # → paycal-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (622개 검사)
```

서명(v3 전용):

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.0.2.apk paycal-unsigned.apk
```

릴리스 키스토어는 저장소 밖 `/workspace/paycal-keystore/`에 있습니다(`*.jks`, `keystore.env` 커밋 금지).

## 디자인 규칙

- **단색 무채색 배경만**: 라이트 `#F5F6F8`, 다크 `#0E1014`. 그라데이션·오브·색조 배경 없음.
  근무지 색 칩과 공휴일 빨강/토요일 파랑은 달력 칸·배지 안에만 들어갑니다.
- **Liquid Glass 프레임**: 하단 독 `dock_glass_pct` 와 카드 `card_glass_pct` 두 슬라이더(0% 불투명 → 100% 완전 투명),
  바깥 그림자는 유리 바깥으로 클리핑.
- **모든 다이얼로그는 항상 불투명**(`GlassOpacity.DIALOG_PERCENT = 0`) — 슬라이더와 무관.

## 프로젝트 구조

```
AndroidManifest.xml        package dev.warage.paycal · 5 <activity-alias> 런처 아이콘
build.sh                   aapt2 + javac + d8 + zipalign
src/dev/warage/paycal/
  MainActivity.java        3탭 Liquid Glass UI (캘린더 · 급여/통계 · 근무지/설정)
  PayRules.java            2026·2027 최저임금, 4대보험·3.3% 요율, 기준 상수 (순수 Java)
  Holiday.java             2026·2027 공휴일·대체공휴일 표 (순수 Java)
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   모델
  PayCycle.java            정산 시작일 1~28일 기간, 월~일 주차 구간
  PayCalculator.java       주휴수당·연장·야간·휴일 가산·공제·주차별 표 (순수 Java, 온전한 주 기준)
  PaydayCountdown.java / MonthComparison.java   급여일 D-day·지난달 대비 배지 (순수 Java)
  ShiftPlanner.java        지난주 복사·요일 반복 등록 (순수 Java)
  ScanIntake.java          클립보드 문서 감지·요약 (순수 Java)
  CalendarGrid.java        월간 달력 격자(공휴일·오늘·근무 칩)
  Json.java / PayStore.java            JSON 백업·복원, 저장소, CSV 급여명세서
  DocumentParser.java      명세서·근로계약서 한국어 텍스트 파서 — OCR 오인·2027 문구 보강 (순수 Java)
  ScanProvider.java        카메라 촬영용 앱 전용 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   공용 Liquid Glass 프레임
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   앱 내 업데이터 (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java   선택 가능한 런처 아이콘 5종
res/                       values(-night) colors/styles, vector icons, 5종 mipmap 아이콘
tests/                     PayCalTest.java + run-tests.sh (622개 검사)
tools/make_icons.py        5종 아이콘 생성 스크립트(PIL)
docs/SOURCES.md            공식 출처·공휴일 표·벤치마크 기록
docs/OCR_DECISION.md       OCR 검토 결과와 기기 글자 추출 연동 방식
docs/releases/v0.0.2.md    v0.0.2 릴리스 노트
CHANGELOG.md               v0.0.2 변경 내역
```

## 확인하지 못한 것 (v0.0.2)

- 실제 기기(OPPO Pad Mini OPD2515 등)나 에뮬레이터에서의 화면 렌더링·터치 동작은 이 빌드 환경에서 검증하지
  못했습니다(KVM 없는 실행 환경). JVM 단위 테스트 622개 검사와 빌드·서명만 확인했습니다.
- 360dp 휴대폰 달력 압축 규칙은 순수 계산(칸 45.7dp·칸 글자 여유 36.7dp)과 소스 연결로 검증했지만 실제
  글꼴 렌더링·터치 영역은 실기기 확인이 필요합니다. 긴 공휴일 이름은 칸에서 말줄임되고 상세 창에 전체가 보입니다.
- 클립보드 자동 감지, 텍스트 공유 인텐트(`ACTION_SEND`), 기기 기본 글자 추출 앱 조합은 실기기에서 실행 검증하지 못했습니다.
- 앱 안에서 사진을 바로 읽는 OCR은 포함하지 않았습니다(기기 기본 글자 추출로 복사·공유하는 방식).
- 2028년 이후 공휴일 표와 최저임금은 아직 고시가 없어 포함하지 않았습니다(최저임금은 2027년 값으로 안내).

## 라이선스

GPL-3.0-only. `LICENSE` 와 `THIRD_PARTY_NOTICES.md` 를 보세요.
