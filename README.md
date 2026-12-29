<div align="center">

# PayCal

한국어 | [English](README.en.md) | [简体中文](README.zh-CN.md) | [繁體中文](README.zh-TW.md) | [日本語](README.ja.md) | [ไทย](README.th.md)

근무한 날짜와 시간을 달력에 기록하면 근무지별 예상 급여와 실수령액을 계산하는 Android 앱입니다.

<img src="docs/icon.png" width="120" alt="PayCal 아이콘">

현재 버전: **v0.6.2** (`versionCode 62`)

**v0.6.2 새 기능**: 받아 둔 업데이트 블록에 **[파일 지우기]** 버튼이 생겨 대기 APK를 바로 정리하고 SHA-256 접이식·설치 요약 상태를 함께 지웁니다. 업데이트를 내려받는 동안 진행 줄에 평균 속도로 계산한 **`남은 시간 약 N초`**(단조 시계, 전체 크기를 알 때만·재시도 중 생략)가 붙습니다. Content-Length가 없는 chunked 응답은 `0%` 대신 받은 크기를 십진 `KB`/`MB`로 보여 주고, TalkBack은 진행률을 10%·1 MB 버킷이 바뀔 때만 읽습니다. API 다이제스트와 `.sha256` 체크섬 파일이 서로 다른 실패는 **`API 다이제스트 … · 체크섬 …`** 라벨과 `API 다이제스트 불일치` 안내로 파일 SHA-256 불일치(`SHA 기대 … · 실제 …`)와 구분합니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

**v0.6.2 추가**: 교차 패치 — SmoothOS v0.5.6·PadCTS v1.3.17·PadGuard v0.3.8의 chunked 십진 KB/MB·TalkBack 버킷·digest 불일치 라벨·`wholeElapsed` 정수 리터럴 검증·빈 시각 줄 차단을 반영했습니다. 감사 수정 — 카드 한 번 그리기에 10 MB 대기 APK를 최대 3번 해시하던 것을 `verifiedPendingSha` 재사용으로 한 번으로 줄였고, 빈 시각 줄·chunked `0.0 MB` 표시·TalkBack 진행 안내 누락을 고쳤습니다.

**v0.6.1 새 기능**: 최근 다운로드 기록 아래에 **성공률·평균 소요 시간** 한 줄(`최근 3건 중 성공 1건 (33%) · 평균 447 ms`)이 붙고 같은 통계가 `[진단 복사]`·`[진단 공유]` 본문의 `다운로드 통계:` 줄에도 들어갑니다. 실패 상세 다이얼로그와 다운로드 기록 줄에는 **[복사]**(줄을 길게 눌러도 같은 본문을 복사)가 추가되고, SHA-256 불일치 실패에는 **`SHA 기대 01234567… · 실제 fedcba98…`** 앞부분 요약이 보입니다. 받아 둔 대기 APK가 있으면 성공 기록 줄을 탭해 **이름·용량·SHA-256 요약**을 보고 **[파일 지우기]**로 정리할 수 있습니다. 설정 탭에는 열어 둔 도움말 `help.*` 25개를 한 번에 접고 고아 키도 정리하는 **[도움말 모두 접기]** 버튼이 생겼습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

**v0.6.1 추가**: 교차 패치 — PadCTS v1.3.16·SmoothOS v0.5.5의 다운로드 통계 한 줄·실패 상세 복사·SHA 앞부분 요약과 `CANCEL_LOCK`/`DOWNLOAD_HISTORY_LOCK`/단일 `finishedAt` 타임스탬프를 반영했습니다. 감사 수정 — 취소 요청이 다운로드 시작 직후 초기화에 지워지던 경합, `[다운로드 기록 지우기]`와 동시 append가 지운 기록을 되살리던 경합, SHA-256 불일치가 기대/실제 해시를 잃던 문제를 고쳤습니다.

**v0.6.0 새 기능**: 섹션 도움말 `ⓘ`을 열어 둔 상태를 화면 재생성·탭 이동 뒤에도 기억합니다(`help.*` 허용 목록 정리 포함). 최근 다운로드 기록의 **실패·취소 줄을 탭**하면 시각·결과·파일·정제된 사유 전문(최대 200자)과 분류별 다음 행동을 다이얼로그로 보여 주고 **[다시 받기]**로 바로 다시 내려받습니다. 업데이트를 내려받는 동안 진행 줄 아래 **단색 가로 진행 막대**(0~100% 결정적, 전체 크기를 모르면 indeterminate, 취소·완료·실패 시 숨김)가 움직입니다. 늦게 누른 [다운로드 취소]가 설치 화면을 자동으로 열지 않도록 보강했고, 오래된 워커의 `finally`가 새 다운로드의 취소 상태를 지우지 않게 했습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

**v0.6.0 추가**: 교차 패치 — SmoothOS v0.5.4·PadCTS v1.3.14·PadFont v1.3.12의 다운로드 기록 상세 다이얼로그·가로 진행 막대·늦은 취소 처리를 반영했습니다. 감사 수정 — 결과 배달 직전의 늦은 취소가 설치 화면을 열던 문제(`CANCEL_TOO_LATE`), 오래된 워커 `finally`가 취소 플래그를 지우던 경합(`downloadWorker == Thread.currentThread()`), 다운로드 기록 손상 값·취소 사유 표시를 정리했습니다.

**v0.5.9 새 기능**: 섹션·아코디언 제목 옆의 맨 글자 `?` 도움말 토글을 **선형 원형 `ⓘ` 정보 아이콘**(24dp, 48dp 터치, 열면 닫기 `×` + 강조 색)으로 바꿨습니다. 아코디언 헤더는 **제목·빈 공간·화살표와 그 아래까지 헤더 행 어디를 눌러도 펼쳐지고 접히며**, 셰브런 이미지는 클릭·포커스·TalkBack 대상이 아닙니다. 업데이트 다운로드 **진행률·재시도 번호를 변경 불가 `UpdateCenter` 스냅샷**에 두어 화면이 재생성돼도 이어서 표시하고, 최근 **다운로드 결과 3건**(성공·취소·실패 — 시각·파일·사유)을 저장해 UPDATE 카드와 진단에 `다운로드 기록 (최근 3건)`으로 보여 주며 `[다운로드 기록 지우기]`로 지웁니다. `Authorization: Bearer ghp_…` 헤더가 `Bearer ******`로 이중 마스킹되던 버그를 정규형 `Bearer ***`로 고쳤습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

**v0.5.9 추가**: 교차 패치 — SmoothOS v0.5.3·PadCTS v1.3.14·PadFont v1.3.11의 `ⓘ` 아이콘·아코디언 전체 행 탭·진행률 스냅샷·다운로드 기록·`Bearer ***` 정규화를 반영했습니다. 감사 수정 — 진행률 콜백이 adopt된 새 화면(`onDownloadProgress`)으로 계속 전달되고, `DownloadHistory`는 손상·타입 불일치 기록을 안전하게 거부하며 사유·파일의 토큰을 마스킹합니다.

**v0.5.8 새 기능**: 확인 기록에 실패가 **2건 이상**이면 각 실패 줄 아래에 해당 분류의 **다음 행동** caption(`다음 행동: …` — 오프라인·HTTP 403·시간 초과는 기존 안내 문장, 그 밖의 실패는 `일시적인 오류일 수 있어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.`)을 보여 주고, 실패 상세 다이얼로그도 모든 실패에 다음 행동을 안내합니다. **[다운로드 취소]**를 누른 뒤에는 결과가 올 때까지 진행률을 멈추고 **취소하는 중…** 상태를 유지하며, 취소 소요 시간(`ms`)을 결과 안내와 진단(`다운로드 취소: 124ms`)에 남깁니다. 취소를 눌렀지만 이미 다운로드·검증이 끝난 경우에는 설치 화면을 자동으로 열지 않고 받아 둔 APK를 남깁니다. 토큰 마스킹은 `AUTH_HEADER` 값을 1자부터 가리고(`X-Api-Key: ab` → `***`), 기록이 비어 있을 때도 기억한 필터를 지우지 않습니다. 진행률 스로틀은 단조 시계로 바꿨고, 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

**v0.5.8 추가**: 교차 패치 — PadFont v1.3.10·PadCTS v1.3.13·SmoothOS v0.5.2의 `AUTH_HEADER` 최소 1자 마스킹·빈 기록 필터 보존·`storeVerifiedApk`/`.part` 정리를 반영했습니다. 감사 수정 — 취소가 늦으면 설치 화면을 자동으로 열지 않고, 취소 중 TalkBack 설명·진행률 동결·재생성 복원·`[기록 지우기]` prefs 가드를 보강했습니다.

**v0.5.7 새 기능**: 업데이트 다운로드가 재시도 대기 중에는 진행 줄에 **다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…**을 보여 주고, **[다운로드 취소]** 버튼으로 워커 스레드를 interrupt해 800 ms 대기를 즉시 깨고 `.part`만 지워 취소합니다(이전에 받아 둔 검증 APK는 유지). 홈 화면 위젯은 5초 되돌리기 창이 지나면 스스로 다시 그려 `탭하여 되돌리기` 안내를 상태 안내로 되돌리고, 상태 줄 터치 영역을 48dp로 넓혔습니다(새 권한 0개). **[진단 공유]**는 제목 `PayCal v0.5.7 진단`과 머리말(`필터 선택: … · 최근 성공률`)을 붙여 보내고, 공유 앱이 없으면 `공유 앱이 없어 복사했습니다`로 안내합니다. 확인 기록·진단의 오류 사유는 **토큰 마스킹**(`maskTokens` — GitHub 토큰·Authorization/Bearer·URL 자격 증명·비밀 쿼리 파라미터만 `***`, 멱등)을 거치고, 시간 초과는 **시간 초과 (16초 예산)**으로 표시합니다. 진행률 용량도 십진 `MB`로 맞췄습니다. 건수 배지·최근 성공률·원탭 **[다시 확인]**·다음 행동 안내·꽉 찬 메인 캘린더·홈 화면 위젯·원탭 기록·입금 없음 확인·분할 입금·주차별 예상 급여·퇴직금·OCR·백업·리퀴드 글래스 투명도 설정·선명한 크리스탈 유리 탭바·여백 5대 공식·권한 2개·불투명 다이얼로그·아이콘 5종·단색 `#FFFFFF`/`#000000` 캔버스는 그대로입니다.

**v0.5.7 추가**: 교차 패치 — SmoothOS v0.5.1·PadCTS v1.3.11·PadFont v1.3.9의 진단 공유 템플릿·토큰 마스킹·16초 예산 라벨을 반영했습니다. 감사 수정 — 남은 예산이 재시도 쉼보다 짧으면 마지막 오류 대신 `download timeout`으로 끝나고, 진행률의 1024×1024 MB를 십진 MB로 바꿨으며, 위젯 만료가 시계 역행 중 유효한 되돌리기를 지우지 않습니다.

**v0.5.6 새 기능**: 업데이트 APK 다운로드가 더 안정적으로 바뀌었습니다 — `cache/updates/PayCal-<버전>.apk.part`로 스트리밍하며 **최대 3회 재시도**(실패 뒤 800 ms → 1,600 ms 쉼), **선언된 Content-Length 64 MB 초과 사전 거부**, **`short read` 재시도**, **저장 공간 부족(ENOSPC) 즉시 중단**, **다운로드 전체 시간 예산 3분**을 두었습니다. 성공하든 실패하든 `.part` 임시 파일은 남지 않고, 크기·SHA-256·APK 구조를 모두 통과한 뒤에만 설치 대기 파일로 이름을 바꿉니다. `[진단 복사]`·`[진단 공유]` 본문에는 **확인 요약**(`전체 3 · 성공 2 · 실패 1 · 최근 3건 중 성공 2건 (67%)`)이 추가되고, 확인 소요 시간(ms)은 단조 시계로 재어 기기 시계를 바꿔도 흔들리지 않습니다. **건수 배지**·**최근 성공률**·원탭 **[다시 확인]** 버튼·**다음 행동 안내**·꽉 찬 메인 캘린더·홈 화면 위젯·원탭 기록·입금 없음 확인·분할 입금·주차별 예상 급여·퇴직금·OCR·백업·리퀴드 글래스 투명도 설정·선명한 크리스탈 유리 탭바·여백 5대 공식·권한 2개·불투명 다이얼로그·아이콘 5종·단색 `#FFFFFF`/`#000000` 캔버스는 그대로입니다.

**v0.5.6 추가**: 교차 패치 — `UpdateCheck.remainingMs`/`hopTimeout`/`expired`가 시계 뺄셈 오버플로와 1나노초 경계를 안전하게 처리하고, `openFollowingRedirects`가 모든 비-반환 경로에서 소켓을 닫으며, `downloadAttempt`는 처리되지 않은 `Error`가 나도 `.part`를 정리합니다. 감사 수정 — 확인 기록의 `ms`·`at`은 JSON 정수만 읽고, 확인 소요 시간은 단조 시계(`nanoTime`)로 측정하며, 대기 APK prefs 쓰기 실패를 성공으로 안내하지 않고, 저장 공간 부족(ENOSPC) 안내 문구를 추가했습니다.

## 다운로드 · 설치

<div align="left">

- 릴리스: <https://github.com/WaraGe/PayCal/releases/latest> — `PayCal-0.6.2.apk` 와 `PayCal-0.6.2.apk.sha256`
- 릴리스 노트: [docs/releases/v0.6.2.md](docs/releases/v0.6.2.md)
- SHA-256 확인 후 설치하세요. 서명: APK Signature Scheme v3 전용(minSdk 28).
- 앱 안 `[근무지 · 설정] → 앱 업데이트`에서 새 버전을 확인할 수 있습니다(GitHub `WaraGe/PayCal`, SHA-256 검증 후 설치 화면).

</div>

## 첫 급여 계산하기

<div align="left">

1. **근무지 · 설정**에서 근무지를 추가하고 시급, 정산 시작일, 사업장 규모와 공제 방식을 지정합니다.
2. **캘린더**에서 근무한 날짜를 누르고 출퇴근 시각과 휴게 시간을 입력합니다. 반복되는 근무는 템플릿으로 저장하세요.
3. **급여·통계**에서 기본급, 주휴수당, 연장·야간·휴일 수당과 공제 내역을 확인합니다. 전월과 비교하거나 실제 입금액과 차이가 나는 날짜를 확인할 수 있습니다.

</div>

표시 금액은 입력한 조건과 앱에 포함된 기준으로 계산한 **예상액**입니다. 급여명세서와 함께 확인하세요.

## 급여명세서와 근로계약서 스캔

**스캔**에서 사진을 찍거나 불러온 뒤 <strong>사진 글자 읽기 (기기 안)</strong>를 선택하세요. 기본 OCR은 인터넷 연결 없이 한글과 영문을 읽습니다. 인식한 근무지와 금액은 원본과 대조한 뒤 반영하세요.

Gemini OCR은 선택 사항입니다. 본인 API 키를 등록하고 전송을 승인하면 사진이 Google로 전송됩니다. [OCR 구현 방식](docs/OCR_DECISION.md)

## 권한과 개인정보

<div align="left">

- 선언한 권한은 **`INTERNET`**(앱 업데이트 확인)과 **`REQUEST_INSTALL_PACKAGES`**(업데이트 설치 화면 여는 용도) **2개뿐**입니다.
- 저장소·위치·연락처·카메라 권한을 요청하지 않습니다. 사진은 시스템 사진 선택창(`ACTION_OPEN_DOCUMENT`) 또는
  앱 전용 임시 파일(`ScanProvider`, `cache/scans/capture.jpg`)로만 다루며 외부로 보내지 않습니다(선택형 Gemini API 모드 제외).
- 모든 근무 기록·설정은 기기 안(`SharedPreferences`)에만 저장됩니다. 백업 JSON은 사용자가 직접 내보낸 파일/글자로만 옮겨집니다.
- **사진 OCR과 Gemini API 키(선택)**: 온디바이스 OCR은 오프라인이며 사진을 외부로 보내지 않습니다. 본인 Gemini API 키를 저장해 `[Gemini API로 읽기]`를 눌렀을 때만 확인 창을 거쳐 사진이 Google Gemini API로 전송되고 본인 키의 사용량·요금이 적용됩니다. 키는 앱 전용 `SharedPreferences`(`paycal_secret`)에만 저장되며 백업 JSON·앱 정보·업데이트·로그·공유에 포함되지 않고, 앱 코드·저장소·APK에 하드코딩된 키가 없습니다.

</div>

<details>
<summary>계산 기준과 출처</summary>

### 앱에 적용된 수치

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

<div align="left">

- 시급이 그 해 최저임금보다 낮으면 근무지 목록·정산 요약·근무 편집에 안내가 뜹니다(2027년 근무에 시급
  10,320원 → "2027년 최저시급 10,700원보다 380원 낮습니다").
- 전체 출처 링크와 공휴일 표는 [docs/SOURCES.md](docs/SOURCES.md)에 있습니다.

</div>

## 계산 규칙

<div align="left">

- **주휴수당**(근무지별·주(월~일)별 · 사업장 규모 무관): 1주 15시간 이상 + 결근 없음 → `min(주 근무시간, 40h) ÷ 40 × 8h × 시급`(원 단위 반올림).
  예: 14h 54m → 0원, 15h → 30,960원, 20h → 41,280원, 24h → 49,536원, 22.5h → 46,440원, 45h → 40h 상한 82,560원. 근무지가 여러 곳이면 **근무지별로 따로** 판정합니다.
- **온전한 주 기준**: 정산 시작일 25일 등으로 기간이 걸쳐도 주휴·주 40시간은 **월~일 한 주 전체**로 판정하고, 그 주 **일요일이 속한 정산 기간(달력 월)에 한 번만** 반영합니다. 기간 밖 근무는 판정에만 쓰고 기본급에는 넣지 않습니다(시급노트와 같은 기준).
- **가산(상시 5인 이상 사업장만)**: 연장(1일 8시간·주 40시간 초과) ×0.5, 야간(22:00~06:00) ×0.5,
  휴일(공휴일) 8시간 이내 ×0.5(1.5배)·8시간 초과 ×1.0(2배). 5인 미만은 가산 없음. 휴일+야간+8시간 초과는 각각 더해지고, 휴일 근무는 주 40시간 연장에서 제외합니다.
- **공제**: 없음 / 3.3% / 4대보험(2026 근로자 요율). 각 항목 원 단위 버림 후 10원 미만 버림. 식대·수당은 비과세로 보고 공제 대상에서 제외.
- **정산 시작일 1~28일**: 1이면 1일~말일, 25면 매월 25일~다음 달 24일을 한 정산 기간으로 계산합니다. 2026-12-25~2027-01-24처럼 해를 넘기면 2026년 10,320원·2027년 10,700원을 함께 안내합니다.

</div>

2028년 이후의 최저임금과 공휴일 표는 포함되어 있지 않습니다.

</details>

<details>
<summary>빌드, 테스트 및 프로젝트 구조</summary>

## 빌드 · 테스트

요구: JDK 17, Android SDK platform 35 + build-tools 35.0.0 (`aapt2`, `d8`, `zipalign`, `apksigner`). Gradle 없음.

<div align="left">

```bash
./build.sh                 # → paycal-unsigned.apk (ANDROID_HOME 또는 /workspace/.cache/toolchain/sdk 사용)
sh tests/run-tests.sh      # 데스크톱 JVM 단위 테스트 (3,396개 검사)
```

</div>

서명(v3 전용):

<div align="left">

```bash
set -a; . /workspace/paycal-keystore/keystore.env; set +a
apksigner sign --ks "$PAYCAL_KEYSTORE" --ks-type JKS --ks-key-alias "$PAYCAL_KEY_ALIAS" \
  --ks-pass env:PAYCAL_STORE_PASS --key-pass env:PAYCAL_KEY_PASS \
  --v1-signing-enabled false --v2-signing-enabled false --v3-signing-enabled true \
  --min-sdk-version 28 --out PayCal-0.6.2.apk paycal-unsigned.apk
```

</div>

릴리스 키스토어는 저장소 밖 `/workspace/paycal-keystore/`에 있습니다(`*.jks`, `keystore.env` 커밋 금지).

## 디자인 규칙

<div align="left">

- **단색 무채색 배경만**: 라이트 `#FFFFFF`, 다크 `#000000` 캔버스(표면 단차 `#F5F6F8` / `#141414`). 그라데이션·오브·색조 배경 없음.
- **선명한 크리스탈 유리 하단 탭바**(v0.4.6): 서리 블러 0%, 바깥 캡슐과 선택 알약 모두 반투명 유리 + 흰빛 스펙큘러 림·상단 렌즈 하이라이트. 카드·다이얼로그·배경은 0% 그라데이션 단색입니다. 투명도 슬라이더(`dock_glass_pct`·`card_glass_pct`, 0% 불투명 → 100% 완전 투명)는 그대로 동작합니다.
- **홈 = 꽉 찬 메인 캘린더**(v0.4.6): 상단 컴팩트 헤더(근무지 1줄) + 월 예상 실수령액 띠(`2,619,527원 · 근무 18일 · 연장 50h`, 누르면 급여·통계) + 화면 중앙 풀-폭 클린 달력(상태 점·짧은 태그 `16-22`/`연차`/`휴무`/`연+2`·예상 금액 tabular-nums·오늘 링·선택일 반전 원+하이라이트) + 달력 바로 아래 선택한 날 요약과 원탭 기록 바(`[정상]` `[연장 +]` `[휴무]` `[상세]`, 48dp·8dp 간격).
- **여백 5대 공식**: 8·16·24dp만 · 같은 묶음 8dp · 묶음 사이 24dp · 왼쪽 시작선 16dp(넓은 화면 24dp) · 버튼 터치 영역 최소 48×48dp · 인접 버튼 8dp.
- **모든 다이얼로그는 항상 불투명**(`GlassOpacity.DIALOG_PERCENT = 0`) — 슬라이더와 무관.

</div>

## 프로젝트 구조

<div align="left">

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
  CalendarGrid.java        월간 달력 격자(공휴일·오늘·근무 칩·연장/특근 상태)
  HomeCalendar.java        홈 달력 문구·월 띠·짧은 태그(16-22/연+2/휴무)·선택한 날 요약·원탭 기록(정상/연장+/휴무) (순수 Java, v0.4.6)
  Json.java / PayStore.java            JSON 백업·복원, 저장소, CSV 급여명세서
  DocumentParser.java      명세서·근로계약서 한국어 텍스트 파서 — OCR 오인·2027 문구 보강 (순수 Java)
  OcrSpec.java             OCR 사양·번들 파일 해시·배율·글자 정리 (순수 Java, v0.1.1)
  LocalOcr.java            온디바이스 Tesseract OCR 래퍼 (assets/tessdata 복사·TessBaseAPI)
  OcrPrefs.java            본인 Gemini API 키 앱 전용 저장소 (paycal_secret, 비노출)
  GeminiOcr.java           선택형 Gemini API OCR 요청·응답·키 가림 (순수 Java, v0.1.1)
  DateTimeInput.java       날짜·시각 피커 값 변환·범위 검증(13월/32일/평년 2·29/24시/60분 거부) (순수 Java, v0.1.2/v0.4.6)
  NumberInput.java         날짜·시간·숫자 입력칸 엄격 정수 판정·범위 상태·명시적 오류 (순수 Java, v0.4.6)
  PhotoOrientation.java    사진 EXIF 방향(1~8) 회전·반전·가로세로 바뀜 규칙 (순수 Java, v0.1.3)
  SafePrefs.java           SharedPreferences getAll() 타입 안전 읽기 (순수 Java, v0.1.4)
  ScanProvider.java        카메라 촬영용 앱 전용 content provider
  GlassOpacity/LiquidGlassDrawable/GlassDock/GlassSliderTrack/Views/...   공용 Liquid Glass 프레임
  AppUpdater/UpdateCenter/UpdatePopup/UpdateProvider.java   앱 내 업데이터 (GitHub Releases + SHA-256)
  IconChoice/LauncherIcons.java   선택 가능한 런처 아이콘 5종
res/                       values(-night) colors/styles, vector icons, 5종 mipmap 아이콘
assets/tessdata/           번들 OCR 언어 데이터 kor·eng (tessdata_fast, Apache-2.0)
libs/tesseract4android/   Tesseract4Android 4.9.0 classes.jar + arm64-v8a·armeabi-v7a JNI .so
tests/                     PayCalTest.java + run-tests.sh (3,396개 검사)
tools/make_icons.py        5종 아이콘 생성 스크립트(PIL)
docs/SOURCES.md            공식 출처·공휴일 표·벤치마크 기록
docs/OCR_DECISION.md       OCR 결정: v0.1.1 온디바이스 Tesseract 도입 근거·파일 해시·선택형 Gemini API 키 모드
docs/releases/v0.6.2.md    v0.6.2 릴리스 노트 (대기 APK 파일 지우기·남은 시간·chunked KB/MB·TalkBack 버킷·digest 라벨)
docs/releases/v0.6.1.md    v0.6.1 릴리스 노트 (다운로드 통계·복사·SHA 요약·파일 지우기·도움말 모두 접기)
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

</div>

</details>

실기기에서의 사진 인식 정확도와 화면 동작은 추가 확인이 필요합니다. [참고 앱](docs/BENCHMARK.md)과 [이전 README 전문](https://github.com/WaraGe/PayCal/blob/903aa4d5773907715ff3578b938faa933b95e623/README.md)에서 기능별 변경 내역과 검증 범위를 확인할 수 있습니다.

## 라이선스

GPL-3.0-only. `LICENSE` 와 `THIRD_PARTY_NOTICES.md` 를 보세요.

</div>
