# PayCal

한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

**근무시간 · 시급 · 주휴수당 캘린더** — 가게·알바용 초심플 급여 계산기 (pure-Java Android 앱, minSdk 28 / targetSdk 35)

<img src="docs/icon.png" width="120" alt="PayCal 아이콘">

PayCal은 **네이버 캘린더처럼 한눈에 들어오는 월간 달력**에 근무를 기록하고, 2026·2027 대한민국 최저임금과
법정공휴일, 근로기준법의 주휴수당·연장·야간·휴일 가산, 3.3%·4대보험 공제를 계산해 예상 실수령액까지 보여 주는 앱입니다.

현재 버전: **v0.3.1** (`versionCode 31`) · 패키지 `dev.warage.paycal` · 라이선스 GPL-3.0-only

## 탭과 섹션

| 탭 | 섹션 | 하는 일 |
| --- | --- | --- |
| **캘린더** | 초슬림 상단 바(`< 2026년 12월 >` · `오늘` · `+`) · 한 줄 요약 · 월간 달력 한 화면 | 네이버 캘린더처럼 **한 화면에 딱 달력만** 보여 줍니다. **일요일·공휴일은 빨간 날짜**, **토요일은 파란 날짜**, **오늘은 진한 원형**, **탭한 날짜는 테두리로 선택** 표시. 근무가 있는 날은 근무지 색 막대 칩(`6h`)과 하루 예상 급여(`6.5만`), 공휴일 이름이 들어갑니다. 달력 위에는 이번 달 예상 실수령·시간·급여일 D-day 한 줄만 둡니다. **날짜 탭 → 불투명 날짜 상세**(근무별 `[수정]`·`[삭제]`, `+ 근무 추가`, 템플릿 1탭 추가, 요일 반복 등록, 지난주 복사, 오늘이면 출근/퇴근). **날짜 길게 누르기 → 다른 날로 빠른 복사**. 달력은 스크롤 없이 화면 높이를 채우며 태블릿 가로에서는 720dp로 가운데 정렬합니다. |
| **급여·통계** | `SUMMARY` · `SEARCH` · `BREAKDOWN` · `BY WORKPLACE` · `WEEKLY ALLOWANCE` | 정산 월·근무지 필터 기준 정산 요약(세전·예상 실수령액·공제액·급여일 D-day·월 목표 진행률 막대·통계 요약), 최근 6개월 비교·연간 누적, 근무 기록 검색(`[수정]` 바로 수정), 항목별 상세, 근무지별 집계, 주차별 주휴수당 표와 주휴 누수 점검. |
| **스캔** | `SCAN` | 급여명세서·근로계약서 사진 촬영·선택, **EXIF 회전 보정** 뒤 기기 안 OCR(Tesseract 한글+영문)·선택형 Gemini API로 글자 읽기, OCR 확인 창에서 근무 시간을 시간 피커로 고쳐 템플릿 저장, 기기 글자 추출·공유 글자 자동 기입. |
| **설정** | `WORKPLACES` · `TEMPLATES` · `QUICK CLOCK` · `EXPORT · BACKUP` · `OCR` · `THEME` · `LIQUID GLASS` · `ICON` · `UPDATE` · `ABOUT` | 근무지 관리(색상·시급·휴게·5인 이상·주휴수당·공제·정산 시작일·급여일·식대·월 목표), 근무 템플릿, 출퇴근 타이머, CSV·텍스트·JSON 내보내기와 백업·복원, 본인 Gemini API 키(OCR 카드), 테마, 리퀴드 글래스, 앱 아이콘 5종, 업데이트, 앱 정보. |

## v0.3.1 새 기능

- **예상 급여명세서 이미지(PNG) 공유·저장 (`PayslipImage`·`PayslipRenderer`·`PayslipProvider`)**: 「내 예상 급여명세서」 카드에 `명세서 이미지 공유`·`이미지로 저장` 버튼을 더했습니다. 흰 바탕 단색 명세서(지급 내역 → 총지급 → 공제 내역(음수) → 예상 실수령액 → 실제 입금액 비교)를 `Canvas`/`Bitmap`으로 그려 앱 전용 `cache/payslips/PayCal-payslip-YYYY-MM.png`에 두고, 비공개 읽기 전용 `PayslipProvider`가 공유 시트에 임시 읽기 권한(`FLAG_GRANT_READ_URI_PERMISSION`)으로 이 한 파일만 넘깁니다. 저장은 SAF(`ACTION_CREATE_DOCUMENT`)라 저장소 권한을 더하지 않았습니다(권한 2개 그대로). 행·부호·빈 달·음수 차감·말줄임(이모지 경계)·높이 상한·파일 이름은 순수 Java `PayslipImage`가 정하고 JVM 테스트로 고정했습니다.
- **월별 예상 vs 실제 입금 이력 (`DepositHistory`)**: 「급여·통계」에 최근 12개월 표를 접이식 카드로 더했습니다. 저장된 실제 입금액과 그 달 예상 실수령액(정산 탭과 같은 기간·근무지 필터·추가 지급·차감)을 나란히 보여 주고, 입금 기록이 있는 달만 `일치 / 덜 들어옴 / 더 들어옴` 횟수와 차액 총합·예상/실제 합계를 셉니다. 줄을 누르면 그 정산 월로 이동하고, 백업 JSON·내용 지문(`backupSignature`)·복원 검증과 그대로 일관됩니다.
- **감사 수정**: `DateTimeInput.parseTime`이 `24:30`·`2430`을 00:30으로 읽던 것을 거부(24시는 정각만)하고, 금액 입력칸(`MoneyInput`)의 19자리 이상 숫자가 0으로 읽혀 **저장된 실제 입금액이 지워지던 문제**를 `Long.MAX_VALUE` 포화로 고쳤습니다. `ShiftSearch` 세전 추정이 평일 특근 수당을 빠뜨리고 공휴일 특근 시간에 공휴일 가산을 이중으로 붙이던 문제, `PayStore.exportCsv`가 삭제된 근무지의 근무를 근무기록에만 남기던 문제와 기간이 반쪽(`toExclusive` null)일 때의 예외도 고쳤습니다.
- **검증**: JVM 단위 테스트 2,369개 전부 통과. 릴리스 노트: [docs/releases/v0.3.1.md](docs/releases/v0.3.1.md)
- **실기기 미검증**: 명세서 PNG 이미지의 실제 렌더링·공유 시트 전달·SAF 저장, 입금 이력 표의 360dp 휴대폰·태블릿 가로 배치는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.3.0 새 기능

- **JSON 파서·보안 감사 (NextStop·PadGuard·PadRemote 교차 이식)**: `AppUpdater` JSON 파서가 문자열 안의 이스케이프되지 않은 제어 문자(`U+0000..U+001F`)를 RFC 8259대로 거절하고, `\uXXXX`는 4자리 ASCII hex만 인정합니다. `AppUpdater.isBlankColumn`이 NBSP·전각 공백·BOM·너비 0 문자만 있는 열 이름을 버리고, `GeminiOcr.redact`가 `PRIVATE_KEY_BLOCK`(PEM·PGP 개인키 블록, 잘린 블록 포함)을 `••••`로 가립니다. 요약·오류 문구를 자르기 전에 짝 없는 서로게이트를 버립니다(`Json.stripLoneSurrogates`).
- **업데이트 다운로드 진행률 (`UpdateProgress`·`AppUpdater.downloadBytes`)**: `Content-Length` 기준으로 받은 양을 `업데이트 내려받는 중… 42% · 0.9 / 2.1 MB`처럼 보여 줍니다. `done * 100` overflow를 피하고, 받은 양을 전체로 자르며, 마지막 100% 콜백은 절대 버리지 않습니다.
- **태블릿 세로 버튼 알약 (`DialogLayout.verticalButtonWidthSpec`·`Views.styledButton`)**: 폭 600dp 이상 화면의 세로 카드·다이얼로그 버튼은 `WRAP_CONTENT` 알약으로, 800dp+ 폭을 가로지르지 않습니다.
- **열린 다이얼로그 글꼴 실시간 재계산 (`Views.refitTextSizes`·`MainActivity.refitActiveDialogText`)**: 팝업이 열린 채 시스템 글꼴 크기·화면 밀도를 바꾸면 열린 다이얼로그의 모든 글자를 다시 1.25×/1.2× 상한 안에서 다시 칠하고 창 폭·높이 상한도 갱신합니다.
- **계산 감사**: 월 고정 식대·고정수당을 1억 원 한도로 잘라 `Long.MAX_VALUE`가 합계를 넘치지 않게 하고, 반차와 같은 날 근무처럼 휴가·근무가 겹친 날 `restDays`를 두 번 빼지 않습니다. 공휴일 가산은 실제 근무 시간에만 붙습니다.
- **검증**: JVM 단위 테스트 2,369개 전부 통과. 릴리스 노트: [docs/releases/v0.3.0.md](docs/releases/v0.3.0.md)
- **실기기 미검증**: 태블릿 세로 버튼 알약, 팝업을 연 채 글꼴을 바꿨을 때의 실시간 재계산, 업데이트 다운로드 진행률 표시는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.9 새 기능

- **시스템 글꼴 배율 상한 (`FontScale`·`Views.textSize`)**: 기기 글꼴을 1.5×·2.0×로 키워도 다이얼로그 제목·본문은 **1.25×**, 버튼·선택 칩·달력 글자·입력칸·피커는 **1.2×**, 페이지 본문은 **1.25×**를 넘기지 않습니다(`TypedValue.COMPLEX_UNIT_PX`로 픽셀 직접 지정, `Views.clampedContext`로 플랫폼 `NumberPicker` 휠도 제한). 글꼴을 줄여도 1.0× 밑으로 내려가지 않습니다.
- **가로 태블릿 동작 버튼 폭 상한 (`NarrowLayout.ACTION_ROW_MAX_DP`·`Views.actions`)**: 폭 600dp 이상 화면에서 버튼 줄을 최대 **420dp**로 자르고 오른쪽에 붙여, 한 줄·두 버튼이 800dp+로 늘어나지 않습니다.
- **달력 칸 세로 예산 (`NarrowLayout.calendarCellFit`)**: 날짜 원 + 공휴일 이름 + 휴무·휴가 태그 + 근무 칩 + `+N` + 하루 급여 줄을 6개 화면 크기(360×640·412×915·800×480·960×540·800×1280·1280×800dp) × 4개 글꼴 배율(1.0·1.3·1.5·2.0×)에서 검사합니다. 자리가 부족하면 공휴일 이름 → 휴무·휴가 태그 순으로 접어 내용이 잘리지 않습니다.
- **업데이트 팝업 요약 (`UpdatePopup.summaryChars`·`AppUpdater.summarizeBody`)**: 화면 폭·높이·글꼴 배율로 보이는 줄 수를 계산해 요약을 **휴대폰 ≤320자 · 태블릿 ≤480자**로 맞춥니다(`UpdatePopup.SUMMARY_CHARS`=320). 마크다운 표 구분줄(`|---|---|`)과 수평선(`---`), 인용 기호(`>`)를 깔끔히 지웁니다.
- **로직·보안 감사**: 백업 복원 시 `regularStartMin`/`regularEndMin`의 long→int 캐스트 넘침(2^32 → 00:00 둔갑) 수정, `PayRules.won(Long.MIN_VALUE)` 콤마 오류 수정, `ShiftSearch` 세전 추정이 꺼진 야간 가산(`nightAllowance`)을 더하던 문제 수정, `RecentMonths` 잘못된 월 입력 방어, `DocumentParser` 24:30·90분 같은 잘못된 시각 거부, `AppUpdater` 리다이렉트 http/https 제한, 회전 시 열린 다이얼로그 높이 상한 갱신, 키보드(IME)가 올라올 때 다이얼로그·화면이 입력칸을 가리지 않게 조정, 입금액 상한 표시·저장 일치.
- **검증**: JVM 단위 테스트 전체 통과. 릴리스 노트: [docs/releases/v0.2.9.md](docs/releases/v0.2.9.md)
- **실기기 미검증**: 360dp 휴대폰·가로 태블릿에서 글꼴 1.3~2.0×일 때 다이얼로그·달력·버튼 줄, 키보드가 올라온 폼, 회전 뒤 다이얼로그 높이는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.8 새 기능

- **버튼 크기 정리 (`Views.styledButton`·`DialogLayout`)**: 동작 버튼을 14sp·높이 40dp·좌우 16dp/위아래 8dp·버튼 사이 8dp로 줄였습니다(이전 15sp·50dp·20/12dp). 목록의 `[수정]`/`[삭제]` 컴팩트 캡슐(13sp·34dp)은 그대로입니다. 입력칸·날짜/시간 피커 필드 14sp, 선택 칩 38dp·12/6dp, 설정 묶음 제목 14sp.
- **업데이트 팝업·모든 다이얼로그 글자 크기 (`DialogLayout.TITLE_SP`·`BODY_SP`·`PADDING_DP`)**: 제목 20 → 17sp, 본문 15 → 14sp, 안쪽 여백 28/24/22 → 20dp로 줄이고, 업데이트 팝업 릴리스 요약을 700 → 560자(`UpdatePopup.SUMMARY_CHARS`)로 줄였습니다. 360×640dp 휴대폰에서 본문 스크롤 영역이 약 367dp, 960×540dp 가로 태블릿에서 약 330dp로 커져 글자가 커서 본문이 잘리던 문제를 고쳤습니다.
- **작은 UI 버그**: 날짜 피커 `[오늘]` 버튼이 가로를 꽉 채우지 않고 가운데 작은 알약으로 표시됩니다. 근무지 편집에서 `기본 출퇴근 시간 사용`을 끄면 `기본 출근`/`기본 퇴근` 라벨과 시각 버튼 줄도 함께 숨겨 빈 라벨만 남지 않습니다. 월급제 근무지의 근무 편집 안내는 `시급 0원` 대신 `월급제 · 기본급 N원 · 통상시급 N원`을 보여 줍니다.
- **보안·로직 수정**: `GeminiOcr.recognizeAt`이 BOM·제로폭 문자가 섞인 키를 정규화해 `x-goog-api-key` 헤더로 보냅니다(`redact`도 정규화한 키를 가림). `AppUpdater.summarizeBody`·`GeminiOcr.snippet`은 이모지(서로게이트 쌍) 반쪽을 자르지 않습니다. `SettingsGroups.updateSubtitle`은 문자열 비교 대신 버전 비교(`AppUpdater.isNewer`)로 직접 설치한 새 버전·프리릴리스를 `최신`으로 표시합니다. `BackupValidator`가 `leaves`·`deposits` 배열과 날짜·종류·근무지·귀속 월·중복·금액 상한을 검사하고 경고·요약에 넣습니다. `Payslip.ActualDeposit`은 백업 상한(100,000,000원)으로 바로 자릅니다. `ScanProvider.query`는 `sanitizeProjection`을 씁니다. `UpdateCenter`의 예기치 않은 오류도 마지막 확인 실패로 기록해 15분 뒤 다시 확인합니다.
- **검증**: JVM 단위 테스트 전체 통과. 릴리스 노트: [docs/releases/v0.2.8.md](docs/releases/v0.2.8.md)
- **실기기 미검증**: 360dp·가로 태블릿에서 버튼 높이·팝업 글자·스크롤 위치, 날짜 피커 `[오늘]` 알약, 기본 출퇴근 시간 토글 숨김은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.7 새 기능

- **[수정]·[삭제] 컴팩트 캡슐 버튼 (`compactActionButton`·`actionPair`)**: `급여·통계` → `휴무 · 유급휴가 현황`·`당월 추가 지급·차감`, 검색 결과, 주별 상세, 날짜 상세, 근무지·템플릿 목록의 동작 버튼을 13sp·높이 34dp·캡슐(둥근 끝) 하나로 통일하고 버튼 사이를 8dp 띄워 둥근 끝이 겹쳐 보이던 문제를 고쳤습니다. 좁은 화면에서는 글을 전체 폭으로 두고 `[수정]`/`[삭제]`를 아래 오른쪽 정렬 줄에 둡니다.
- **접이식 5묶음 `설정` (`SettingsGroups`)**: `근무지 · 급여 기준` / `스캔 · OCR · AI` / `화면 · 테마 · 언어` / `백업 · 복원 · 내보내기` / `업데이트 · 앱 정보`를 한 줄 요약(`2곳 · 정직원 포함`, `온디바이스 · Gemini OFF`, `자동 · 한국어`, `최근 백업 12/26`, `v0.2.7 · 최신`)과 함께 한 화면에 보여 주고, 누르면 한 묶음씩만 펼칩니다. 펼친 묶음은 다시 그리기·테마 전환·회전에도 유지되며 기존 설정 기능은 하나도 빠지지 않았습니다.
- **급여·통계 [기본급·기준 수정] 버튼**: 정산 요약 카드와 `내 예상 급여명세서` 카드에서 바로 근무지 편집 창을 열어 월 기본급·기본 출퇴근 시간·고정 휴무를 고칩니다(근무지가 여럿이면 고르는 창 먼저). `설정 → 근무지 · 급여 기준`에서 근무지 행을 눌러도 편집 창이 열립니다.
- **공휴일 급여가 정직원(기본 시간 설정)에서 0원으로 건너뛰던 버그 수정**: 12/25 성탄절처럼 공휴일에 근무하면 이제 `holidayExtra`가 붙습니다. 기본 `holidayPayMode = "legal"`(법정 기준)은 월 기본급에 공휴일 유급이 포함된 것으로 보고 기본 시간 안 8h 이내 0.5배·초과 1.0배 가산(12/25 16:00~22:00 6h = 27,273원), 근무지 편집에서 고르는 `"extra_15"`(추가수당형 · 빨간날 별도 1.5배)는 공휴일 근무 시간 전부에 1.5배를 따로 더하며 기본 시간 밖 연장 1.5배와 각각 더합니다(같은 6h = 81,819원). 5인 미만 법정 기준이면 0원이지만 날짜 상세에 `공휴일 (성탄절) — 공휴일 가산 꺼짐 · 5인 이상 사업장 켜면 반영` 배지·안내가 나옵니다.
- **특근(휴무일 근무) 수당 (`specialWorkExtra`·`specialWorkFormula`)**: `특근`을 켜면 월급제는 휴무일 근무 시간 × 통상시급 × 1.5(6h = 81,819원)를 `특근수당`으로 더하고(기본 시간 창·연장과 같은 시간을 두 번 세지 않음), 시급제는 5인 이상일 때 0.5배 가산, 5인 미만은 표시만 남습니다. 날짜 상세·`BREAKDOWN`·`내 예상 급여명세서`·CSV·텍스트에 `특근수당`과 `휴일수당`이 각각 보이고 `gross`·`taxable`·`net`에 반영됩니다.
- **저장·백업**: `Workplace.holidayPayMode`가 JSON 백업·내용 지문·복원 검증에 포함됩니다(예전 백업·모르는 값은 `legal`).
- **검증**: JVM 단위 테스트 전체 통과 — 특근·공휴일(성탄절·설날·추석·대체공휴일) 4조합, 토글 truth-table(특근·공휴일·야간·5인 이상·기본 시간·휴게·휴가·결근·고정수당·식대·추가지급·세금·실제 입금액), 접이식 설정 5묶음, compact 버튼 계약. 릴리스 노트: [docs/releases/v0.2.7.md](docs/releases/v0.2.7.md)
- **실기기 미검증**: 360dp에서의 캡슐 버튼 간격, 접이식 설정 펼침·스크롤 위치, 날짜 상세 공휴일·특근 수당 줄, [기본급·기준 수정] 창은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.6 새 기능

- **태블릿 가로 팝업 글자 사라짐 수정 (`CappedScrollView`·`FormDialogBox`)**: 업데이트 팝업을 포함한 모든 다이얼로그가 `FormDialogBox`(화면 85%·창 높이 상한) 안의 `CappedScrollView`(항상 MATCH_PARENT·WRAP_CONTENT·weight 0, 측정 중 LayoutParams 불변)로 스크롤됩니다. 스크롤 최대 높이는 `max(72dp, 예산 − 제목·버튼·패딩 높이)`이라 짧은 가로 창에서도 본문이 0px로 찌그러지지 않습니다.
- **달력 좌우 스와이프 (`CalendarSwipe`)**: 달력 격자를 왼쪽으로 밀면 다음 달, 오른쪽으로 밀면 이전 달. |dx| > |dy|×1.3이고 48dp 이상 끌거나 빠른 가로 플링(120dp/s)일 때만 반영하며, 탭·길게 누르기·세로 스크롤은 그대로 동작합니다.
- **연도·월 선택 (`MonthPicker`)**: 「2026년 12월 ▾」 단추를 누르면 연도(±10년)·월(1~12) `NumberPicker` 2개와 `오늘`/`취소`/`이동`이 있는 창이 열립니다.
- **헤더 가운데 정렬·요약 줄 (`CalendarSummary`)**: `FrameLayout`+`Gravity.CENTER`로 「2026년 12월 ▾」이 정확히 화면 50%에 옵니다. 요약 줄은 빈 달 `1월 · 등록된 근무 없음`, 근무 달 `12월 예상 1,240,000원 · 근무 12일` 한 줄 말줄임입니다.
- **정직원(월급제) 기본 출퇴근 시간·자동 연장 1.5배 (`RegularHours`)**: 근무지 편집 맨 위 전체 폭 `시급제 (알바)` / `월급제 (정직원)` 토글 아래에 `월 기본급 (원)` → `기본 출퇴근 시간 (예: 16:00~22:00)` → `한 달 고정 휴무일 (회)` → `연간 유급휴가` 순서. 기본 시간 안은 월 기본급 포함(추가 0원), 범위 밖은 통상시급 × 1.5 자동 연장, 22:00~06:00 겹침은 +0.5배 야간 가산(켜고 끔). 190만 원·16:00~22:00이면 통상시급 9,091원, `14:00~22:00` 연장 2h=27,273원, `16:00~24:00` 연장 2h+야간 2h=36,364원. 달력에 알바·정직원이 둘 다 있으면 `전체 / 알바 / 정직원` 칩.
- **정기 휴무·추가 휴무·유급/무급 휴가 (`LeaveEntry`·`LeaveBalance`)**: 달력 날짜를 누르면 날짜 상세 위쪽에 `근무` | `정기 휴무` | `추가 휴무` | `유급 휴가` 탭. 정기 휴무 `X/6일 (남음 M일)`, 추가 휴무 사유 프리셋(대체휴무·회사휴무·개인사정), 유급 휴가(연차 1일·반차 0.5일·경조사·병가·무급)와 `잔여 연차 Z일`. 기록마다 `[수정]`·`[삭제]`, 달력 칸 태그 `휴무`·`추가휴무`·`연차`·`반차`·`유급`·`무급`, 휴무일 출근은 `특근`. 급여·통계 탭 `휴무 · 유급휴가 현황` 카드.
- **내 예상 급여명세서·실제 입금액 비교 (`Payslip`)**: 지급 내역(기본급·고정수당·비과세 식대·연장수당 1.5배·야간수당 0.5배·특근수당·주휴·식대·유급 휴가·추가 지급)과 공제 내역, `예상 실수령액 (총지급 − 총공제)`, `명세서 텍스트 복사`·`공유`. `실제 입금된 금액 (원)`을 넣으면 `일치 (0원)` / `덜 들어옴 (-XX,XXX원)` / `더 들어옴 (+XX,XXX원)`을 바로 보여 주고 월별로 저장합니다(백업 포함).
- **저장·백업**: `Workplace.regularStartMin`·`regularEndMin`·`nightAllowance`·`annualPaidLeaveDays`, `leaves`·`deposits` 배열이 JSON 백업·내용 지문·복원 검증에 포함됩니다. 예전 백업은 기본값으로 안전하게 읽습니다.
- **검증**: JVM 단위 테스트 전체 통과. 릴리스 노트: [docs/releases/v0.2.6.md](docs/releases/v0.2.6.md)
- **실기기 미검증**: 태블릿 가로 팝업 글자 표시, 스와이프 손맛, 연·월 피커, 360dp 헤더·요약·태그, 정직원 시간 피커, 날짜 상세 4탭, 급여명세서 카드 렌더링은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.4 새 기능

- **시급제(알바) / 월급제(정규직) 모드 분리 (`Workplace.payType`)**: 근무지 추가·수정 창 맨 위의 선택 칩 `시급제 (알바)` / `월급제 (정규직)`으로 급여 모드를 고릅니다. 고른 모드의 입력칸만 보입니다 — 시급제는 시급·최저시급 안내·주휴수당·식대·수당, 월급제는 월 기본급·한 달 고정 휴무일·월 고정 수당·월 비과세 식대·통상시급(자동 `(기본급 + 고정수당) ÷ 209` 또는 직접 입력). 예전 백업에 `payType`이 없으면 월 기본급이 있을 때만 월급제로 읽습니다.
- **월 고정 수당·월 비과세 식대 (`fixedAllowance`·`fixedMealNonTax`)**: 직책·자격·포괄고정 수당처럼 매달 고정인 과세 수당과 월 고정 식대를 입력합니다. 식대는 **월 200,000원까지 비과세, 초과분은 자동 과세**로 안내·계산합니다.
- **당월 추가 지급·차감 (`PayAdjustment`)**: 상여금·인센티브·교통비·가불·기타 차감 프리셋 칩과 직접 입력(항목명·금액·지급/차감·과세/비과세·귀속 월 `yyyy-MM`·근무지 공통/특정). 급여·통계 탭 `ADJUSTMENTS` 카드에서 1탭 추가·수정·삭제하고, 항목별 상세에도 한 줄씩 표시합니다. 과세 지급은 3.3%·4대보험 공제 대상에 포함, 비과세는 제외, 차감(가불 등)은 공제 뒤 실수령액에서 뺍니다.
- **연차·반차·무급휴가·특근 (`Shift.leaveType`·`specialWork`)**: 근무 편집 창에서 근무 상태(근무/연차(유급)/반차(유급)/무급휴가)와 `특근`을 고릅니다. 시급제는 연차 8h·반차 4h × 시급으로 유급 처리하고, 월급제는 기본급에 포함(결근 차감 없음), 무급휴가는 급여·결근 차감 없음. 월급제 고정 휴무 대비 **`고정 휴무 4일 · 특근 2일`** 한 줄 배지를 보여 줍니다.
- **항목별 계산식 한 줄 (`PayFormula`)**: 항목별 상세·CSV·텍스트 내보내기에 `연장 2.0h × 11,962원 × 0.5`, `식대 5,000원 × 5일`, `과세 2,429,905원 × 3%`처럼 계산 방법을 함께 적습니다.
- **연봉·퇴직금 간편 계산 (`PayEstimate`)**: 급여·통계 탭의 접을 수 있는 카드에서 월급 × 12 연봉 환산과 평균 월급·재직 개월 수로 예상 퇴직금(`1일 평균임금 × 30일 × 재직일수 ÷ 365`) 참고치를 계산합니다(참고용 고지·1년 미만 안내 포함).
- **벤치마크**: 하우머치·TICA·기그·시프티·카피오·스텝노트·위스토어·도토·PayTools·월급계산기끝판왕 10종의 기능을 조사해 반영·보류 항목과 출처를 [docs/BENCHMARK.md](docs/BENCHMARK.md)에 정리했습니다.
- **검증**: JVM 단위 테스트 전체 통과 — 모드 분리 `payType` 왕복·구버전 하위 호환, 고정 수당·식대 200,000원 비과세 분리, 추가 지급·차감 계산·백업 검증, 연차·반차·무급휴가·특근, 계산식·연봉·퇴직금, 버전·문서·6개 언어 README.
- **실기기 미검증**: 모드 칩 전환 시 입력칸 표시, 근무 상태 칩·특근 토글·달력 칩, 추가 지급·차감 편집 창, 연봉·퇴직금 접기 카드의 실제 렌더링은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.3 새 기능

- **폼 하단 버튼 고정 (`FormDialogBox`·`showFormDialog`)**: 근무지 추가/수정·근무 추가/수정·템플릿 편집처럼 내용이 긴 폼에서 스크롤 영역이 화면을 다 먹어 `취소` / `추가` / `수정 저장` 버튼이 화면 밖으로 밀리던 버그를 고쳤습니다. 스크롤 영역을 `new LinearLayout.LayoutParams(-1, 0, 1f)`(weight=1)로 두고, 상자를 화면 높이의 85%가 상한인 커스텀 `FormDialogBox`로 감싸 내용이 길면 스크롤만 줄고 버튼은 항상 하단에 남습니다(내용이 짧으면 상자도 내용만큼만 커집니다).
- **커스텀 월간 달력 (`openDatePicker`)**: 플랫폼 `DatePickerDialog`와 피커 스타일을 걷어내고 앱이 직접 그린 불투명 달력으로 바꿨습니다 — `<` `>` 달 이동, `2026년 12월`, `일~토` 요일, 공휴일·오늘·선택 표시, `오늘` 버튼, 하단 고정 `취소`/`확인`. ColorOS·기기 테마와 무관하게 항상 같은 달력이 뜹니다.
- **숫자만 바꾸는 24시간 시간 피커 (`openTimePicker`)**: 원형 시계판 대신 `NumberPicker` 2개(시 00~23 · 분 00~59, 두 자리 표시, 순환 스크롤, 숫자를 눌러 키보드 직접 입력)를 씁니다. `00`·`15`·`30`·`45` 분 빠른 칩, 하단 고정 `취소`/`확인`.
- **정규직(월급제) 지원 (`baseSalary`·`monthlyOffDays`)**: 근무지 설정에 **월 기본급 (원/월, 정규직·선택)** 과 **한 달 고정 휴무일 (회, 선택)** 을 더했습니다. 월 기본급을 입력하면 그 근무지는 월급제로 계산합니다 — 세전 = 월 기본급 + (5인 이상 연장/야간/휴일 가산수당) + 식대 - 결근 차감(주휴수당은 기본급에 포함), 3.3%·4대보험 공제는 식대(비과세) 제외 과세 대상에 그대로 적용. 비우거나 0이면 기존 시급제 계산 그대로입니다. 근무지 목록·급여 요약·달력 한 줄 요약에 `월급제 · 기본급 2,500,000원 · 월 고정 휴무 4일`처럼 표시되고, JSON 백업·복원·내용 지문에도 반영됩니다(예전 백업은 0으로 안전하게 읽음).
- **검증**: JVM 단위 테스트 전체 통과 — weight=1·85% 상한, 플랫폼 피커 0건, `NumberPicker` 계약, 커스텀 달력, `baseSalary`/`monthlyOffDays` 왕복·클램프·구버전 백업, 월급제 계산·공제·주휴 0, 시급제 하위 호환, 백업 지문, 버전·문서·6개 언어 README.
- **실기기 미검증**: 640dp 세로폰·가로 회전·태블릿에서 폼 하단 버튼 노출, ColorOS에서 커스텀 달력·`NumberPicker` 휠/키보드 입력, 월급제 근무지의 달력 요약 줄바꿈은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.2 새 기능

- **잔여 TOCTOU 마감 (`AppUpdater.apkFileIntact`·`ScanProvider.openFile`)**: `apkFileIntact`가 `isSymlink`/`isFile` 확인 뒤 `RandomAccessFile`로 경로를 다시 열던 틈을 없앴습니다. 이제 `isRegularNoFollow`로 일반 파일인지 본 뒤 `FileChannel.open(…, READ, LinkOption.NOFOLLOW_LINKS)`로 한 번만 열고(여는 순간 링크면 실패), 연 직후 다시 일반 파일인지 확인한 다음 같은 채널에서 위치 지정 읽기(`ch.read(buf, position)`)로 머리 4바이트와 EOCD 꼬리 창을 읽습니다(크기도 `ch.size()`). `ScanProvider.openFile`은 `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`(쓰기 모드는 `O_WRONLY | O_CREAT | O_TRUNC | O_NOFOLLOW | O_CLOEXEC`, 0600)로 열고 `Os.fstat(fd).st_mode`의 `S_ISREG` 확인 뒤 `ParcelFileDescriptor.dup(fd)`로 넘깁니다.
- **HTML5 숫자 문자 참조 (`AppUpdater.decodeNumericCharRefs`)**: `rel` 속성 값을 HTML5처럼 해석합니다 — `canon&#105;cal`·`&#x63;anonical`도 canonical입니다. `&#0;`·서로게이트(`&#xD800;`–`&#xDFFF;`)·`&#x110000;` 이상(자릿수가 아무리 길어도)은 `U+FFFD`, C1(`&#x80;`–`&#x9F;`)은 windows-1252로 옮깁니다(`&#x80;`→€, `&#x85;`→…, `&#x9F;`→Ÿ, 표에 없는 0x81·0x8D·0x8F·0x90·0x9D는 그대로). 공백이 되는 참조는 `&#9;`·`&#10;`·`&#12;`·`&#13;`·`&#32;`뿐이라 `&#x85;`·`&#0;`·`&#xA0;`·`&#x3000;`은 토큰 구분자가 아니고, 세미콜론 없이 뒤가 ASCII 영숫자/`=`면 참조로 읽지 않습니다.
- **ASCII 대소문자만 무시 (`AppUpdater.asciiEqualsIgnoreCase`)**: 문자열 전체를 `toLowerCase(Locale.ROOT)`/`equalsIgnoreCase`로 접으면 터키어 `ı`(U+0131)·`İ`(U+0130)·Kelvin `K`(U+212A) 같은 비ASCII 글자가 ASCII와 같아집니다 → `rel`·`canonical`·hex 비교를 ASCII A–Z만 접도록 바꿨습니다(`String.equalsIgnoreCase` 제거).
- **실용 개선 — SHA-256 백업 내용 지문 (`PayStore.backupSignature`·`BackupStamp` 5칸·`changeHint`)**: 백업 스탬프를 `atMs|건수 3개|내용지문(64자 hex)`로 저장합니다. 지문은 exportedAt만 고정한 `encode` 문자열의 SHA-256이라 백업 시각과 무관하고, 지금 데이터(메모·시급·시간·이름 등)가 바뀌면 달라집니다. 건수가 같아도 지문이 다르면 `이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다.`, 지문까지 같으면 `지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.`를 보여 줍니다(예전 4칸 스탬프는 건수로만 비교).
- **복원 요약 지문 (`RestoreDelta`)**: 복원 완료 요약이 복원 전·뒤와 마지막 JSON 백업의 지문을 견줘 건수가 같아도 `기록 수는 같지만 내용이 달라졌습니다.` / `없음 — 마지막 JSON 백업과 내용이 같습니다.`로 알립니다. 안내창 안쪽 272dp(360dp 화면)에서 가장 긴 토큰도 들어가고 공백에서 줄바꿈하며, 본문 `op_text_secondary`·힌트 `op_warning` 대비는 라이트·다크 모두 ≥ 4.5:1입니다.
- **검증**: JVM 단위 테스트 **2,025/2,025 통과** — `apkFileIntact` `NOFOLLOW_LINKS`·위치 읽기·FIFO, `ScanProvider.openFile` `O_NOFOLLOW`·`S_ISREG`·`dup`, 숫자 참조(0·서로게이트·범위 초과·windows-1252 C1·ASCII 공백) 두 경로 청크, `asciiEqualsIgnoreCase` ı/İ/K, `backupSignature` 내용 변화·`BackupStamp` 5칸·`changeHint`·`RestoreDelta`, 360dp 줄바꿈·대비, 절대 규칙·6개 언어 README.
- **실기기 미검증**: `FileChannel.open(…, NOFOLLOW_LINKS)`·`Os.open(O_NOFOLLOW)`·`Os.fstat`·`ParcelFileDescriptor.dup` 경로의 업데이트 설치·카메라 촬영 화면, 복원 완료 다이얼로그의 새 지문 문단 줄바꿈은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.1 새 기능

- **한글 제목이 든 canonical 태그 예산을 글자(코드 포인트)로 (`AppUpdater.CANONICAL_WINDOW`·`windowStartCodePoints`·`countCodePoints`)**: 스트림 스캐너가 canonical 요소 창을 400바이트로 세어 한글 제목 130자(≈390바이트)만으로도 요소를 잘라 canonical 링크를 놓치던 불일치를 고쳤습니다. 이제 두 경로(문자열·스트림) 모두 **4096글자(코드 포인트)** 로 세고 UTF-8 연속 바이트(`10xxxxxx`)는 새 글자로 세지 않습니다 — 한글 제목 1400자(4200바이트)가 든 `<link … rel="canonical" …>` 태그를 `v0.2.1`로 읽고, 4200자는 버려 첫 링크로 떨어집니다. 창 끝의 조각 태그(`v0.2.`)도 버립니다(`firstTagInCutElement`). `rel="canonical\u000balternate"`(수직 탭 U+000B)은 canonical이 아님을 재확인했습니다.
- **업데이트 APK 제공자 TOCTOU 방어 (`UpdateProvider.openFile`·`AppUpdater.storeVerifiedApk`)**: `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`으로 한 번에 열고 `Os.fstat`의 `S_ISREG` 확인 뒤 `ParcelFileDescriptor.dup`으로 넘깁니다. 남은 `.part`는 먼저 지우고 연 뒤 링크·비일반 파일이면 거절합니다(하드 링크된 `.part` 보호).
- **`MAX_AT_MS` 시각 상한 (`BackupStamp`·`ScanStamp`)**: `253402250399999`(UTC+14에서도 9999-12-31 23:59) — 16~18자리 시각(다섯~여덟 자리 연도)은 거부하고 `encode`·`label`은 보정합니다. UTC·KST·UTC+14·UTC−12·뉴욕 모두 16자 날짜.
- **C1 제어 문자(`U+0080`–`U+009F`, U+0085·U+009B)**: `Json.quote`가 `\uXXXX`로 이스케이프하고 `PayStore.cleanText`·`unsafeCharCount`가 `Character.isISOControl`으로 제거·집계합니다.
- **실용 개선 — JSON 백업 복원 완료 요약 (`RestoreDelta`)**: 설정 `백업 · 복원`에서 복원을 마치면 `복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개` / `달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건)`과 마지막 JSON 백업(`BackupStamp`)과의 차이를 함께 보여 줍니다.
- **복귀 재렌더 (`MainActivity.lastRenderedDay`)**: 다른 앱에 다녀오는 사이 날짜가 바뀌면(자정) `onResume`이 달력의 '오늘' 표시·급여일 D-day를 다시 그립니다.
- **검증**: JVM 단위 테스트 **1,999/1,999 통과** — 한글 제목 1400·4200자, 경계 401종 전수, 잘못된 UTF-8, `rel` 토큰·수직 탭, `O_NOFOLLOW`·`S_ISREG` 계약, 하드 링크 `.part`, `MAX_AT_MS` 5개 시간대, C1, `onResume`, `RestoreDelta`, 대비·360dp 계약·절대 규칙, 6개 언어 README.
- **실기기 미검증**: `Os.open(O_NOFOLLOW)`·`fstat`·`dup` 업데이트 설치 화면, 자정 복귀 재렌더, 복원 완료 다이얼로그의 달라진 점 문단 줄바꿈은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.0 새 기능

- **스트림 HTML 스킵 수정 (`AppUpdater.htmlSkip`·`readHtmlTag`)**: 바이트 스캐너가 태그 안 따옴표 속성 값 안의 `<!--`·`<![CDATA[`를 주석/CDATA로 잘못 읽어 뒤의 canonical 링크를 삼키던 불일치를 고쳤습니다. `<a title="<!--">…<link rel="canonical" href="…">` 같은 정상 HTML에서 스트림 경로만 앞의 옛 릴리스 링크로 떨어졌는데, 이제 `htmlState`에 `tagQuote` 칸을 더해 `<` 뒤 첫 글자부터 태그 안(`sub = 5`)으로 보고 문자열 경로와 같은 `attrStep` 규칙으로 따옴표를 `=` 뒤에서만 열고 따옴표 밖 `>`에서 태그를 닫습니다. 빈 선언 `<!>`는 제 `>`에서 닫히고 bogus 선언 안의 `<`는 선언을 다시 시작하지 않습니다. 12종 페이지 × 1~40·64바이트 청크로 `tagFromHtml`·`readHtmlTag` 같은 결과(canonical `v0.2.0`)를 고정했습니다.
- **ABOUT 앱 정보 카드 정돈 (`AppFacts.versionLine`·`featureSummary`)**: 설명 줄 `현재 버전 v0.2.0 · 권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES`와 기능 요약 캡션 `4탭(캘린더 · 급여·통계 · 스캔 · 설정) · 주휴수당·가산·공제 · 사진 OCR · JSON 백업 · GitHub 업데이트`.
- **실용 개선 — 달력 요약에 근무일수 + 최대 두 줄 (`MainActivity.monthSummaryLine`)**: `12월 예상 1,234,567원 · 근무 12일 · 96시간 30분 · 급여일 D-3 · 지난달 대비 +50,000원`처럼 근무일수·총 시간을 앞에 두고 줄바꿈을 허용해 360dp에서도 급여일 D-day·지난달 대비가 잘리지 않습니다. `NarrowLayout.CALENDAR_SUMMARY_DP = 40`, `CALENDAR_CHROME_DP` 224(360×640 주 행 6주 62.3dp·5주 75.0dp).
- **전수 회귀 재확인**: AppUpdater `rel` 토큰 목록·비ASCII U+FFFD·`attrStep`·0바이트 64/65·`.part` 6시간·링크된 `updates` 디렉터리 방어, `PayStore`·`BackupStamp`·`ScanStamp`·`DocumentParser`·`OcrMessages` 경계, 360dp·태블릿 배지/스탬프 대비 6쌍 ≥ 4.5:1.
- **검증**: JVM 단위 테스트 **1,955/1,955 통과** — 태그 따옴표 속성 값 주석 12종 × 1~40·64바이트 청크, 빈 `<!>`·bogus 선언, 0바이트·`.part`·심링크, 코어 경계, ABOUT 연결, 달력 두 줄 예산·주 행 높이, 대비 6쌍, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 360dp 달력 요약 두 줄·ABOUT 기능 요약 줄바꿈과 다크 대비 체감, 실제 GitHub 릴리스 페이지의 따옴표 속성 값 `<!--` 표기는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.9 새 기능

- **실용 개선 — 백업 이후 변경 감지 힌트 (`BackupStamp.changeHint`, 설정 `내보내기 · 백업` 카드)**: `마지막 JSON 백업: …` 줄 아래에 백업 시점 건수와 지금 근무지·근무·템플릿 수를 견준 한 줄을 보여 줍니다. 모두 같으면 `지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.`, 하나라도 다르면 `이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건`처럼 바뀐 항목만(근무지→근무→템플릿 순서, 천 단위 쉼표) 적고 주의 색(`op_warning`)으로 강조합니다. 저장값이 없거나 깨졌으면 힌트를 만들지 않습니다(null).
- **HTML `rel` 토큰 목록 (`AppUpdater.relHasCanonical`)**: HTML5처럼 `rel`을 ASCII 공백으로 나눈 토큰 목록으로 읽어 한 토큰이 정확히 `canonical`이면 인정합니다(`rel="canonical alternate"`·`alternate canonical`·탭/줄바꿈 구분 인정, `canonicalize`·`canonicalx`·`xcanonical`·`data-rel` 거부, NBSP U+00A0은 토큰 구분자 아님).
- **스트림 스캐너 비ASCII 처리 불일치 수정 (`AppUpdater.canonicalTagOf`)**: 바이트 스캐너가 요소 문자열의 비ASCII 바이트를 ASCII 공백으로 바꿔 `rel="canonical\u00a0alternate"`가 스트림 경로에서만 canonical로 읽히던 문제를 U+FFFD 대체 문자로 고쳤습니다(문자 경로 `isCanonicalElement`와 같은 판정).
- **태그 안 `<`·닫힌 값 뒤 붙은 특성 재확인**: `rel="canonical"href="…"`·`href="…"rel="canonical"`·홑따옴표·`rel="canonical"<href=…`·`<a <link rel="canonical" …>`·`<a x=<y rel="canonical" …>`·`title="<a>"` 19종 페이지를 `tagFromHtml`·`readHtmlTag` 1~40·64바이트 모든 청크 경계에서 같은 결과로 고정했습니다.
- **링크된 `updates` 디렉터리 방어 (`AppUpdater.cleanupStaleApks`)**: 디렉터리 자체가 심볼릭 링크면 링크를 따라가지 않고 0을 돌려줍니다. 고아 `.part` 6시간 경계(정확히 6시간 보존·+1ms 삭제), `readHtmlTag` 0바이트 64/65 경계, `BackupStamp`·`ScanStamp` 16/17자리 시각·int 오버플로우·전각/아랍어 숫자 경계를 재확인했습니다.
- **코어·4탭 회귀 재확인**: `PayStore`·`DocumentParser`·`ShiftSearch`·`RecentMonths`·`WeeklyAudit` 회귀 표본과 4탭(`TABS`)·`configChanges`·360dp·태블릿 최대 720dp·다이얼로그 폭 계약.
- **검증**: JVM 단위 테스트 **1,929/1,929 통과** — `BackupStamp.changeHint`, `relHasCanonical`, 스트림 U+FFFD, HTML 19종 × 1~40·64바이트 청크, 0바이트 64/65, `.part` 6시간·링크된 `updates` 디렉터리, 스탬프 경계, 코어 5종 회귀, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 360dp 백업 변경 감지 힌트 두 줄·주의 색 체감, 실제 GitHub 릴리스 페이지의 다중 토큰 `rel`·NBSP 표기는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.8 새 기능

- **HTML canonical `rel` 따옴표 인식 (`AppUpdater.isCanonicalElement`)**: 다른 속성 값 안에 글자로 들어 있는 `rel='canonical'`(예: `<link title=" rel='canonical'" href="…v9.9.9">`)은 이제 canonical이 아닙니다. HTML5처럼 태그 이름 → 속성 이름 → `=` → 속성 값 순서로 읽어, 진짜 canonical 링크(`v0.1.8`)가 가짜 요소에 이기지 않습니다. `data-rel`·`canonicalize`·`href="…?rel=canonical"` 거부, 쌍따옴표·홑따옴표·따옴표 없는 값·`=` 공백·`href` 뒤 `rel`·대문자·`title="a>b"`·`/>`는 그대로 인정합니다.
- **HTML5 구조·혼합 속성 재확인**: DOCTYPE 내부 서브셋(첫 `>`에서 끝남), 빈 주석 `<!-->`·`<!--->`, `--!>`·`--!!>`, CDATA `]]>`, `attrStep` 혼합 속성 13종 페이지를 `tagFromHtml`·`readHtmlTag` 1~40·64바이트 모든 청크 경계에서 같은 결과로 고정했습니다.
- **백업 검증·복원 날짜·id 규칙 일치 (`Shift.isIsoDate`, `BackupValidator`)**: 정확히 10자리 ASCII `yyyy-MM-dd`만 날짜로 봅니다(`-2026-12-10`은 검증 경고와 같이 복원에서도 빠짐). 제어문자가 붙은 날짜·id는 `cleanText` 뒤 값으로 판정해 중복 id·없는 근무지 참조 경고와 `cleanedChars`가 실제 복원과 일치합니다.
- **멈춘 0바이트 스트림 문구 통일 (`BackupValidator.STALLED_MESSAGE`·`ScanIntake.STALLED_MESSAGE`)**: 0바이트만 64번 넘게 돌려주며 멈춘 저장소 스트림은 백업 복원·사진 읽기 모두 `파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.`로 안내합니다.
- **내보내기 결과 1회 전달·저장 실패 안내 (`MainActivity`)**: 회전·테마 설정은 `configChanges`, 테마 `recreate()`는 상태로 넘기고, 대기 글은 캐시 파일에서 한 번만 읽습니다. 새 저장이 실패하면 지난 성공 안내(`exportNotice`)를 지웁니다.
- **검색어 80자 경계 (`ShiftSearch.normalizeQuery`)**: 80자에서 자를 위치가 이모지(서로게이트 쌍)의 앞쪽 절반이면 이모지를 통째로 버립니다.
- **실용 개선 — 마지막 문서 분석 결과 한 줄 (`ScanStamp`, 스캔 탭 카드)**: `최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식` / `… · 실패 · 문서 항목을 찾지 못했습니다` / `… · 실패 · 사진에서 글자를 읽지 못했습니다`를 보여 줍니다(없으면 `아직 문서를 분석한 적이 없습니다.`).
- **재확인**: 요약 배지 3색조·스탬프 캡션의 라이트·다크 대비 ≥ 4.5:1, `tag()` 뒤 `setSingleLine(false)` 줄바꿈, `rethemeOpenDialog`→`render`→`updateActiveDialogWidth` 순서와 닫힌 다이얼로그 폭 미변경.
- **검증**: JVM 단위 테스트 **1,896/1,896 통과** — canonical 따옴표 인식, HTML5 구조 13종 × 1~40·64바이트 청크, 백업 날짜·id 규칙, `STALLED_MESSAGE`, `ShiftSearch` 서로게이트 경계, `ScanStamp`, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 360dp 요약 배지·`ScanStamp` 한 줄 표시, SAF 제공자의 0바이트 멈춘 스트림 안내 실제 표시, 테마 `recreate()` 중 내보내기 결과 전달은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.7 새 기능

- **HTML 속성 따옴표 짝(prevSig) 버그 수정 (`AppUpdater.attrStep`, `ATTR_DQ/SQ/EQ`, `elementAttrStateAt`)**: 값 따옴표는 HTML5 속성 규칙대로 `=` 뒤에만 열고, 닫힌 인용부호 뒤 속성 이름 자리에 홀로 남은 따옴표는 무시합니다. `<a x="1" "><a href="/x/releases/tag/v0.1.0">x</a><link rel="canonical" href="/x/releases/tag/v0.0.9">`가 예전에는 앞 링크의 `v0.1.0`을, 지금은 canonical의 `v0.0.9`를 돌려줍니다. `tagFromHtml`과 `readHtmlTag` 두 스캐너가 같은 상태 기계를 씁니다.
- **전각·아랍어-인도 16진수·숫자 우회 거부 (`Json.isAsciiInt`, `DateTimeInput`, `GlassOpacity`, `AppUpdater.leadingInt`, `DocumentParser`)**: `Long.parseLong`/`Integer.parseInt`가 읽던 유니코드 숫자(`１２０００`·`١٢٠٠٠`)를 백업 문자열·시각 입력·버전 비교·문서 금액에서 거부하고 ASCII 0-9만 받습니다. `Json.isHex4`도 계속 ASCII 4자리 hex만 허용합니다.
- **`NOFOLLOW_LINKS` 열기(TOCTOU 방어)**: `AppUpdater.fileMatchesSha256`, `MainActivity.readPendingExport`·`restoreScanBitmapFromCache`, `LocalOcr.sha256Hex`가 링크 검사 뒤 `Files.newInputStream(..., NOFOLLOW_LINKS)`로 열어 검사와 열기 사이의 링크 치환을 막습니다.
- **BOM-only 파일 empty 처리·손상 백업 문구 일관성 (`BackupValidator.EMPTY_MESSAGE`·`CORRUPT_PREFIX`)**: `\uFEFF`만 있는 파일도 빈 백업 문장으로 안내하고, 문법이 깨진 백업은 공통 접두+줄·칸으로 안내합니다.
- **재확인**: `readHtmlTag` 0바이트 스트림의 잘린 태그 미반환, `cleanupStaleApks` 고아 `.part` 6시간 경계, 요약 배지 360dp 줄바꿈·접근성 설명, `rethemeOpenDialog` 상태 유지, 근무지 수정·삭제 뒤 급여·통계·최근 비교 즉시 갱신.
- **실용 개선 — 마지막 JSON 백업 시각·건수 (`BackupStamp`)**: 설정 `내보내기 · 백업` 카드에 `마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개` 한 줄을 보여 줍니다(백업한 적이 없으면 `아직 JSON 백업을 저장한 적이 없습니다.`).
- **검증**: JVM 단위 테스트 **1,866/1,866 통과** — prevSig 따옴표 짝·청크 경계, 전각/아랍어 숫자 거부, `NOFOLLOW_LINKS` 심링크 거부, BOM-only empty, `BackupStamp`, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 360dp 요약 배지 줄바꿈·`BackupStamp` 한 줄 표시, 앱 전용 캐시에 심긴 링크의 `NOFOLLOW_LINKS` 거부, 실제 GitHub 릴리스 페이지의 따옴표 짝 재현은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.6 새 기능

- **고아 `.part` 정리 6시간 시간 경계 (`AppUpdater.cleanupStaleApks`)**: 업데이트 폴더의 `PayCal-*.apk.part`는 이제 마지막 수정 뒤 **6시간을 넘은 것만** 지웁니다(`PART_STALE_MS` = 21,600,000ms). 진행 중인 다운로드 조각일 수 있는 최근 `.part`(정확히 6시간 포함)와 시계가 뒤로 간 파일은 보존하고, 6시간+1ms를 넘긴 고아 `.part`·옛 `.apk`·`.apk.sha256`·심볼릭 링크는 예전처럼 정리합니다. 기준 시각을 받는 `cleanupStaleApks(dir, keepName, nowMs)`를 추가해 JVM 테스트로 경계를 고정했습니다.
- **`Lang.format` 단일 패스 치환 (`Lang`)**: `{0}`·`{1}`·`{2}` 자리표시자를 왼쪽에서 오른쪽으로 한 번만 훑어 치환합니다. 인자 안에 들어 있는 `{2}` 같은 글자는 다시 치환되지 않습니다(`format("{0}|{1}|{2}", "a{2}", "b", "c")` → `a{2}|b|c`). 범위 밖·숫자 아님·null 인자·null 템플릿도 안전하게 처리하고, 기존 `Lang.f`·`Lang.t`는 그대로입니다.
- **`.sha256` 줄바꿈 경계 (`AppUpdater.parseSha256Text`)**: CRLF·LF뿐 아니라 단독 CR과 유니코드 줄바꿈(U+2028·U+2029)까지 줄로 나눠 해시를 읽습니다. 전각 공백(U+3000)·NUL은 해시 구분자로 받지 않고, 63/65자 hex·구분자 없는 hex 줄·다른 해시 두 개는 계속 거부합니다.
- **유니코드 줄바꿈 U+2028·U+2029 (`Json`·`PayStore`·`BackupValidator`)**: 백업 이름·메모의 U+2028·U+2029를 줄바꿈(`\n`)으로 정리하고 경고·`cleanedChars`에 셉니다. `Json.quote`는 `\u2028`·`\u2029`로 이스케이프하고, `PayStore.csv`는 따옴표로 감싸며, 수식 주입 판정도 U+2028·U+2029로 시작하는 셀을 위험으로 봅니다. `Json` 문법 오류의 줄·칸 계산도 U+2028·U+2029를 줄바꿈으로 셉니다.
- **중첩 64·0바이트·중간 BOM 경계 재확인 (`Json`·`BackupValidator`·`ScanIntake`)**: JSON 중첩 64단계(배열·객체·혼합 32+32)는 통과, 65단계는 `StackOverflowError` 없이 `ParseException`으로 거부합니다. 0바이트 스트림, 토큰 사이 중간 BOM, `Json.num`/`Json.bool` 문자열 BOM, 날것 제어문자 거절과 DEL·U+FFFE·U+FFFF 정리도 회귀 테스트로 다시 고정했습니다.
- **대량·윤년·해 넘김 정합성 (`ShiftSearch`·`RecentMonths`·`WeeklyAudit`)**: 1,742건 근무 데이터(2028-02, 윤년 2/29 포함)로 검색 정렬·기간 경계(3/1 제외)·필터·세전 추정, 최근 6/12개월 해 넘김·정산 시작일 28일, 윤년 주(2028-02-28~03-05) 주휴의 3월 귀속, 해 넘김 주(2026-12-28~2027-01-03) 주휴의 2027-01 귀속을 재검증했습니다.
- **OCR 메모리·예외·안내 문구 일관성 (`OcrSpec`·`OcrMessages`·`LocalOcr`·`GeminiOcr`)**: 빈 결과(`EMPTY_TEXT_MESSAGE`)·메모리 부족(`OOM_MESSAGE`)·기본 실패(`DEFAULT_FAILURE_MESSAGE`) 문장을 `OcrSpec` 공통 상수로 모아 기기 안 OCR과 Gemini API가 같은 문장을 씁니다. 실패 문장 규칙은 순수 Java `OcrMessages`로 분리해 `LocalOcr.describeFailure`가 위임합니다. `LocalOcr.prepare`는 ARGB 사본·축소/확대 중 `OutOfMemoryError`가 나면 중간 비트맵을 정리하고 원본으로 계속하며, `api.recycle()` 실패가 원래 예외를 가리지 않게 했습니다. `GeminiOcr`의 `OutOfMemoryError`도 메모리 부족 안내로 돌려줍니다.
- **실용 개선 — 급여·통계 요약 배지 (`PaySummaryBadges`, `MainActivity.addSummaryBadges`)**: `급여·통계` 탭 정산 요약 카드의 예상 실수령액·지난달 대비 배지 아래에 **월 목표까지 남은 금액 / 목표 초과 금액** 배지(`목표까지 123,456원 남음` · `목표 +12,345원 초과` · `목표 달성 · 100%`)와 **최저임금 충족 여부** 배지(`최저임금 충족 · 102%` / `최저임금 미달 · 97%`)를 한눈에 보여 줍니다. 문구는 `Lang.format`으로 만들고 배지마다 접근성 설명을 붙이며, 기존 `op_success`/`op_warning`/`op_primary_container` 팔레트 토큰만 써서 라이트·다크 단색 배경 규칙을 지킵니다.
- **검증**: JVM 단위 테스트 **1,820/1,820 통과** — `.part` 6시간 경계(5h59m59.999s·정확히 6h·6h+1ms·미래 시각·심링크), `Lang.format` 단일 패스(`{2}` 재치환 방지), `.sha256` CR/U+2028/U+2029, U+2028·U+2029 정리·CSV·이스케이프, 중첩 64/65, 0바이트·BOM, 1,742건 검색·추이·주휴, OCR 문구·OOM, `PaySummaryBadges`·UI 소스 계약, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 요약 배지의 360dp 좁은 화면 줄바꿈·다크 대비, OCR OOM 뒤 원본 비트맵 폴백, Android 앱 전용 `cache/updates`에서 6시간 경계 `.part` 정리, 실제 SAF 문서 제공자의 0바이트 반환은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.5 새 기능

- **심볼릭 링크 방어 (`AppUpdater`·`UpdateProvider`·`ScanProvider`)**: `isSymlink`·`apkFileIntact`(링크 거부·ZIP 로컬 헤더/EOCD 구조 검사)를 추가해 0바이트·잘린 대기 APK와 캐시에 심긴 링크를 설치 전에 걸러 냅니다. `fileMatchesSha256`는 링크면 false, `storeVerifiedApk`는 `.part`·dest 자리의 링크를 따라 쓰지 않고 링크를 먼저 지우며 업데이트 폴더가 링크면 거부합니다. `cleanupStaleApks`는 `PayCal-` 이름의 링크만 링크 자체를 지우고(끊어진 링크·keep 자리 링크 포함, 대상 파일 보존) 다른 앱 파일·실제 폴더는 남깁니다. `UpdateProvider.resolveApk`·`ScanProvider.resolve`도 링크를 거부합니다.
- **0바이트 스트림 방어 (`BackupValidator.readAll`·`ScanIntake.readLimited`)**: 문서 제공자(DocumentsProvider)가 `read()`에서 0바이트를 계속 돌려줘도 무한히 맴돌거나 파일을 잘라 읽지 않습니다(일시적 0은 이어 읽고 64번 연속 0이면 `IOException`). 백업 복원·사진 읽기·`AppUpdater.readHtmlTag`·`downloadBytes`·`readText`·`GeminiOcr`·`LocalOcr`의 모든 읽기 루프에 같은 규칙을 적용했습니다.
- **문서 중간 U+FEFF(BOM)·날것 제어문자 (`DocumentParser`·`AppUpdater`·`Json`)**: 라벨과 값 사이의 BOM·제로폭 문자를 지워 `시급: \uFEFF10,320원` 같은 줄의 금액을 읽습니다. `.sha256` 파일의 중간 BOM, 문자열 값의 BOM(`Json.num`/`Json.bool`)도 읽고, 문자열 안의 이스케이프되지 않은 제어문자는 손상된 JSON으로 거절합니다.
- **4탭 회전·다이얼로그 창 폭 (`NarrowLayout.dialogWindowWidthDp`, `updateActiveDialogWidth`)**: 모든 다이얼로그 창 폭을 min(520, 화면−32)dp 하나로 모으고, 회전·멀티윈도우 때 열려 있는 창 폭을 새 화면에 맞춥니다.
- **스캔 사본 잔류 정리**: 되살릴 상태가 없으면 `cacheDir/scan_photo.bin`을 지우고 복원 시 심링크·0바이트를 거부합니다. 카메라 촬영 사본 `cache/scans/capture.jpg`는 결과를 읽은 뒤·종료 시·새로 시작할 때 `ScanProvider.clearCapture`로 지웁니다.
- **날짜 상세 `[복제]`·`[수정]`·`[삭제]` 접근성·터치 보강**: `[삭제]`에 근무지·시간 접근성 설명을 붙이고 작은 버튼 최소 터치 높이를 44dp → 48dp로 올렸습니다.
- **검증**: JVM 단위 테스트 **1,755/1,755 통과** — 심링크 3종 정리·`apkFileIntact`·0바이트 스트림·문서 중간 BOM/제어문자·다이얼로그 창 폭·스캔 사본 정리·접근성, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 회전·멀티윈도우 다이얼로그 창 폭 재적용, `[삭제]` 접근성 설명·48dp 터치, 카메라 촬영 뒤 `capture.jpg` 정리, 실제 SAF 문서 제공자의 0바이트 반환은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.4 새 기능

- **날짜 상세 `[복제]` — 근무 한 건을 다른 날로 바로 복사 (`ShiftPlanner.copyShift`, `openShiftDuplicateDialog`)**: 날짜 상세의 각 근무 줄 아래 `[복제]` 버튼을 누르면 그 근무(근무지·시작·종료·휴게·결근·메모)를 다른 날짜에 그대로 복제합니다. 날짜는 버튼형 달력 피커나 빠른 선택 칩(`내일`·`모레`·`3일 후`·`다음 주 같은 요일`·`2주 후`)으로 고르고, 원래 날짜·대상 날짜에 같은 근무가 이미 있음·근무지가 사라진 기록은 복제하지 않고 안내합니다. 360dp에서도 근무지 이름이 밀리지 않게 버튼 줄을 이름 줄 아래에 따로 두었습니다.
- **한 화면 달력 세로 예산 (`NarrowLayout.calendarRowHeightDp`, `calendarCellFit`)**: 6주 달(2026년 8월·2027년 10월 등)과 360dp 좁은 화면·태블릿 가로에서 칸 내용이 잘리지 않도록, 화면 높이와 주 수로 주 행 높이를 계산해 칸마다 보여 줄 근무 칩 수(최소 1·좁은 화면 최대 2·태블릿 최대 3), `+N` 더보기, 하루 예상 급여 줄을 정합니다. 태블릿에서 달력 격자가 720dp로 가운데 정렬되는 폭을 칸 폭 계산에도 반영했습니다.
- **HTML5 빈 주석·`--!>`·CDATA 스캐너 수정 (`AppUpdater`)**: HTML5의 빈 주석 `<!-->`·`<!--->`는 여는 즉시 닫히도록 고쳤습니다(예전에는 문서 끝까지 주석으로 삼켜 바로 뒤의 canonical 링크를 보지 못했습니다). 주석은 `-->`뿐 아니라 `--!>`로도 끝나고(`--!->`는 끝이 아님), `<![CDATA[ … ]]>`는 `]]>`까지 한 구역으로 건너뜁니다(대소문자 무시, 안에 `>`가 있어도). `tagFromHtml`(문자)과 `readHtmlTag`(바이트 증분) 두 경로가 같은 규칙을 따릅니다.
- **`SharedPreferences` 타입 안전 (`SafePrefs`)**: `getInt`/`getLong`/`getString`/`getBoolean`은 저장된 타입이 다르면 `ClassCastException`으로 앱을 죽입니다. `getAll()` 맵에서 `instanceof`로 타입을 확인해 읽는 순수 Java `SafePrefs`(`getString`·`getBoolean`·`getInt`·`getLong`)를 추가하고 `UpdateCenter`·`MainActivity`·`OcrPrefs`·`ThemePreference`·`LauncherIcons`·`Views`의 모든 읽기를 `SafePrefs` 경유로 바꿨습니다(타입이 어긋난 값은 기본값).
- **스캔 탭 사진 캐시·다이얼로그 팔레트 즉시 재적용**: 스캔 탭에 첨부한 사진 바이트를 앱 전용 `cacheDir/scan_photo.bin`에 임시 사본으로 두어 테마 전환(`recreate`)·프로세스 재생성에도 사진과 안내를 되살립니다(사진 지우기·불러오기 실패·앱 종료 때 삭제, 회전은 `configChanges`로 재생성 없이 유지). 스캔 확인 창은 수정하던 값을 초안으로 유지하고, 요일 반복 등록·기기 글자 추출 안내·Gemini 확인 창·근무 복제 창도 야간/주간 모드 전환 때 입력값을 유지한 채 새 팔레트로 즉시 다시 그립니다.
- **검증**: JVM 단위 테스트 **1,710/1,710 통과** — HTML5 빈 주석·`--!>`·CDATA 16종 페이지 × `tagFromHtml`/`readHtmlTag`(1~24·64바이트 청크), `SafePrefs` 타입 불일치·숫자 범위, 전 소스 `SharedPreferences` 직접 타입 읽기 0건, 6주 달·360dp·태블릿 가로/세로 칸 예산, `ShiftPlanner.copyShift`, 스캔 사진 캐시, 다이얼로그 재그리기, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 360dp 좁은 화면·태블릿 가로/세로에서 6주 달의 실제 칸 높이와 칩·`+N`·급여 표시, `[복제]` 버튼·복제 다이얼로그 터치, 테마 전환 뒤 스캔 사진 복원, 실제 GitHub HTML의 빈 주석·CDATA 처리는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.3 새 기능

- **메인 탭(캘린더)을 네이버 캘린더처럼 「한 화면에 딱 달력만」으로 다시 짰습니다**: 달력 위·아래에 쌓여 있던 이달 요약 카드(목표 진행률·지난달 대비·통계·최저임금 안내), 주별 요약 칩 `WEEKS`, 빠른 등록 `QUICK ADD`, 출퇴근 타이머, 긴 안내 배너, 하단 버전 문구를 모두 걷어 냈습니다. 이제 달력 탭은 **초슬림 상단 바**(`<` `2026년 12월` `>` · `오늘` · `+` 근무 추가 · 테마 토글) + **얇은 한 줄 요약**(`12월 예상 1,234,567원 · 96시간 · 급여일 D-3 · 지난달 …`) + **화면 높이를 채우는 월간 달력 격자**만 있습니다. 스크롤 없이 한 화면에 달력 전체가 들어오고, 태블릿 가로에서는 달력이 720dp로 가운데 정렬됩니다.
- **달력 칸·선택 표시**: 7열(일~토), 일요일·공휴일 빨간 날짜, 토요일 파란 날짜, 오늘 진한 원형, **탭한 날짜는 기본색 2dp 테두리**(`selectedDate`는 회전에도 유지). 근무가 있는 날은 근무지 색 막대 칩(`6h`)과 하루 예상 급여(`6.5만`), 공휴일 이름을 보여 줍니다. **날짜 탭 → 불투명 날짜 상세**(근무별 `[수정]`·`[삭제]`, `+ 근무 추가`, 템플릿 1탭 추가, **요일 반복 등록**, 지난주 같은 요일 복사, 오늘이면 지금 출근/퇴근), **길게 누르기 → 다른 날로 빠른 복사**는 그대로입니다.
- **탭 역할 분리(3탭 → 4탭)**: **급여·통계** 탭에 정산 요약(급여일 D-day 배지 포함)·목표 막대·통계 요약·최근 6개월 비교·근무 기록 검색·항목별 상세·근무지별 집계·주차별 주휴수당 표를 모았고, **스캔** 탭을 새로 두어 사진 촬영·선택, 온디바이스 OCR·선택형 Gemini API, 복사·공유 글자 자동 기입을 한곳에 모았습니다. **설정** 탭에는 근무지·템플릿·출퇴근 타이머·**내보내기·백업**·OCR(Gemini API 키)·테마·리퀴드 글래스·아이콘 5종·업데이트·앱 정보가 들어갑니다. 공유받은 글자와 복사 감지 배너는 스캔 탭으로 열립니다.
- **사진 EXIF 회전 보정 + OOM 방어 (`PhotoOrientation`, `decodeScanBitmap`)**: 세로로 찍은 급여명세서 사진이 픽셀은 가로인데 EXIF Orientation 태그(1~8)로만 바로 서 있어 90° 누운 채 OCR되던 문제를 고쳤습니다. 방향을 풀어 정상 자세의 픽셀로 만든 뒤 미리보기·OCR에 넣고, 메모리 부족(`OutOfMemoryError`)이면 샘플을 두 배로 키워 다시 시도하며, 그래도 안 되면 앱이 죽지 않고 사진 첨부 오류로 안내합니다.
- **OCR 견고성**: `LocalOcr`은 기기에 복사한 `tessdata`를 크기뿐 아니라 **SHA-256**까지 대조해 손상된 파일을 다시 복사해 복구합니다(복사 직후 해시 불일치도 거부). `GeminiOcr`는 키를 붙여넣을 때 섞이는 공백·줄바꿈·BOM·제로폭 문자를 걷어 내고(`stripKeyNoise`), 연결·응답 타임아웃과 인터넷 없음을 한국어로 안내하며, 401·403·429 응답의 서버 설명을 키를 지운 채(`redact`) 덧붙입니다. OCR 결과 확인 창에서는 읽은 **근무 시간을 버튼형 시간 피커로 바로 고쳐** 템플릿으로 저장할 수 있습니다.
- **검증**: JVM 단위 테스트 **1,657/1,657 통과** — 메인 달력 한 화면 개편 소스 계약(4탭·초슬림 바·선택 테두리·가중치 달력 행·제거된 카드), 탭별 항목 이동, `PhotoOrientation` 8방향 회전·반전 규칙, EXIF·OOM 방어, `tessdata` SHA-256 검증, `GeminiOcr` 키 정리·타임아웃·403 설명, 문서 확인 창 시간 피커, 버전·권한 2개, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 360dp 좁은 화면·태블릿 가로에서의 달력 한 화면 배치와 상단 바 터치 높이, 달력 칸 내용 높이(주 6줄 달), EXIF 회전 사진의 실제 OCR 인식률, `tessdata` 재복사 복구는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.2 새 기능

- **모든 날짜·시간 입력을 버튼형 달력·시간 스피너 피커로 (`DateTimeInput`, `DatePickerDialog` · `TimePickerDialog`)**: 근무 추가·수정 창의 **날짜·시작·종료**, 근무 템플릿 추가·수정 창의 **시작·종료**, 달력 날짜 길게 누르기 **근무 복사** 창의 **복사할 날짜**, **요일 반복 등록** 창의 **기준 날짜**가 모두 직접 타이핑 대신 현재 값이 보이는 버튼형 필드입니다. 날짜 필드는 `2026-12-26 (토)`처럼 요일까지 보여 주고 누르면 달력(`DatePickerDialog`)이, 시간 필드는 `09:00`을 보여 주고 누르면 24시간제 시/분 휠 스피너(`TimePickerDialog`, `is24HourView=true`)가 열립니다. 날짜 필드에는 달력 아이콘, 시간 필드에는 시계 아이콘이 붙고 라이트·다크 테마의 불투명 팔레트를 따릅니다.
- **저장 형식·기존 데이터 그대로**: 피커를 열 때 현재 값으로 초기화하고, 값이 비었거나 잘못됐으면 오늘 / `09:00`·`15:00` 기본값으로 엽니다. 선택 결과는 예전 저장·검증 형식(`YYYY-MM-DD`, `HH:MM`) 그대로 반영하고, `2026.12.26`·`9시`·`0900` 같은 직접 입력값과 요일이 붙은 표시 문자열도 그대로 읽습니다. 근무 수정 중 날짜를 바꿔도 근무지·시간·휴게·메모·결근 표시는 그대로 남습니다.
- **어디서든 바로 [수정]**: 달력 날짜 상세의 근무 줄, **근무 기록 검색(`ShiftSearch`)** 결과 줄, **주별 주휴수당(`WeeklyAudit`)** 표의 각 주차(눈에 띄는 `이 주 근무 수정` 버튼과 주차 줄·달력 주별 칩 탭 → 그 주 근무 목록의 각 근무에 `[수정]`/`[삭제]`), 근무 템플릿 목록에 **눈에 띄는 `[수정]` 버튼**을 넣었습니다. 근무지 목록의 `[수정]`도 강조했습니다. 수정 창의 저장 버튼은 `수정 저장`으로 표시하고, 템플릿도 이름·근무지·시간을 바로 고칠 수 있습니다(휴무는 근무 수정 창의 `결근` 토글, 주휴 제외는 근무지 수정 창에서 고칩니다).
- **피커 수명 관리**: 한 번에 피커 하나만 열고, 다른 다이얼로그 열기·테마 전환·화면 종료 때 열린 피커 창을 닫아 창 누수나 다이얼로그 겹침을 막습니다.
- **검증**: JVM 단위 테스트 **1,610/1,610 통과** — `DateTimeInput` 날짜·시간 변환(요일 표시, 잘못된 값·윤년·`24:00`·자정 넘김·기본값), 피커 소스 계약(`DatePickerDialog`·`TimePickerDialog` 24시간·스피너 테마·남은 직접 입력 0건·수명 정리), 모든 화면의 `[수정]` 버튼과 `수정 저장` 라벨, 라이트·다크 스타일·대비, 6개 언어 README·CHANGELOG·릴리스 노트.
- **실기기 미검증**: 실제 기기에서의 달력·시간 휠 렌더링·터치감, 다크 테마 피커 색, 360dp 좁은 화면의 피커 버튼 배치는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.1 새 기능
- **사진 안에서 바로 글자 읽기 — 온디바이스 OCR (`LocalOcr`, `OcrSpec`)**: `[근무지 · 설정] → DOCUMENT SCAN`에서 급여명세서·근로계약서 사진을 붙이고 `[사진 글자 읽기 (기기 안)]`을 누르면 **Tesseract4Android 4.9.0**(Tesseract 5.5.1 · Leptonica 1.85.0)과 공식 `tesseract-ocr/tessdata_fast`의 **한국어(`kor`)·영문(`eng`)** 모델로 사진 속 글자를 읽습니다. 언어 데이터(1,677,415 + 4,113,088 = 약 5.5 MB)와 JNI 라이브러리(`arm64-v8a`·`armeabi-v7a`)를 APK에 내장해 **처음부터 오프라인·무료**로 동작하고 사진은 기기 밖으로 나가지 않습니다. APK는 약 0.58 MB → 약 9.7 MB로 커졌습니다.
- **선택형 본인 Gemini API 키 OCR (`GeminiOcr`, `OcrPrefs`, 설정 `OCR` 카드)**: 기본은 OFF입니다. `OCR` 카드에 본인 **Gemini API 키**를 비밀번호 입력칸으로 넣어 저장·삭제할 수 있고, 키를 저장했을 때만 사진 인식 화면에 `[Gemini API로 읽기]`가 나타납니다. 누르면 사진을 Google 서버로 보낸다는 확인 창을 거쳐 `gemini-2.5-flash`(`generativelanguage.googleapis.com`)로 전송하며(키는 `x-goog-api-key` 헤더로만 보내고 URL·본문에 넣지 않음), 본인 키의 사용량·요금이 적용됩니다.
- **키 비노출**: 키는 기기 앱 전용 `SharedPreferences`(`paycal_secret`)에만 저장하고, 백업 JSON·복원 검증·앱 정보 카드·업데이트 확인·로그·공유 어디에도 넣지 않습니다. 화면에는 끝 4자리(`••••abcd`)만 표시하고, 오류 문구에서도 키를 지웁니다(`redact`). 앱 코드·저장소·APK에 하드코딩된 API 키나 시크릿은 없습니다.
- **OCR → 미리보기 → 반영**: 읽은 글자는 줄바꿈·공백을 정리(`OcrSpec.sanitizeOcrText`)해 바로 `DocumentParser`로 넘기고, 기존 **불투명 미리보기·확인 다이얼로그**에서 직접 고친 뒤 `[반영]`을 눌러야 저장됩니다. 파서가 값을 찾지 못하면 읽은 글자를 붙여넣기 편집 창에 그대로 채웁니다. OCR 결과 안내(`ocrStatus`)는 화면 회전에도 유지합니다.
- **권한 변경 없음**: `INTERNET`·`REQUEST_INSTALL_PACKAGES` **2개 그대로**입니다(온디바이스 OCR은 권한 불필요, Gemini API는 기존 `INTERNET` 사용). 매니페스트에 `android:extractNativeLibs="true"`만 명시했습니다.
- **검증**: JVM 단위 테스트 **1,538/1,538 통과** — 번들 `tessdata`·`classes.jar` 크기/SHA-256이 공식 파일과 일치하는지, 2 ABI × 4개 `.so` 존재, `build.sh` 패키징, `ocrScale`·`sanitizeOcrText`·OCR 글자 → `DocumentParser`, Gemini 키 규칙·가림·`redact`, 요청 본문·응답/오류 파싱, 로컬 HTTP 왕복(키는 헤더로만·URL/본문에 없음·서버가 키를 되돌려도 오류에 남지 않음·키 없으면 호출 안 함), 백업·앱 정보·업데이트·로그의 키 비참조, 저장소 전체 하드코딩 키 0건, 6개 언어 README·CHANGELOG·릴리스 노트·`docs/OCR_DECISION.md` 갱신.
- **실기기 미검증**: 실제 기기에서의 Tesseract 한글 인식 정확도·속도·메모리·네이티브 크래시 여부, Gemini API 실호출(본인 키 필요), 설정 OCR 카드·진행 표시의 화면 렌더링은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.0 새 기능

- **설정 탭 앱 정보 카드 (`AppFacts`, `buildAppInfoCard`)**: `[근무지 · 설정]` 맨 아래 `ABOUT · 앱 정보` 구역에 **버전(`v0.1.0`) · 권한(2개) · 저장된 근무지/근무/템플릿 수**를 한 줄 배지로 보여 줍니다(예: `v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 2개`, 360dp 좁은 화면에서는 줄바꿈). 아래에 권한별 용도(`INTERNET(GitHub 최신 버전 확인) · REQUEST_INSTALL_PACKAGES(업데이트 설치 화면 열기)`)와 기기에 저장된 기록 요약을 적습니다. `AppFacts.PERMISSIONS`는 매니페스트 선언 순서와 테스트로 대조합니다.
- **SAF 파일 저장 성공 안내 유지 (`exportNotice`)**: JSON 백업·CSV 급여명세서를 시스템 파일 저장창으로 저장한 뒤 `EXPORT · BACKUP` 카드 안 초록 안내(`파일로 저장했습니다`)로 `…바이트 · 근무지 N개 · 근무 N건 · 템플릿 N개`(CSV는 `근무 N건 기준`)를 남깁니다. 화면 회전·재생성에도 유지하고 백업을 복원해 데이터가 바뀌면 지웁니다.
- **v0.1.0 종합 회귀 감사 (재현 + 회귀 테스트)**
  - `AppUpdater`: HTML 주석(`<!-- … -->`)·선언(`<!DOCTYPE …>`)·처리 명령어(`<?…?>`) 무시, 인용 속성 안 `>`로 요소가 일찍 끝나지 않게(따옴표 바깥 `>`만), canonical 판정 증분 선형화(1.5MB 태그 실행·2MB 주석·2MB 마커·인용 열린 `>` 반복 <2초), 예산이 태그 중간에서 끊기면 조각 태그를 돌려주지 않음, `\u` 4자리 hex만 허용(부호 거부), `cleanupStaleApks`는 `PayCal-` 접두 파일만 정리(다른 앱 APK·`.part`·`.sha256` 보존).
  - `BackupValidator`/`PayStore`: `exportedAt` ISO-8601 오프셋·분수 초·최상위 멤버만·날짜만 예전 값 호환, 중첩 64/65, 짝 없는 서로게이트·DEL·U+FFFE/U+FFFF·BOM.
  - 계산 경계: 삭제 근무지, 월 경계 주(11/30~12/6)·해 넘김 주(12/28~1/3) 주휴, 0원 달, 목표 포화, 윤년, 5인 이상 주 45h·평일 16:00~02:00 중복 가산. UI: `rethemeOpenDialog` 입력 유지·SAF 잔류 정리·`onDestroy`·360~599dp·WCAG 텍스트 4.5:1 30쌍/비텍스트 3:1 7쌍.
- **회귀 테스트 1,496개 검사**(v0.0.9 1,448개 + v0.1.0 48개): `AppFacts`·앱 정보 카드·`exportNotice` 소스, 주석·DOCTYPE·PI·인용 `>` 8종 페이지 ×1~24바이트 청크, 예산 전 컷·청크 조각 0, 적대적 페이지 <2초, `\u` 엄격, `PayCal-` 접두 정리, exportedAt·서로게이트·BOM, 계산 경계, 360~599dp·WCAG, 6개 언어 README(v0.1.0 절·versionCode 10·`PayCal-0.1.0.apk`).
- 실기기 미검증: 앱 정보 카드 배지·권한 설명, 회전에도 남고 복원 시 사라지는 `파일로 저장했습니다` 안내, 실제 GitHub HTML 처리(주석·인용 `>`)는 JVM 순수 Java 테스트·소스 연결 검증만 했습니다.

## v0.0.9 새 기능

- **검색 결과 합계 한 줄 배지 (`ShiftSearch`)**: 급여·통계 `SEARCH` 구역 근무 기록 검색에서 결과가 있으면 `검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일`처럼 **건수·시간·세전 추정액**을 배지로 보여 주고, 아래에 `세전 추정 = 일치 근무의 시급×근무시간 + 5인 이상 가산(연장·야간·휴일), 주휴수당·식대·결근 차감 제외 · 최저임금 2026년 10,320원`(해 넘김 검색이면 `2026년 10,320원 · 2027년 10,700원`) 한 줄 참고 캡션을 붙입니다. 세전 추정액은 일치한 근무만 근무지·날짜로 묶어 `PayCalculator`의 날짜별 금액(기본급 + 5인 이상 가산)과 같은 식으로 계산하며, 시급이 없는 삭제된 근무지 기록은 0원으로 봅니다.
- **백업 JSON `exportedAt` 메타 보강 (`PayStore.exportedAtNow`/`exportedAtLabel`, `BackupValidator`)**: 백업의 `exportedAt`을 날짜만 적던 것을 ISO-8601 오프셋·초 형식(`2026-12-26T07:45:12+09:00`)으로 바꿨고, 복원 검증 요약에 `내보낸 시각: 2026-12-26 07:45`를 보여 줍니다. 예전 v1 백업(날짜만 적힌 `2026-12-26`·`exportedAt` 없음)도 그대로 검증·복원되고, `exportedAt`은 최상위 값만 읽습니다.
- **심층 최종 마감 감사 — 버그 수정**
  - `AppUpdater.tagFromHtml`: `href` 뒤에 `rel="canonical"`이 오면 `rel` 앞 300자를 되짚어 바로 앞의 옛 릴리스 링크(v0.0.1 등)를 canonical로 고르던 문제 → canonical `rel`이 속한 요소의 `<`부터 `rel` 뒤 400자까지만 읽습니다.
  - `AppUpdater.parseSha256Text`: 64자 hex로 시작하는데 구분자가 없는 줄(65자 이상 hex·`0x…`·`hex:파일`)을 조용히 건너뛰고 다른 유효한 줄의 해시를 돌려주던 문제 → 깨진 해시 줄이 하나라도 있으면 거부합니다.
  - `AppUpdater.cleanupStaleApks`: 심볼릭 링크를 지우던 문제 → 링크는 건드리지 않습니다. `SingleFlight` 상태(한 번에 하나·교체·DELIVERING 중 adopt·take)와 `isDownloadInFlight()` 보호를 테스트로 고정했습니다.
  - `Json.quote`·`PayStore.cleanText`/`encode`: XML 1.0이 허용하지 않는 **U+FFFE·U+FFFF**와 DEL을 정리·이스케이프하고, `encode`가 모든 글자 항목을 `cleanText`로 정리해 재인코딩 멱등을 유지합니다(SharedPreferences XML 손상으로 전체 기록을 잃는 위험 방지).
  - `ShiftSearch.haystack`: 검색 대상 글도 검색어 정리(`normalizeQuery`)를 거쳐 앞 80자 뒤의 메모·이름이 검색되지 않던 문제 → 길이 제한 없는 `normalizeText`로 정규화합니다.
  - `MainActivity`: SAF 대기 종류만 남은 채 화면으로 돌아오면(`onResume`)·종료(`isFinishing`) 때 대기 내보내기 파일(`pending_export.txt`, 급여 데이터 포함)을 정리하고, 상태를 되살렸을 때도 대기 중이 아니면 잔류 파일을 지웁니다. 야간/주간 전환 때 열린 JSON 붙여넣기·문서 글자 붙여넣기·빠른 복사 다이얼로그는 입력하던 글자·날짜를 그대로 다시 띄웁니다. 근무 편집 입력 초안의 메모는 64KB로 제한해 Bundle 초과를 막고, `onDestroy`는 다이얼로그 닫힘 리스너를 먼저 뗍니다.
- **회귀 테스트 1,448개 검사**(v0.0.8 1,380개 + v0.0.9 68개): 검색 세전 추정(휴일·연장·야간 5인 이상 일치·삭제 근무지 0원·해 넘김 최저임금)·haystack 80자 상한 제거, exportedAt(새 형식·예전 v1·없음·숫자·중첩), canonical href 뒤 rel, `.sha256` 엄격 형식, 중첩 64/65·20,000, 심볼릭 링크, SingleFlight, U+FFFE/U+FFFF·DEL·12,000건 멱등, 삭제 근무지·월 경계 주(11/30~12/6)·해 넘김 주(12/28~1/3)·윤년 2028·0분 달·목표 Long.MAX_VALUE·5인 이상 중복 가산 경계·스플릿, MainActivity 소스, 360~599dp·WCAG 30+7쌍, 6개 언어 README 구조.
- 실기기 미검증: v0.0.9의 검색 배지·캡션, `exportedAt` 요약, 테마 전환 때 붙여넣기·복사 다이얼로그 초안 유지, SAF 잔류 파일 정리는 JVM 순수 Java 테스트·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.

## v0.0.8 새 기능

- **근무 기록 빠른 검색(`ShiftSearch.java`)**: 급여·통계 `SUMMARY`(최근 6개월 카드 아래)에 `SEARCH` 구역 카드를 넣어 지금 보고 있는 **정산 기간(정산 월)** 의 근무를 **근무지 이름·메모·날짜**로 찾습니다. 정산 화면의 근무지 필터를 따르고 정산 기간 밖의 근무는 뺍니다. 유니코드 NFC·대소문자 무시·공백 낱말 AND(`카페 대타`), `결근` 검색, 근무지가 사라진 기록은 `알 수 없는 근무지`로 표시. 결과 줄(`12/7 (월) 09:00~15:00 · 6시간 · 대타 근무`)을 누르면 그 날짜 상세가 열리고 그 위에 `검색 결과 2건 · 12시간 · 2일` 요약을 보여 줍니다. 검색어는 **회전·재생성에도 유지**(`shiftQuery`, 2,000자 상한)하며 입력할 때마다 카드 안 결과만 다시 그립니다(`검색어 지우기` 버튼 포함).
- **백업·정산 파일 제안 이름에 날짜·시각(`PayStore.backupFileName` / `summaryFileName`)**: JSON 백업 저장창 `PayCal-backup-YYYYMMDD-HHmm.json`, CSV 급여명세서 저장창 `PayCal-summary-YYYY-MM.csv`.
- **심층 감사 버그 수정**
  - `BackupValidator` · `Json.stripLeadingBom`: 앞쪽 공백 뒤 BOM(`" \uFEFF{...}"`) 백업을 `PayStore.decode`는 읽는데 검증만 거부하던 문제 수정(공백·BOM만 있는 입력은 거부). 백업은 **최상위 멤버만** 읽고(`{"meta":{"app":"OtherApp","shifts":[…]}}` 오독 없음), 짝 없는 서로게이트·제어문자 정리·12,000건 왕복 멱등.
  - `AppUpdater`: `.sha256` 개행 뒤 BOM 수용, canonical 판정을 대소문자·공백·따옴표 없는 형식까지 인정하고 `data-rel`·`canonicalize` 오인 제거. `cleanupStaleApks`로 옛 APK·`.part`·`.apk.sha256` 정리(다운로드 중 건너뜀), SHA 기록이 없거나 깨진 대기 APK는 설치 안내에서 지웁니다.
  - `RecentMonths`: 삭제된 근무지 근무를 연간 `기록 N개월`에 세던 문제, 해 넘김 주 주휴만 있는 해가 `누적 기록 없음`으로 보이던 문제 수정(`annualHasRecord`). `PayStats` 연도 가중 최저시급에서 삭제된 근무지 근무 제외.
  - `MainActivity`: 야간/주간 전환 때 열린 다이얼로그를 닫기만 하지 않고 같은 날짜·입력칸·문구 그대로 새 팔레트로 즉시 다시 그림(`rethemeOpenDialog`).
- **회귀 테스트 1,380개 검사**(v0.0.7 1,295개 + v0.0.8 85개): ShiftSearch(NFC·대소문자·AND·날짜·결근·필터·기간 경계·삭제 근무지·빈 검색어·5,000건 성능), 파일 이름, 백업 최상위 멤버·공백 뒤 BOM·반쪽 이모지·12,000건 왕복, `.sha256` BOM·canonical 대소문자/속성 경계·1~24바이트 청크, `cleanupStaleApks`, RecentMonths 연간 귀속·0원 달·12개월 창, PayStats 가중, WeeklyAudit 시급 0원·제외·빈 기간, GoalProgress 목표 0원, PaydayCountdown 말일/윤년, MainActivity 검색·테마 전환·재생성 소스, 360~599dp·WCAG, 6개 언어 README 구조.

## v0.0.8 새 기능

- v0.0.8의 근무 기록 검색 카드(입력·포커스·결과 줄 탭), 회전 시 검색어 유지, 야간/주간 전환 때 열린 다이얼로그 새 팔레트 재적용, `cache/updates` 정리는 JVM 순수 Java 테스트·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.


- **최근 6개월 비교 · 연간 누적 미니 카드(`RecentMonths.java`)**: 급여·통계 `SUMMARY` 구역의 정산 요약 아래 작은 카드로 최근 6개월(정산 시작일·근무지 필터 그대로)의 달별 근무시간·실수령액과 직전 달 대비 증감(`+N원`/`-N원`), 월 평균·최고 달, 기준 연도 1/1~12/31 연간 누적(실수령·근무시간·기록 달 수)을 보여 줍니다. 정산 내역 텍스트에는 `[최근 6개월 추이 · YYYY년 M월~M월]` 블록, CSV에는 `최근 6개월 비교` 표와 `YYYY년 누적` 행을 넣습니다.
- **근무지 적용 상태 배지(`Workplace.statusBadges`)**: `근무지별 집계` 각 행에 `3.3% 공제 · 5인 이상 · 주휴 적용`처럼 공제 방식·5인 이상 여부·주휴수당 적용 여부를 한 줄 배지로 표시합니다.
- **심층 감사 버그 수정**
  - `AppUpdater.readHtmlTag`: 겹치는 접두(`/releases/releases/tag/…`)를 KMP로 찾고, 전체 HTML 복사(O(n²))를 최근 1024바이트 링으로 바꿔 선형 시간으로, 96자 초과 태그는 버리며, `rel`이 `href`보다 뒤에 와도 canonical을 우선합니다. `parseReleaseJson`은 중첩 64단계 제한·`StackOverflowError` 방어, `parseSha256File("")`은 null.
  - `PayStore.decode`: 중복·빈 id 8,000건도 선형(`IdAllocator`)으로, `PayData.newId`도 HashSet 기반 선형. `encode`는 자정 넘김 시각을 정규화해 재백업과 바이트까지 같은 왕복 멱등.
  - `PayStats`: 최저임금 1원 미달(10,319원)이 `100% · -1원`으로 보이던 반올림 경계를 `99% · -1원`으로 수정.
  - `MainActivity`: `onDestroy`에서 `main`의 모든 대기 콜백 제거, SAF 저장 화면을 못 열거나 새로 시작할 때 `cacheDir/pending_export.txt` 잔류 파일 정리.
- **회귀 테스트 1,380개 검사**(v0.0.6 1,237개 + v0.0.7 58개): readHtmlTag 1~48바이트 청크·겹침·96자 상한·2MB 밀집 선형, JSON 64/65·20만 단계, sha256 빈 파일, 중복 id 8,000건, 최대 크기 자기 백업(12,000건)·2,000,000자/4MB 경계, ShiftPlanner 5,000건, 윤년 2/29·해 넘김 신정·스플릿 결근·휴일+야간 중복 가산·최저임금 10,319/10,320/10,321 경계, RecentMonths 6개월·연간·필터, 텍스트/CSV, 상태 배지, onDestroy/재생성 보존/SAF 복구, 360~599dp·WCAG, 6개 언어 README 구조.
## v0.0.6 새 기능

- **템플릿 1탭 등록 정돈(`ShiftPlanner.addTemplate`)**: 날짜 상세 카드에 `이 날에 템플릿으로 바로 추가` 칩 줄을 넣어 저장된 템플릿을 고른 날짜에 한 번에 추가합니다. 같은 날·근무지·시각의 근무가 이미 있으면 건너뛰어 연타해도 한 건만 생기고, 템플릿에 근무지가 없으면 선택 근무지 → 첫 근무지 순으로 씁니다.
- **JSON 백업·복원 결과 상세 요약 카드(`BackupValidator.Result.summaryText`)**: 복원 완료 후 근무지·근무·템플릿 수와 건너뜀(객체 아님·날짜 잘못됨)·보정(중복 id·제어문자/반쪽 이모지·범위 밖 시각·숫자·BOM)·참고(등록되지 않은 근무지·기본값 추가)를 한 카드로 보여 줍니다.
- **월간 주휴 합계 배지(`WeeklyAudit.Summary.totalsLine`)**: 급여·통계 `WEEKLY ALLOWANCE` 맨 위에 `받은 주휴 합계 82,560원 · 놓친 주휴 33,024원 · 더 일하면 최대 +30,960원` 한 줄 배지, 정산 텍스트 `[주별 주휴]` 아래 같은 줄, 달력 주별 칩에 기회·놓친 주휴 동시 표시.
- **심층 감사 버그 수정**
  - `AppUpdater.readHtmlTag`(신규): 200 HTML 업데이트 폴백이 2MB 상한에서 잘린 `v0.0.` 같은 태그 조각을 돌려주던 문제 → 바이트 증분 스캐너로 청크 경계(1바이트~8KB)와 상한 잘림을 안전하게 처리, `rel="canonical"` 우선.
  - `prerelease:true`·`draft:true` 릴리스는 업데이트 안내에서 거부(웹 리다이렉트 폴백), `fallbackRelease`도 `-beta` 같은 프리릴리스 태그 거부. `pendingState`는 이름 규칙을 한 번 더 확인.
  - `WeeklyAudit.Week.hint`: 기회·누수를 따로 비교해 큰 금액을 놓치던 선택 규칙 수정. 하루 스플릿 두 건 결근은 `결근 1일`로 표시(`WeekWorkplace.absentDays`).
  - SAF 저장 대기 글을 Bundle 대신 캐시 파일에 둬(5,000건 JSON 660KB) 화면 재생성·종료에도 안전하고, 잃으면 조용히 넘기지 않고 안내합니다.
  - `DocumentParser`: `시업 09:00 종업 18:00`·`출근시간/퇴근시간`·`근무시작/근무종료` 형식, 사업장명 꼬리 `|` 구분자, `월 급여액:` 라벨.
- **회귀 테스트 1,237개 검사**(v0.0.5 1,141개 + v0.0.6 96개): readHtmlTag 청크 13종·상한 잘림, prerelease/draft 거부(로컬 HTTP), pendingState, 윤년 2월 정산·31→28/29 급여일 클램프·해 넘김 주휴 경계·5인 이상 중복 가산 7종, PayStats 해 넘김 가중, 5,000건 왕복(≤5초·1MB 미만), 복원 요약 카운트, 계약서 시각 형식·오탐 방지·10만 자 경계, 360~599dp 글자폭·WCAG 추가 쌍.

## v0.0.5 새 기능

- **주별 주휴수당 브레이크다운 · 누수 점검(`WeeklyAudit.java`)**: 정산 기간의 월~일 한 주마다 주휴를 받았는지, **15시간까지 몇 분이 부족한지**, 그 근무지에서 **더 일하면 받을 주휴수당**(`14시간 54분 · 15시간까지 6분 부족 · 주휴 기회 30,960원`), **결근으로 놓친 주휴**(16시간 개근이면 받았을 33,024원), **주휴 제외 설정으로 놓친 주휴**(20시간이면 41,280원), 시급 0원, 근무 없는 주를 사유와 행동 안내로 보여 줍니다. 급여·통계 `WEEKLY ALLOWANCE` 맨 위 `주휴 누수 점검` 안내 상자와 표 아래 사유 줄, 달력 `WEEKS` 주별 칩·월 누수 요약, 정산 텍스트 `[주별 주휴]` 블록, CSV 주차별 표의 `판정` 열에 반영했습니다. 한 주에 근무지가 여럿이면 기회 금액은 합산하지 않고 가장 가까운 근무지 하나로 셉니다. **근무 없는 주를 `개근 X`(빨강)로 표시하던 문제**는 `—`로 고쳤고, `주휴 제외 설정` 주에도 사유가 붙습니다.
- **달력 날짜 길게 누르기 → 다른 날로 빠른 복사(`ShiftPlanner.copyDay`)**: 근무가 있는 날짜를 길게 누르면 그날 근무 전부(근무지·시각·휴게·결근·메모)를 **내일 · 모레 · 3일 후 · 다음 주 같은 요일 · 2주 후** 빠른 칩이나 날짜 입력으로 고른 날에 복사합니다. 같은 날·근무지·시각의 근무가 이미 있으면 건너뜁니다.
- **심층 감사 버그 수정**
  - `PayStats`: 근무지 필터를 넘기면 평균 시급·시간·최저임금은 필터 기준인데 **주휴수당 비중만 전체 기준**으로 계산되던 불일치.
  - `WeekSummary.allowance`: 근무지 30곳 × 주 40시간 × 상한 시급 1천만 원(주차 합계 24억)이 int를 넘어 음수가 되던 오버플로우 → `long`.
  - `AppUpdater` 프리릴리스 SemVer: `beta.10`이 `beta.2`보다 작게 비교되던 문자열 비교를 SemVer 2.0.0 §11(숫자 식별자 수 비교·숫자 < 문자·짧은 쪽 먼저)로 수정.
  - `.sha256` 파일 엄격 검증(`parseSha256Text`/`parseSha256File`): 63/65자·서로 다른 두 해시·글 사이/파일 이름 자리의 다른 해시 거부. 200 HTML 폴백은 canonical 링크를 우선하고 512KB 초과(최대 2MB) HTML에서도 태그를 찾습니다.
  - 깊게 중첩된 JSON(`[[[[…`)의 `StackOverflowError` → 중첩 64단계 상한으로 거부, 거대 배열(20,000개)도 예외 없이 경고.
  - 백업 복원 문자열의 제어문자·DEL 제거(탭·줄바꿈 유지)와 짝 없는 서로게이트 → U+FFFD, 중복 id는 첫 항목만 유지하고 새 id 부여, `endMin < startMin` 자정 넘김 보정(+1440).
  - `MainActivity`: 다이얼로그 한 번에 하나(`activateDialog`)·자동 업데이트 안내는 다른 창이 닫힌 뒤로 미룸, `onDestroy`에서 타이머 제거·다이얼로그 닫기, 타이머 틱 `alive()` 가드, 야간 모드 변경 시 다이얼로그 다시 그림, **재생성 시 선택 날짜 상세·근무 편집 입력칸 복원**, 사라진 필터 초기화, 숫자 오버플로 상한 포화, 저장 상한을 `PayStore`와 일치.
  - `DocumentParser`·`ScanIntake`: 100,000자 경계와 배너 90자 자르기가 이모지를 반으로 자르지 않게, 사업장명 양끝 따옴표·괄호 제거.
  - WCAG 글자 10종 × 배경 5종(라이톸·다크) ≥ 4.5:1, 톤 컨테이너 9쌍 ≥ 4.5:1, 비텍스트 6쌍 ≥ 3:1, 360~599dp 달력 칸 글자 여유를 회귀 테스트로 고정.
- **회귀 테스트 1,141개 검사**(v0.0.4 1,009개 + v0.0.5 132개): WeeklyAudit 전 상태·기회/누수 합산 규칙·해 넘김 5주·결근+지각 조합·899/900분 경계, PayStats 필터, copyDay, JSON 중첩·제어문자·중복 id·자정 넘김·거대 배열, 이모지 안전성, SemVer·SHA-256 엄격 검증·800KB HTML 폴백(로컬 HTTP 서버), WCAG 100쌍, 360~599dp 달력, 6개 언어 README.

## v0.0.4 새 기능

- **JSON 백업 복원 사전 검증**: 복원하기 전에 `BackupValidator`가 BOM·스키마(`paycal.v1`)·손상된 줄(줄·칸 위치)·큰 파일(문자 200만/4MB)을 먼저 검사해 상세한 거부 사유를 보여 줍니다. UTF-8 BOM이 붙은 백업도 읽고, 잘못된 항목·날짜·없는 근무지·범위를 벗어난 숫자(시급 1천만 원 등)는 경고 후 보정합니다.
- **근무지 필터별 통계 요약**: 급여·통계의 정산 요약에 **평균 시급**(근무시간 가중), **주휴수당 비중**(세전 대비), **최저임금 대비**(연도별 최저시급을 근무시간으로 가중), **총 근무시간**을 표시하고 정산 내역 텍스트에도 `[통계]` 줄을 넣습니다. 전체 보기와 근무지 필터 칩 선택에 따라 각각 계산됩니다.
- **심층 감사 버그 수정**
  - 목표 진행률이 실수령액×100 오버플로우로 `-100%`가 되던 문제, 목표 합계 오버플로우.
  - CSV 수식 주입: `\r`·`\n`으로 시작하거나 앞 공백 뒤 `=`가 오는 셀도 `'`로 막고, 줄바꿈은 RFC 4180대로 따옴표 안에 보존.
  - UTF-8 BOM이 붙은 JSON 백업 복원 실패(파서가 BOM에서 멈춤) 수정, JSON 문법 오류를 줄·칸으로 안내.
  - 200 HTML 업데이트 확인 폴백이 HTML 따옴표 때문에 실패하던 문제, 캐시된 업데이트 APK가 손상되면 SHA-256 불일치로 삭제.
  - 휴게시간이 총 근무시간과 같거나 길 때 "기준 충족"으로 안내하던 문제(경고로 변경), 시작=종료 근무를 24시간으로 계산하던 문제(0분으로).
  - 문서 파서의 근무지 오탐(`근무지 주소`→이름 `주소`, `(근무지) ○○편의점`), 거대 문서 글자 상한(앞 100,000자) 및 안내.
  - WCAG 비텍스트 대비 3:1: 다크 선택 칩 테두리(2.90→3.40), 라이트/다크 슬라이더 트랙(2.42/2.69→3.53/3.51), 라이트 일요일 빨강(`#C62828`, surface_high 4.88).
- **회귀 테스트 1,009개 검사**(v0.0.3 823개 + v0.0.4 186개): 스플릿·자정 넘김·휴일 중첩 가산, 경계 주·해 넘김 정산, 4대보험·3.3% 항목별 버림, 문서 파서, CSV/BOM/백업 검증, 업데이트 403→302·200 HTML·손상 APK·시계 역행, WCAG 대비, 360dp 좁은 화면, 6개 언어 README.

## 문서 스캔 · 사진 OCR · 자동 기입 (v0.1.1)
- **기기 안 OCR(Tesseract 한글+영문, 기본)**: 사진을 붙이고 `[사진 글자 읽기 (기기 안)]`을 누르면 Tesseract4Android 4.9.0(Tesseract 5.5.1 · Leptonica 1.85.0)과 공식 `tessdata_fast` `kor`·`eng` 모델(약 5.5 MB)을 APK에 함께 넣어 오프라인으로 글자를 읽습니다. 지원 ABI는 `arm64-v8a`·`armeabi-v7a`이고, 사진은 기기 밖으로 나가지 않습니다. 첫 사용 때 assets의 언어 데이터를 앱 전용 저장소(`filesDir/ocr/tessdata/`)로 복사합니다. ([docs/OCR_DECISION.md](docs/OCR_DECISION.md))
- **선택형 본인 Gemini API 키 OCR(기본 OFF)**: `[근무지 · 설정] → OCR` 카드에서 본인 Gemini API 키를 직접 입력·저장·삭제할 수 있습니다. 키를 저장했을 때만 사진 인식 화면에 `[Gemini API로 읽기]` 버튼이 나타나며, 누르면 사진을 Google Gemini API(`gemini-2.5-flash`)로 보낸다는 확인 창을 거칩니다. 키는 기기 앱 전용 `SharedPreferences`(`paycal_secret`)에만 저장하고 백업 JSON·앱 정보·업데이트·로그·공유에 넣지 않으며, 화면에도 끝 4자리만 보여 줍니다. 앱 코드·저장소·APK에 하드코딩된 API 키는 없습니다.
- **사진은 그대로 첨부**: `사진 촬영`(`ACTION_IMAGE_CAPTURE` + 앱 전용 `ScanProvider`) / `사진 선택`(`ACTION_OPEN_DOCUMENT`)으로 명세서·근로계약서 사진을 앱 안에만 보관합니다. OCR을 쓰지 않는 경로는 외부 전송이 없습니다.
- **기기 글자 추출·클립보드·공유 보조 경로 유지**: 기기 기본 글자 추출(갤럭시 텍스트 추출·OPPO/ColorOS 스마트 텍스트·Google 렌즈·아이폰 라이브 텍스트)로 복사한 문서 글자를 클립보드에서 자동 감지해 요약 배너와 `[복사한 글자로 자동 기입]`을 띄웁니다(파서가 서로 다른 항목 2개 이상을 읽을 때만). 다른 앱에서 글자를 공유해 PayCal을 고르면(`ACTION_SEND text/plain`) 붙여넣기 창이 바로 열립니다.
- **문서 파서** (`DocumentParser.java`): 사업장명 · 시급 · 월급 · 기본급 · 주휴수당 · 연장/야간/휴일수당 · 식대 · 국민연금/건강보험/장기요양/고용보험 · 소득세/지방소득세/3.3% · 공제 합계 · 실수령액 · 근무 시간(자정 넘김 포함) · 근무 요일 · 휴게시간 · 급여 지급일 · 정산 시작일 · 5인 이상 여부를 읽습니다. OCR 오인(`O/o→0`, `I/l/|→1`), `10, 320` 콤마 공백, `원` 누락, 탭·줄바꿈, 2027년 계약서 문구, `2027년 최저시급 10,700원` 안내 문구와 실제 시급 구분, `정산 기간: 매월 25일~...`, 한 줄 `근무요일: 월~금 09:00~15:00`을 처리합니다.
- **확인 후 반영**: OCR 결과는 정리한 뒤 바로 `DocumentParser`로 넘겨 **불투명 미리보기·확인 다이얼로그**에서 직접 고친 뒤 `[반영]`을 눌러야 저장됩니다. 파서가 값을 찾지 못하면 읽은 글자를 편집 창에 그대로 채워 보여 줍니다. 문서에 없는 값은 추측하지 않으며, 월급만 있으면 `월급 ÷ 209시간`으로 역산하고 그 사실을 표시합니다. 명세서 식대가 월 합계일 수 있다는 안내도 띄웁니다.
- **실기기 미검증**: 실제 기기에서의 Tesseract 한글 인식 정확도·속도·메모리·네이티브 크래시 여부와 Gemini API 실호출은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다. JVM 테스트는 번들 파일 해시·전처리·요청/응답 파싱·키 비노출·소스 연결만 확인했습니다.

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

- 릴리스: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.3.1.apk` 와 `PayCal-0.3.1.apk.sha256`
- 릴리스 노트: [docs/releases/v0.3.1.md](docs/releases/v0.3.1.md)
- SHA-256 확인 후 설치하세요. 서명: APK Signature Scheme v3 전용(minSdk 28).
- 앱 안 `[근무지 · 설정] → 앱 업데이트`에서 새 버전을 확인할 수 있습니다(GitHub `WaraGe/PayCal`, SHA-256 검증 후 설치 화면).

## 권한과 개인정보

- 선언한 권한은 **`INTERNET`**(앱 업데이트 확인)과 **`REQUEST_INSTALL_PACKAGES`**(업데이트 설치 화면 여는 용도) **2개뿐**입니다.
- 저장소·위치·연락처·카메라 권한을 요청하지 않습니다. 사진은 시스템 사진 선택창(`ACTION_OPEN_DOCUMENT`) 또는
  앱 전용 임시 파일(`ScanProvider`, `cache/scans/capture.jpg`)로만 다루며 외부로 보내지 않습니다(선택형 Gemini API 모드 제외).
- 모든 근무 기록·설정은 기기 안(`SharedPreferences`)에만 저장됩니다. 백업 JSON은 사용자가 직접 내보낸 파일/글자로만 옮겨집니다.
- **사진 OCR과 Gemini API 키(선택)**: 온디바이스 OCR은 오프라인이며 사진을 외부로 보내지 않습니다. 본인 Gemini API 키를 저장해 `[Gemini API로 읽기]`를 눌렀을 때만 확인 창을 거쳐 사진이 Google Gemini API로 전송되고 본인 키의 사용량·요금이 적용됩니다. 키는 앱 전용 `SharedPreferences`(`paycal_secret`)에만 저장되며 백업 JSON·앱 정보·업데이트·로그·공유에 포함되지 않고, 앱 코드·저장소·APK에 하드코딩된 키가 없습니다.

## 빌드 · 테스트

요구: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

```bash
./build.sh                 # → paycal-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (2,369개 검사)
```

서명(v3 전용):

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.3.1.apk paycal-unsigned.apk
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
  MainActivity.java         4탭 Liquid Glass UI (캘린더 · 급여/통계 · 스캔 · 설정)
  PayRules.java            2026·2027 최저임금, 4대보험·3.3% 요율, 기준 상수 (순수 Java)
  Holiday.java             2026·2027 공휴일·대체공휴일 표 (순수 Java)
  Workplace.java / Shift.java / ShiftTemplate.java / PayData.java   모델
  PayCycle.java            정산 시작일 1~28일 기간, 월~일 주차 구간
  PayCalculator.java       주휴수당·연장·야간·휴일 가산·공제·주차별 표 (순수 Java, 온전한 주 기준)
  PaydayCountdown.java / MonthComparison.java   급여일 D-day·지난달 대비 배지 (순수 Java)
  GoalProgress.java        월 목표 실수령액 대비 진행률 막대 (순수 Java, v0.0.3)
  BreakRule.java           근로기준법 제54조 휴게시간 자동 제안 (순수 Java, v0.0.3)
  BackupValidator.java     JSON 백업 복원 사전 검증(상세 거부 사유·경고) (순수 Java, v0.0.4)
  PayStats.java            근무지 필터별 통계 요약(평균 시급·주휴 비중·최저임금 대비) (순수 Java, v0.0.4)
  WeeklyAudit.java         주별 주휴수당 브레이크다운·누수 점검(부족 시간·기회·결근/제외 놓친 주휴) (순수 Java, v0.0.5)
  RecentMonths.java       최근 6개월 비교·연간 누적 요약(평균·최고 달·연간 누적) (순수 Java, v0.0.7)
  ShiftSearch.java        정산 기간 근무 기록 빠른 검색(근무지 이름·메모·날짜, NFC·AND·세전 추정 배지) (순수 Java, v0.0.8/v0.0.9)
  AppFacts.java            앱 정보 카드용 버전·권한·저장 기록 수 요약 (순수 Java, v0.1.0)
  RestoreDelta.java        JSON 백업 복원 완료 요약 — 복원 전 이 기기·마지막 JSON 백업과의 건수·내용 지문 차이 (순수 Java, v0.2.1/v0.2.2)
  ShiftPlanner.java        지난주 복사·날짜 복사(copyDay)·요일 반복 등록 (순수 Java)
  ScanIntake.java          클립보드 문서 감지·요약 (순수 Java)
  CalendarGrid.java        월간 달력 격자(공휴일·오늘·근무 칩)
  Json.java / PayStore.java            JSON 백업·복원, 저장소, CSV 급여명세서
  DocumentParser.java      명세서·근로계약서 한국어 텍스트 파서 — OCR 오인·2027 문구 보강 (순수 Java)
  OcrSpec.java             OCR 사양·번들 파일 해시·배율·글자 정리 (순수 Java, v0.1.1)
  LocalOcr.java            온디바이스 Tesseract OCR 래퍼 (assets/tessdata 복사·TessBaseAPI)
  OcrPrefs.java            본인 Gemini API 키 앱 전용 저장소 (paycal_secret, 비노출)
  GeminiOcr.java           선택형 Gemini API OCR 요청·응답·키 가림 (순수 Java, v0.1.1)
  DateTimeInput.java       날짜·시각 피커 값 변환(요일 라벨·ISO·HH:MM·기본값·잘못된 값 방어) (순수 Java, v0.1.2)
  PhotoOrientation.java    사진 EXIF 방향(1~8) 회전·반전·가로세로 바뀜 규칙 (순수 Java, v0.1.3)
  SafePrefs.java           SharedPreferences getAll() 타입 안전 읽기 (순수 Java, v0.1.4)
  ScanProvider.java        카메라 촬영용 앱 전용 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   공용 Liquid Glass 프레임
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   앱 내 업데이터 (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java   선택 가능한 런처 아이콘 5종
res/                       values(-night) colors/styles, vector icons, 5종 mipmap 아이콘
assets/tessdata/           번들 OCR 언어 데이터 kor·eng (tessdata_fast, Apache-2.0)
libs/tesseract4android/   Tesseract4Android 4.9.0 classes.jar + arm64-v8a·armeabi-v7a JNI .so
tests/                     PayCalTest.java + run-tests.sh (2,369개 검사)
tools/make_icons.py        5종 아이콘 생성 스크립트(PIL)
docs/SOURCES.md            공식 출처·공휴일 표·벤치마크 기록
docs/OCR_DECISION.md       OCR 결정: v0.1.1 온디바이스 Tesseract 도입 근거·파일 해시·선택형 Gemini API 키 모드
docs/releases/v0.2.2.md    v0.2.2 릴리스 노트 (잔여 TOCTOU·HTML5 숫자 참조·ASCII 대소문자·SHA-256 백업 지문)
docs/releases/v0.2.1.md    v0.2.1 릴리스 노트 (한글 제목 코드 포인트 예산·MAX_AT_MS·C1·O_NOFOLLOW·복원 요약)
docs/releases/v0.1.4.md    v0.1.4 릴리스 노트 (HTML5 빈 주석·SafePrefs 타입 안전·6주 달 칸 예산·근무 복제)
docs/releases/v0.1.3.md    v0.1.3 릴리스 노트 (달력 한 화면 개편·4탭, EXIF 회전 보정·OCR 견고성)
docs/releases/v0.1.2.md    v0.1.2 릴리스 노트 (버튼형 달력·시간 스피너 피커, 전 화면 [수정] 버튼)
docs/releases/v0.1.1.md    v0.1.1 릴리스 노트 (온디바이스 한글 OCR·본인 Gemini API 키 OCR)
docs/releases/v0.0.7.md    v0.0.7 릴리스 노트 (v0.0.6 → v0.0.6.md, v0.0.5 → v0.0.5.md, v0.0.4 → v0.0.4.md, v0.0.3 → v0.0.3.md, v0.0.2 → v0.0.2.md)
docs/releases/v0.0.5.md    v0.0.5 릴리스 노트 (v0.0.4 → v0.0.4.md, v0.0.3 → v0.0.3.md, v0.0.2 → v0.0.2.md)
CHANGELOG.md               v0.2.1 변경 내역
```

## 확인하지 못한 것 (v0.0.7)

- v0.0.7의 최근 6개월 비교·연간 누적 미니 카드, 근무지 상태 배지, KMP/링 HTML 스캐너, 중복 id 선형 디코드, 동작 변경은 JVM 순수 Java 테스트·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.


- v0.0.6의 날짜 상세 템플릿 1탭 칩, 복원 요약 카드, 주휴 합계 배지, SAF 저장 중 재생성·종료 복구는 JVM 순수 Java 테스트·로컬 HTTP 서버·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.


- v0.0.5의 주휴 누수 점검 상자·주별 칩 사유, 날짜 길게 누르기 복사 창, 다이얼로그 한 번에 하나·재생성 시 선택 날짜/편집 입력칸 복원, 800KB HTML 폴백은 JVM 순수 Java 테스트·로컬 HTTP 서버·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.
- v0.0.4의 백업 사전 검증 안내(붙여넣기·파일), 근무지 필터별 통계 요약, 손상 APK 삭제, 200 HTML 업데이트 폴백은 JVM 테스트·로컬 HTTP 서버·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.
- 실제 기기(OPPO Pad Mini OPD2515 등)나 에뮬레이터에서의 화면 렌더링·터치 동작은 이 빌드 환경에서 검증하지
  못했습니다(KVM 없는 실행 환경). JVM 단위 테스트 1496개 검사와 빌드·서명만 확인했습니다.
- 360dp 휴대폰 달력 압축 규칙은 순수 계산(칸 45.7dp·칸 글자 여유 36.7dp)과 소스 연결로 검증했지만 실제
  글꼴 렌더링·터치 영역은 실기기 확인이 필요합니다. 긴 공휴일 이름은 칸에서 말줄임되고 상세 창에 전체가 보입니다.
- 클립보드 자동 감지, 텍스트 공유 인텐트(`ACTION_SEND`), 기기 기본 글자 추출 앱 조합은 실기기에서 실행 검증하지 못했습니다.
- v0.0.3의 목표 진행률 막대, 휴게 도우미 입력 갱신, 공유 시트(`ACTION_SEND`), 파일 저장창 중 화면 재생성 보존은 JVM 계산·소스 연결 검증만 했고 실기기 화면에서 실행 검증하지 못했습니다.
- 앱 안에서 사진을 바로 읽는 OCR은 포함하지 않았습니다(기기 기본 글자 추출로 복사·공유하는 방식).
- 2028년 이후 공휴일 표와 최저임금은 아직 고시가 없어 포함하지 않았습니다(최저임금은 2027년 값으로 안내).

## 라이선스

GPL-3.0-only. `LICENSE` 와 `THIRD_PARTY_NOTICES.md` 를 보세요.
