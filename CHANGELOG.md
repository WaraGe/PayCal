# PayCal — Changelog

## v1.0.0 — 2026-12-31

`versionCode 72`. **최종 정식 메이저 릴리스 v1.0.0 — 새 기능 없이 전체 코드·UI·로직 마지막 꼼꼼한 버그 감사와 마감 다듬기, 6개 언어 README·문서 정리** — 핵심 급여·근무·연장(1.5배)·야간·휴일·연차수당·퇴직금 계산기, 근무지 보관/복원(`ShiftPlanner`·`PaydayCountdown`), 홈 화면 위젯(`undo` 경합), 백업/복원(`BackupValidator`·`RestoreDelta`), 업데이트·다운로드·설치·저장 공간 정리(`UpdateStorage`)·기록 10건·필터 칩(`TLS` 포함)·`[되돌리기]`·진단 보고서·대기 APK 차단/삭제·캐시 무효화를 경계값·NULL·경합·누수 관점에서 다시 점검했습니다. 이번 감사에서는 두 가지 실제 버그를 찾아 고쳤고, UI 규칙(순수 화이트/블랙 단색 배경·선명한 반투명 크리스탈 유리·8·16·24dp 여백·48dp 터치·8dp 간격·둥근 `ⓘ` 정보 아이콘 + 아코디언 헤더 전체 탭·날짜·시간·숫자 직접 편집·오류 차단·360dp 잘림)은 그대로 유지됩니다. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로이며, 버전·문서·README 6개 언어를 `v1.0.0`으로 맞췄습니다.

### 1. 발견·수정한 실제 버그

1. **금액 입력칸(`MoneyInput.state`)이 `"+0"`·`"+000"`을 유효한 0원으로 받던 문제**: 숫자 입력칸(`NumberInput.parse`)은 v0.4.8부터 `"-0"`·`"+0"`을 모두 정수가 아닌 `INVALID`로 거부했는데, 금액 칸의 `rejectSignedZero`는 `-` 부호만 보고 있어 `+0`이 0원 이상 칸(월급·식대·입금액 등)에서 유효한 금액으로 통과했고 `[저장]`까지 진행될 수 있었습니다 → 부호(`+`/`-`)가 붙은 0은 모두 `STATE_INVALID` + 인라인 오류(`금액 값은 숫자로 입력해 주세요`)로 거부합니다. `"+5"`·`"0"`·`"000"`은 그대로 유효하고 `MoneyInput.step("+0", +1만)`은 0원에서 출발합니다. 테스트: `v100Audit`.
2. **`PayCalculator`가 직접 받은 월 기본급(`Workplace.baseSalary`)을 저장 한도로 자르지 않던 문제**: `PayStore.decode`·`BackupValidator`·근무지 입력 폼은 월 기본급을 `MAX_BASE_SALARY`(10억 원)로 자르지만, 계산기는 `fixedAllowance`·`fixedMealNonTax`만 자르고 `baseSalary`는 그대로 더해, `baseSalary = Long.MAX_VALUE` + 고정수당 1억에서 합이 long을 넘어 **세전·실수령이 0원으로 떨어졌습니다**(`effectiveHourlyWage`의 환산 시급도 같은 이유로 0) → `clampedBaseSalary(w)`(0~`MAX_BASE_SALARY`)로 자른 뒤 기본급·환산 시급에 쓰고, `t.basePay`도 `t.baseSalary`를 씁니다. 정상 범위(예: 기본급 300만 + 고정수당 20만 = 320만)와 시급제 계산·공제는 그대로입니다. 테스트: `v100Audit`.

### 2. 마지막 버그 감사 점검 범위 (변경 없음 확인)

- **급여·근무 계산**: `PayCalculator`(기본급·연장 1.5배·야간·휴일 법정/추가수당형·특근·주휴수당·월급제 고정 시간 창 `RegularHours`·추가 지급/차감·비과세 식대 20만)·`PayCycle`(정산 기간·온전한 월~일 주차)·`PayPeriod`(전월 16일~당월 15일)·`Holiday`(2026·2027 공휴일·대체공휴일, 2027 설날 2/7·추석 9/15 재확인)·`Severance`(재직일수·최근 3개월·상여금·연차수당 3/12·퇴직소득세 8단계)·`NetTarget`·`GoalProgress`·`MonthCompare`·`WeeklyLimit`.
- **근무지·기록**: `ShiftPlanner`(보관 근무지 대체 거부·중복 방지·「월~금」 복사)·`PaydayCountdown`(보관 근무지 제외·짧은 달 말일 보정)·`HomeCalendar`·`PayWidget`·`PayCalWidget`·`WidgetActionReceiver`(위젯 5초 되돌리기 경합·`pending_undo` 합치기·dirty 표시)·`BackupValidator`·`RestoreDelta`·`RestoreDelta` 지문 비교.
- **업데이트·다운로드**: `UpdateHistory`·`DownloadHistory` 최근 10건 창·분류 6/7키(`TLS` 포함)·`[기록 요약]` 배분(`summaryFilterShortcuts`)·`summaryCategoryLine`·`countsLine`·`[되돌리기]` 보관/재생성(`undoDialogKind`)·진단 보고서 토큰 마스킹·`UpdateStorage`(NOFOLLOW·6시간 `.part` 보호·디렉터리 안전)·`InstallCheck`/`InstallArchiveCache`·대기 APK 차단(`pendingInstallBlock`)·삭제 확인 창·캐시 비우기(`pendingShaCache`·`pendingSignerCache`·`pendingMetaCache`·`pendingInstallCache`).
- **입력 검증**: `NumberInput`·`MoneyInput`·`DateTimeInput`(13월·32일·평년 2/29·24시·25시·60분 차단) — 위 1번 외 이상 없음.
- **UI 규칙**: 순수 `#FFFFFF`/`#000000` 캔버스(그라데이션 0%·오브 없음), 서리 블러 없는 선명한 반투명 크리스탈 유리 탭 바, 8·16·24dp 여백·48×48dp 터치·인접 버튼 8dp, 둥근 `ⓘ` 정보 아이콘(열면 `×`), 아코디언 헤더 전체 탭, 십진 `KB`/`MB`/`GB`/`TB` 표기만.

### 3. 문서·README 6개 언어

- `README.md`·`README.en.md`·`README.zh-CN.md`·`README.zh-TW.md`·`README.ja.md`·`README.th.md` — 현재 버전 `v1.0.0`(`versionCode 72`), **v1.0.0 최종 안정화** 안내 문단, 릴리스 링크 `PayCal-1.0.0.apk`·`docs/releases/v1.0.0.md`, 테스트 검사 수, 서명 명령 예시의 파일 이름을 갱신하고 `한국어 | English | 简体中文 | 繁體中文 | 日本語 | ไทย` 전환 링크를 유지했습니다.
- `docs/releases/v1.0.0.md`(이 릴리스 노트)·`docs/SOURCES.md` 69절.

### 4. 저장·검증

- JVM 테스트: 기존 3,599 유지 + `v100Audit` 회귀 — **3,607/3,607 PASS**.
- 매니페스트 `versionCode 72` / `versionName 1.0.0`, `AppUpdater.USER_AGENT` `PayCal/1.0.0`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 69절, 6개 언어 README v1.0.0, `docs/releases/v1.0.0.md`.
- 릴리스 자산 `PayCal-1.0.0.apk` · SHA-256 · 서명 v3 전용·권한 2개 — GitHub Releases `Latest` 실측은 `docs/releases/v1.0.0.md`에 기록합니다.

## v0.6.11 — 2026-12-30

`versionCode 71`. **대기 APK 정보 한 줄 정리(`pendingMetaInfoLine` — 360dp·1.15× 폭 예산 279dp) + 저장 공간 정리 안내(`UpdateStorage` — 오래된 `.idsig`/`.part` 십진 `KB`/`MB`·NOFOLLOW 원탭 정리) + 차단된 대기 APK 업데이트 팝업 `[파일 지우기]` 바로가기(확인 창 연결) + `[기록 요약]` 바로가기 최근 실패 우선·교대 배분(`summaryFilterShortcuts`)·실패 분류 줄 0건 숨김(`summaryCategoryLine`) + 다운로드 결과별 건수 한 줄(`countsLine`) 카드 반영 + 감사 수정(설치할 수 없는 대기 APK에서 설치 권한 callout이 먼저 보이던 순서)** — 카드 대기 줄이 `대기 APK: v0.6.11 · 코드 71 · SDK 28` 한 줄(470dp → 279dp)로 짧아지고 용량은 릴리스 `APK 크기` 줄·`[파일 지우기]` 확인 창·다운로드 상세에 그대로 남습니다. `cache/updates`의 받아 둔 업데이트 파일과 오래된 `.idsig`/`.part` 잔존은 `저장 공간 정리 · 받아 둔 업데이트 파일 10.00 MB · 오래된 .idsig/.part 2건 3.15 KB` 한 줄로 보이고, 잔존이 있을 때만 `[오래된 파일 정리]` 원탭 버튼(대기 동반 파일·6시간 안의 `.part`·실제 디렉터리 보호·링크만 NOFOLLOW 삭제)이 붙습니다. 차단된 대기 APK는 업데이트 팝업에서 `[파일 지우기]`로 카드와 같은 확인 창을 거쳐 정리하고, `[기록 요약]` 바로가기는 1칸이면 더 최근 실패 쪽·2칸 이상이면 확인 → 다운로드 교대로 배분되며 실패 분류 줄은 1건 이상인 분류만 적습니다. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로입니다.

### 1. 대기 APK 정보 한 줄 정리 · `countsLine` 카드 반영 (v0.6.10 후보 3)

- **`UpdateHistory.pendingMetaInfoLine(versionName, versionCode, minSdk)`** — `대기 APK: v0.6.11 · 코드 71 · SDK 28`(470dp → 279dp, 카드 안쪽 296dp의 94%). 이름은 `cleanLine`·16자 서로게이트 안전 자름, `v`/`V` 한 번, 모르는 값 `?`, 999·999,999 클램프. 용량은 `APK 크기` 줄·`[파일 지우기]` 확인 창·다운로드 상세에 그대로.
- **`DownloadHistory.countsLine` 카드 반영** — 결과별 건수 한 줄(`성공 1 · 취소 1 · 실패 1 · HTTP 5xx ×1`)을 `statsLine` 바로 아래에 그립니다(NextStop v0.1.37·PadFont v1.3.16 카드 패리티).

### 2. 저장 공간 정리 안내 `UpdateStorage` (NextStop v0.1.42 · PadFont v1.3.23 · SmoothOS v0.6.5 · PadGuard v0.3.15 패리티)

- **`UpdateStorage`**(순수 Java) — `scan(File, pendingFileName, nowMs)`(최대 512건)·`totalBytes`·`clean`·`spaceLine`·`cleanButtonA11y`·`cleanToast`·`Leftover`·`CleanResult`. `PayCal-*.apk.idsig`/`.part`만 대상, 대기 동반 파일·6시간 이내 `.part` 보호(정확히 6시간 보존 — `cleanupStaleApks` 경계와 같음), 링크는 링크만 0바이트로 세어 unlink(NOFOLLOW), 실제 디렉터리·특수 파일 제외, 안전한 대기 이름만 보호.
- **`AppUpdater.regularFileSizeNoFollow(File)`** — 링크를 따라가지 않는 일반 파일 크기(아니면 0).
- **카드** — `저장 공간 정리 · 받아 둔 업데이트 파일 … · 오래된 .idsig/.part N건 …` 한 줄과 잔존이 있을 때만 `[오래된 파일 정리]`(`MainActivity.cleanStaleUpdateFiles` — 다운로드 중에는 안내만), 결과 토스트.

### 3. 차단된 대기 APK 업데이트 팝업 `[파일 지우기]` 바로가기 (SmoothOS v0.6.5 패리티)

- **`MainActivity.showUpdateDialog`** — 차단(`pendingInstallBlock`)이면 팝업에 대기 APK 정보·사전 안내·차단 이름·`[파일 지우기]` 안내를 붙이고 `[닫기]`·`[파일 지우기]`를 둡니다(누르면 팝업을 닫고 `deletePendingApkFromCard` 확인 창).

### 4. `[기록 요약]` 바로가기 최근 실패 우선·교대 배분 · 분류 줄 0건 숨김 (PadGuard v0.3.15 · NextStop v0.1.42 · PadFont v1.3.23 · PadRemote v0.1.42 · SmoothOS v0.6.5 패리티)

- **`UpdateHistory.SummaryShortcut`·`summaryFilterShortcuts`** — 1칸이면 가장 최근 실패 쪽(같은 시각이면 확인), 2칸 이상이면 확인 → 다운로드 교대. `showUpdateSummaryDialog`가 이 한 번의 배분으로 버튼을 채웁니다(최대 2개·6버튼 상한·`focusChip`·TalkBack 유지).
- **`UpdateHistory.summaryCategoryLine`·`DownloadHistory.summaryCategoryLine`** — `[기록 요약]` 분류 줄은 1건 이상인 분류만(`확인 실패 분류 · 시간 초과 1`). 0건 포함 `categoryCountsLine`은 `[진단 공유]` 머리말·`[진단 복사]`용으로 유지.

### 5. 발견·수정한 실제 버그

1. **설치할 수 없는 대기 APK에서 설치 권한 callout이 먼저 보이던 문제**: 차단 판정을 `canInstall()`보다 앞에 둠. 테스트: `v071Audit`.
2. **대기 APK 카드 줄이 360dp·1.15×에서 두 줄로 접히던 문제**: `pendingMetaInfoLine` 한 줄(279dp). 테스트: `v071Audit` 폭 예산.
3. **`[기록 요약]` 바로가기가 확인 기록부터 채워 다운로드 바로가기가 굶던 문제**: `summaryFilterShortcuts` 교대 배분. 테스트: `v071Audit`.
4. **`[기록 요약]` 분류 줄이 0건 분류까지 적던 문제**: `summaryCategoryLine`. 테스트: `v071Audit`.
5. **`UpdateStorage.clean` 경계 점검**: 링크만 unlink·디렉터리 실패 집계·대기 동반 파일 생존. 테스트: `v071Audit` 임시 디렉터리 실동작.
6. **반복 렌더 비용 점검**: `listFiles` 1회 + `lstat`만(내용·해시·아카이브 미읽기, `regularFileSizeNoFollow`만 사용). 테스트: `v071Audit` 소스 계약.

### 6. 저장·검증

- JVM 테스트: 기존 3,563 유지 + `v071Audit` 회귀 — **3,599/3,599 PASS**.
- 매니페스트 `versionCode 71` / `versionName 0.6.11`, `AppUpdater.USER_AGENT` `PayCal/0.6.11`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 68절, 6개 언어 README v0.6.11, `docs/releases/v0.6.11.md`.
- 릴리스 자산 `PayCal-0.6.11.apk` · SHA-256 · 서명 v3 전용·권한 2개 — GitHub Releases `Latest`와 실측은 `docs/releases/v0.6.11.md` 7절에 기록.

## v0.6.10 — 2026-12-30

`versionCode 70`. **대기 APK `minSdk`·같은 `versionCode` 사전 안내(`pendingCompatNotice`) + 설치 차단 판정(`pendingInstallBlock`·`pendingInstallBlockNotice`·`pendingDeleteHint`) 시 비활성 `[설치할 수 없어요]`·`[파일 지우기]` 안내 + 분류 칩 다시 탭 시 `전체` 해제(`toggleSelection`) + 바로가기·칩 포커스(`focusChip`)·TalkBack(`filterShortcutA11y`·버튼별 `contentDescription`) + 감사 수정(`filterShortcutLabel` 분류가 아닌 필터 빈 값·바로가기 6건 접힘 해제·보관 근무지 활성 보정·`ShiftPlanner` 보관 대체 근무지 거부·`currentVersionCode` 캐시)** — 받아 둔 대기 APK의 매니페스트 메타(`minSdk`·`versionCode`)를 설치 창 전에 판정해, 기기 API보다 높은 `minSdk`나 설치본과 같은 `versionCode`를 사전 안내하고 막는 이유(서명 불일치·버전 낮음·패키지 불일치·`minsdk`·`same`)가 있으면 `[파일 지우기]`를 안내하며 주 동작 버튼을 흐린 비활성 `[설치할 수 없어요]`로 바꿉니다. `launchPendingInstall`도 같은 결정을 써서 `minsdk`·`same`이면 설치 창을 열지 않고 설명합니다. 분류 칩을 다시 누르면 `전체`로 풀리고, `[기록 요약]` 바로가기는 그 기록 블록의 접힘까지 펼치며 TalkBack 설명 `필터 적용: …`을 받습니다. 버전은 PadFont v1.3.10 이후 규칙대로 `v0.6.10`. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로입니다.

### 1. 대기 APK `minSdk`·같은 `versionCode` 사전 안내 + 차단 시 비활성 `[설치할 수 없어요]`·`[파일 지우기]` 안내 (SmoothOS v0.6.4 · PadRemote v0.1.41 패리티)

- **`UpdateHistory.pendingCompatNotice(minSdk, versionCode, deviceSdk, installedVersionCode)`** — `이 APK는 Android API N 이상이 필요해 이 기기(API M)에는 설치할 수 없어요.` / `이미 설치된 버전과 versionCode가 같아요(N). 설치해도 버전이 바뀌지 않아요.`(minSdk 우선, 0은 침묵, 999·9,999,999,999로 자름).
- **`UpdateHistory.pendingInstallBlock(blockReason, minSdk, archiveVersionCode, deviceSdk, installedVersionCode)`** — `InstallCheck` 사유 그대로 → `"minsdk"` → `"same"` → `""`. **`pendingInstallBlockNotice`** = `이 파일은 설치할 수 없어요 · 서명 불일치.` 등(`InstallCheck.shortLabel`), **`pendingDeleteHint`** = `[파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.`, **`PENDING_BLOCKED_BUTTON`** = `설치할 수 없어요`.
- **카드 (`buildUpdateCard`)** — 대기 APK 정보 아래 `pendingCompatNotice`·`pendingInstallBlockNotice`·`pendingDeleteHint` 캡션, 차단이면 비활성 `[설치할 수 없어요]`(`setEnabled(false)`·0.45f·클릭 없음). 서명 불일치 callout·설치 권한 callout·정상 `[업데이트 설치]` 유지.
- **설치 직전 (`launchPendingInstall`)** — `InstallCheck` 사유 뒤에도 `pendingInstallBlock`이 `minsdk`·`same`이면 `showPendingInstallBlockedDialog(pmeta)`(사전 안내 + `[파일 지우기]`).

### 2. 분류 칩 다시 탭 시 `전체` 해제 + 바로가기·칩 포커스·TalkBack 접근성 보강 (SmoothOS v0.6.4 · PadFont v1.3.22 패리티)

- **`toggleSelection`** (확인·다운로드) — 이미 고른 실패 분류 칩을 다시 누르면 `전체`, 다른 칩은 그대로 선택, 기본 칩(전체·성공·실패) 유지.
- **`focusChip`** — 칩 클릭 뒤 해제면 `[전체]` 칩, 켜면 그 분류 칩으로 포커스·스크롤(`setFocusableInTouchMode`·`requestFocus`·`requestRectangleOnScreen`). `render()`가 칩 참조를 비움.
- **`[기록 요약]` 바로가기** — `open.update_records`와 그 블록 접힘(`open.update_history`/`open.update_dl_history`)을 함께 켜고 `focusChip`. 10인자 `showGlassDialog`가 버튼별 `contentDescription`(`filterShortcutA11y(label)` = `필터 적용: 확인 · HTTP 5xx 1`)을 받음(9인자 위임은 null).

### 3. 발견·수정한 실제 버그

1. **분류가 아닌 필터에도 바로가기 이름을 만들던 문제 (`filterShortcutLabel`)**: `isCategoryFilter`가 아니면 `""`. 테스트: `v070Audit`.
2. **`[기록 요약]` 바로가기가 6건 이상 접힌 블록을 펼치지 않던 문제**: 접힘 pref도 켬. 테스트: `v070Audit`.
3. **보관 근무지에 템플릿 새 근무가 붙던 문제**: `ShiftPlanner` 대체 근무지에서 보관 거부 + `MainActivity.ensureActiveWorkplaceOpen()` 6곳. 테스트: `v070Audit` 실동작.
4. **설치 직전 검사가 `minSdk` 초과·같은 `versionCode`를 막지 않던 문제**: `launchPendingInstall`에 연결. 테스트: `v070Audit`.
5. **카드 렌더마다 `PackageManager`에 묻던 `currentVersionCode`**: `installedVersionCodeCache`. 테스트: `v070Audit`.

### 4. 저장·검증

- JVM 테스트: 기존 3,547 유지 + `v070Audit` 회귀 — **3,563/3,563 PASS**.
- 매니페스트 `versionCode 70` / `versionName 0.6.10`, `AppUpdater.USER_AGENT` `PayCal/0.6.10`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 67절, 6개 언어 README v0.6.10, `docs/releases/v0.6.10.md`.
- 릴리스 자산 `PayCal-0.6.10.apk` · SHA-256 · 서명 v3 전용·권한 2개 — GitHub Releases `Latest`와 실측은 `docs/releases/v0.6.10.md` 5절에 기록.

## v0.6.9 — 2026-12-30

`versionCode 69`. **TLS 전용 분류 칩·건수 분리(`FILTER_TLS`, `TLS` 라벨) + 확인 실패 `그 밖의 실패` 전용 다음 행동(`NEXT_OTHER`·`nextAction`·`categoryNextAction` 우선) + `[되돌리기]` 확인 창 화면 재생성 유지(`undoDialogKind`·`canUndo`·`undoable*HistoryCount`·`dialogDismissHook`) + 모르는 다운로드 결과 코드 집계 일관성 점검·`DownloadHistory.countsLine` + 감사 수정(`UpdateHistory.line` 400자 상세 우선 분류·`nextAction(Record)` 그 밖의 실패)** — 확인 실패 6번째·다운로드 실패 7번째 분류로 **`TLS`**가 들어와 칩 배지·`[기록 요약]`·`[진단 공유]` 건수에서 `그 밖의 실패`와 따로 셉니다. 확인 실패의 남은 `그 밖의 실패`(응답 형식·차단·4xx·미분류)에도 전용 다음 행동을 붙이고, 분류 필터를 고르면 `categoryNextAction`을 우선 적용합니다. 기록을 지운 직후 `[되돌리기]` 확인 창은 화면 재생성 뒤에도 유효성을 확인해 다시 뜨고 닫힘 훅이 기억을 지웁니다. `countsLine`을 더하고 모든 다운로드 집계가 미지 결과 코드를 같은 기준으로 건너뛰는 것을 무작위 대조로 고정했습니다. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로입니다.

### 1. TLS 전용 분류 칩·건수 분리 (v0.6.8 후보 3)

- **`UpdateHistory.FILTER_TLS = "tls"`** — 분류 키 6개(`403·5xx·timeout·offline·tls·other`), 라벨 `… · 오프라인 · TLS · 그 밖의 실패`. `failureCategory`가 `KIND_TLS`를 `tls`로 분류합니다(시간 초과가 TLS보다 먼저, `HTTP 503 / SSL`은 5xx 먼저). `isValidFilter`·`migrateStoredFilter`·`normalizeFilter`·`isCategoryFilter`가 `tls`를 받습니다.
- **`DownloadHistory.FILTER_TLS = "tls"`** — 분류 키 7개(`403·5xx·timeout·checksum·space·tls·other`), 라벨에 `TLS` 추가. `RESULT_SHA`·`RESULT_SPACE` 결과 코드가 먼저, `RESULT_FAILED`+TLS 상세는 `tls`.
- **칩·건수·요약** — `visibleCategoryFilters`·`categoryCountsLine`·`diagShareCheckLine`·`diagShareDownloadLine`·`summaryDialogBody`가 TLS를 따로 셉니다. `categoryNextAction("tls")=NEXT_TLS`, 바로가기 `확인 · TLS 1` / `다운로드 · TLS 1`. 짧은 `TLS` 라벨로 360dp·1.15× 두 칩씩 줄(확인 3줄·다운로드 4줄)이 296dp 안에 들어옵니다.

### 2. 확인 실패 그 밖의 실패 전용 다음 행동 (`NEXT_OTHER`·`categoryNextAction` 우선) — PadGuard v0.3.14·PadRemote v0.1.40 패리티

- **`UpdateHistory.NEXT_OTHER`** = `응답 형식·차단 같은 다른 원인 때문에 확인하지 못했어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주거나 릴리스 페이지에서 직접 받아 주세요.`
- **`nextAction(String)`** — 남은 비어 있지 않은 실패(`그 밖의 실패`)에 `NEXT_OTHER`, 빈 사유는 `""`. **`nextAction(Record)`** — 사유 없는 실패 기록에도 `NEXT_OTHER`(`inlineAction(Record)`과 일치).
- **`categoryNextAction("other")=NEXT_OTHER`·`("tls")=NEXT_TLS`** — 카드 callout은 분류 필터면 `categoryNextAction(histFilter)` 우선, 아니면 `inlineAction(newestFailure)`; 마지막 오류 fallback도 `inlineAction(err)`.

### 3. `[되돌리기]` 확인 창 화면 재생성 유지 (`undoDialogKind`·`canUndo`·`dialogDismissHook`) — PadGuard v0.3.14·PadCTS v1.3.24·PadRemote v0.1.40 패리티

- `MainActivity.undoDialogKind`(`"check"`/`"download"`/`""`)를 `onSaveInstanceState`(`"undoDialog"`)에 저장하고 `onCreate`에서 검증해 복원합니다. `showUndoClearCheckDialog`·`showUndoClearDownloadDialog`가 띄우기 직전 `dialogDismissHook = () -> undoDialogKind = ""`를 걸고 띄운 뒤 종류를 기록하며, `activateDialog`의 `OnDismissListener`가 훅을 한 번 실행합니다.
- `restoreUndoDialogAfterRecreate()`가 `render()`·`restoreOpenDialogs()` 뒤 `UpdateCenter.undoableCheckHistoryCount`·`undoableDownloadHistoryCount`(각 기록 잠금 안 `UpdateHistory.canUndo`·`DownloadHistory.canUndo` — 보관분·건수>0·저장 기록 비어 있음)를 확인해 다시 띄웁니다. 새 기록이 들어왔으면 띄우지 않습니다.

### 4. 모르는 다운로드 결과 코드 집계 일관성 점검 + `DownloadHistory.countsLine` — PadCTS v1.3.24·PadGuard v0.3.14 패리티

- **`DownloadHistory.countsLine(records)`** — `성공 1 · 취소 1 · 실패 1 · HTTP 5xx ×1, 체크섬 파일 손상 ×1`(사유 처음 본 순서 ×N). 미지 결과·null 건너뜀, 10건 창, 유효 기록 0건은 `""`.
- **일관성** — `validCount`·`failureCount`·`recordsSummary`·`countsLine`·`statsLine`·`newestFailure`·`newestFailureLabel`·`collapsible`·`visibleRecords`·`toggleA11y`·`trendLine`·`filterStateLine`·`categoryCountsLine`·`visibleCategoryFilters`·`filter`가 모두 `normalizeResult` 유효 결과만 10건 창에 넣습니다. 무작위 대조 300회 불일치 0건.

### 5. 발견·수정한 실제 버그

1. **확인 기록 줄 라벨이 120자 카드 오류만 보던 문제 (`UpdateHistory.line`)**: `rec.error`/`hasError()` → `classifySource(rec)`(400자 상세 우선) + 120자 초과 문구 `classLabelForLine`(HTTP 코드·오프라인·시간 초과 예산·TLS). 테스트: `v069Audit`.
2. **`nextAction(String)`·`nextAction(Record)`이 그 밖의 실패·사유 없는 실패에 `""`를 돌려주던 불일치**: `inlineAction`과 같은 `NEXT_OTHER`를 돌려주도록 통일. 테스트: `v069Audit`.
3. **`[되돌리기]` 확인 창이 화면 재생성에서 사라지던 문제**: `undoDialogKind` 저장·복원 + `canUndo`·`undoable*HistoryCount` + `restoreUndoDialogAfterRecreate` + 닫힘 훅. 테스트: `v069Audit`.
4. **TLS 실패가 `그 밖의 실패` 칩·건수에 섞이던 문제**: `FILTER_TLS` 분리. 테스트: `v069Audit`.
5. **모르는 다운로드 결과 코드 집계 점검**: `countsLine` 추가·무작위 대조 고정. 테스트: `v069Audit`.

### 6. 저장·검증

- JVM 테스트: 기존 3,531 유지 + `v069Audit` 회귀 — **3,547/3,547 PASS**.
- 매니페스트 `versionCode 69` / `versionName 0.6.9`, `AppUpdater.USER_AGENT` `PayCal/0.6.9`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 66절, 6개 언어 README v0.6.9, `docs/releases/v0.6.9.md`.
- 릴리스 자산 `PayCal-0.6.9.apk` 10,024,327 B = 10.02 MB · SHA-256 `6ceb4aa713912ad1d447a6b6e3cf057347bb820346e2e2eb975ed1bc036a5577` — GitHub Releases `Latest`, `/workspace/downloads/PayCal-0.6.9.apk`·`.sha256`, `sha256sum -c` OK. 서명 v3 전용·인증서 `ace365e5d0d614da5116e4d5369a2ee56321d5f61a275a6a19f7b79d67a06470`·권한 2개.

## v0.6.8 — 2026-12-30

`versionCode 68`. **확인·다운로드 기록 필터 prefs 기억(`update_history_filter`·`download_history_filter`·`migrateStoredFilter`) + 400자 실패 분류(`classifyText`·`classifySource`) + HTTP 5xx·TLS(`보안 연결 실패`) 상세 제목·다음 행동 통일 + 확인 기록 6건 이상 기본 5건 접힘 `[자세히 보기]` + 감사 수정** — 확인·다운로드 기록 필터를 ui prefs에 저장해 앱을 다시 열어도 선택한 칩이 유지되고, 시작 시 손상·미지·앞뒤 공백 값을 1회 정리·이전합니다(`migrateStoredFilter`). `[기록 비우기]`는 필터를 `전체`로 초기화하고 접힘 pref도 지웁니다. 실패 분류는 120자 카드 라벨이 아니라 저장 상세 상한 400자(`classifyText`)를 보고, 기록은 저장 상세 우선(`classifySource`)으로 분류해 120자 뒤의 `HTTP 503`·`timed out`·TLS 단서도 제 칩·전용 다음 행동·상세 제목을 받습니다. TLS 실패는 `보안 연결 실패` 분류(`KIND_TLS`)와 전용 다음 행동(`NEXT_TLS`)을 얻어 `확인 실패 상세 · 보안 연결 실패` / `다운로드 실패 상세 · 보안 연결 실패`로 통일되고 HTTP 5xx는 `HTTP 5xx` 분류 이름 제목을 씁니다. 확인 기록도 필터 결과 6건 이상이면 최신 5건만 접어 보여 주고 `[자세히 보기]`/`[접기]`로 최대 10건을 펼칩니다(`open.update_history`). 감사 수정 — 다운로드 기록을 비운 뒤에도 남던 `open.update_dl_history` 펼침 pref를 정리하고, 사라진 분류 필터의 `effectiveFilter` 복귀와 `[기록 요약]` 바로가기 선택도 prefs에 저장합니다. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로입니다.

### 1. 확인·다운로드 기록 필터 pref 저장·정리 (PadCTS v1.3.23 · PadFont v1.3.19 · PadGuard v0.3.12 · PadRemote v0.1.39 패리티)

- **`UpdateHistory.PREF_FILTER = "update_history_filter"` · `MAX_FILTER_CHARS = 16`** — `isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter(Object)`(정확한 키 유지, `" 5xx "`는 한 번만 이전, 미지·문자열 아님·길이 초과는 `""`), `normalizeFilter` 길이 상한.
- **`DownloadHistory.PREF_FILTER = "download_history_filter"` · `MAX_FILTER_CHARS = 16`** — 9키(`all·ok·fail·403·5xx·timeout·checksum·space·other`)에 같은 규칙.
- **`MainActivity.cleanUpdateFilterPrefs()`** — `onCreate`에서 `cleanOrphanAccordionPrefs()` 다음에 1회 실행. `state == null`이면 `SafePrefs`로 저장된 필터를 복원합니다. 칩 선택·`effectiveFilter` 복귀·`[기록 요약]` 바로가기가 `saveHistoryFilter`로 저장되고, `clearUpdateHistory`/`clearDownloadHistory`는 필터 `all` 저장 + `open.update_history`/`open.update_dl_history` 제거.

### 2. 400자 실패 분류 · HTTP 5xx/TLS 상세 제목·다음 행동 (PadFont v1.3.20 · PadGuard v0.3.13 · PadCTS v1.3.23 패리티)

- **`UpdateHistory.MAX_CLASSIFY_CHARS = 400` · `classifyText(rawError)` · `classifySource(Record)`** — `failureKind`·`httpStatus`·`inlineAction(String)`이 `classifyText`(400자)를 보고, `failureCategory(Record)`·`nextAction(Record)`·`inlineAction(Record)`·`detailTitle(Record)`·`checkFailureSummary(Record)`이 저장 상세 우선 `classifySource`를 씁니다. 카드 라벨 `sanitizeError`는 120자 그대로.
- **TLS (`KIND_TLS = 4`, `NEXT_TLS`, `failureLabel` → `보안 연결 실패`)** — 다음 행동 `보안 연결(TLS)을 확인하지 못했어요. Wi-Fi나 모바일 네트워크를 바꿔 다시 확인해 주세요.`, 확인 실패 제목 `확인 실패 상세 · 보안 연결 실패`(5xx는 `확인 실패 상세 · HTTP 5xx`).
- **`DownloadHistory` TLS** — `NEXT_TLS`(`…[다시 받기]를 눌러 주세요.`), `detailTitle` 5xx는 `다운로드 실패 상세 · HTTP 5xx`·TLS는 `다운로드 실패 상세 · 보안 연결 실패`, `resultDetail`·`failureShortLabel`·`failureLabel` → `보안 연결 실패`.

### 3. 확인 기록 6건 이상 기본 5건 접힘 + `[자세히 보기]` (SmoothOS v0.6.2 패리티)

- **`UpdateHistory.COLLAPSED_VISIBLE_RECORDS = 5` · `MIN_COLLAPSE_RECORDS = 6` · `toggleA11y`** — `collapsible(shown)`은 6건 이상일 때만 참, `visibleRecords(shown, expanded)`는 접힘 5건·펼침 최대 10건. `buildUpdateCard`가 `histCollapsible`·`open.update_history`·`toggleA11y`로 그립니다.

### 4. 발견·수정한 실제 버그

1. **다운로드 기록을 비운 뒤에도 `open.update_dl_history` 펼침 pref가 남던 문제** (`MainActivity.clearDownloadHistory`·`buildUpdateCard`): 빈 기록에서는 다운로드 블록이 건너뛰어져 pref 정리 코드가 실행되지 않았습니다 → `clearDownloadHistory`에서 pref 제거 + 필터 `all` 저장, `buildUpdateCard`에서 `dlHistory.isEmpty()`면 `open.update_dl_history` 제거(`dlOpenKeyOuter`). 테스트: `v068Audit`.
2. **120자 카드 라벨만 보고 실패를 분류하던 문제** (`UpdateHistory.failureKind`·`httpStatus`·`failureCategory(Record)`·`nextAction(Record)`·`inlineAction`·`detailTitle`·`checkFailureSummary`): 150자 뒤 `HTTP 503`·140자 뒤 `timed out`·130자 뒤 TLS 단서가 `그 밖의 실패`로 떨어지던 것을 `classifyText`·`classifySource`로 고쳤습니다. 테스트: `v068Audit` 실동작.
3. **TLS 실패가 분류·제목·다음 행동 없이 `그 밖의 실패`로 떨어지던 문제** (`UpdateHistory`, `DownloadHistory`): `KIND_TLS`·`보안 연결 실패`·`NEXT_TLS`·전용 상세 제목으로 통일. 테스트: `v068Audit`.
4. **새 필터 저장 경로 누락 점검**: 칩 선택·`effectiveFilter` 복귀·`[기록 요약]` 바로가기·`[기록 비우기]`가 모두 같은 prefs 키에 쓰도록 정리. 테스트: `v068Audit` 소스 계약.

### 5. 저장·검증

- JVM 테스트: 기존 3,514 유지 + `v068Audit` 회귀 — **3,531/3,531 PASS**.
- 매니페스트 `versionCode 68` / `versionName 0.6.8`, `AppUpdater.USER_AGENT` `PayCal/0.6.8`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 65절, 6개 언어 README v0.6.8, `docs/releases/v0.6.8.md`.
- 릴리스 자산 `PayCal-0.6.8.apk` 10,020,231 B = 10.02 MB · SHA-256 `6476cf00f4f43e3d756023d79810cb4e8af62952ee8de3c81a41206d49ae136f` — GitHub Releases `Latest`, `/workspace/downloads/PayCal-0.6.8.apk`·`.sha256`, `sha256sum -c` OK. 서명 v3 전용·인증서 `ace365e5d0d614da5116e4d5369a2ee56321d5f61a275a6a19f7b79d67a06470`·권한 2개.

## v0.6.7 — 2026-12-30

`versionCode 67`. **다운로드 실패 줄 `HTTP 5xx` 라벨 통일·최근 실패만 `[다시 받기]` + 확인 기록 실패 분류별 다음 행동 정리 + `[기록 요약]` 필터 상태 줄·분류 건수 필터 바로가기 + 다운로드 기록 5건 기본 접힘 `[자세히 보기]` + 설치 직전 호환성 검사 `InstallArchiveCache`·`InstallCheck` + 심층 감사 수정** — 다운로드 기록의 HTTP 5xx 실패 줄이 원시 코드(`HTTP 503`) 대신 `HTTP 5xx`로 통일되고, `[다시 받기]`는 가장 최근 실패 기록의 상세에만 붙습니다(지난 실패 상세는 읽기 전용 `[복사]`·`[닫기]`, 취소 기록은 그대로). 확인 기록은 분류별 다음 행동(`categoryNextAction` — 403·5xx·시간 초과·오프라인·그 밖의 실패)이 모두 안내되고, **[기록 요약]** 본문에 선택된 필터 상태 줄(`필터 선택: HTTP 5xx 1`)과 실패 분류 건수에서 카드 필터로 바로 넘어가는 바로가기 버튼(최대 2개, `확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1`)이 붙습니다. 다운로드 기록이 6건 이상이면 필터 결과 기준 최신 5건만 접어 보여 주고 **`[자세히 보기]`/`[접기]`** 로 최대 10건을 펼칩니다(`open.update_dl_history`). 설치 직전 호환성 검사는 카드가 이미 읽은 한 번의 아카이브 읽기를 `InstallArchiveCache`로 공유해 패키지 불일치·다운그레이드·서명 불일치를 설치 화면 전에 설명합니다(`InstallCheck`). 감사 수정 — `[진단 공유]`가 사라진 분류 필터를 `effectiveFilter`로 넘기고, 모르는 결과 코드를 통계·접힘·최신 실패 창에서 빼며, 버튼 6개 이상 다이얼로그가 짧은 가로 화면에서 하단 버튼을 자르지 않도록 `DialogLayout.boxCapPx`를 더했습니다. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로입니다.

### 1. 다운로드 실패 줄 `HTTP 5xx` 라벨 통일 · 최근 실패만 `[다시 받기]` (v0.6.6 후보 3 · NextStop v0.1.38 패리티)

- **`DownloadHistory.failureShortLabel(detail)`** — HTTP 500~599(`HTTP 500 / timed out` 포함)면 `HTTP 5xx`(예전에는 `HTTP 503` 원문). `HTTP 404`·`myhttp 500`은 그대로, `API 다이제스트 불일치`·`체크섬 파일 손상` 라벨은 먼저 유지. `line()`이 이 라벨을 써서 실패 줄이 `실패 · 시각 · HTTP 5xx`가 됩니다.
- **`DownloadHistory.newestFailure(records)`·`isNewestFailure(rec, records)`·`isFailure(rec)`** — 최근 10건 창의 가장 최근 실패(성공·취소·모르는 결과 제외)만 `[다시 받기]` 대상입니다. 결과·시각·소요 ms·파일·사유·SHA 앞부분이 모두 같아야 같은 기록으로 봅니다(같은 ms의 다른 체크섬 실패 구분).
- **`MainActivity.showDownloadDetail`** — 실패 기록은 `isNewestFailure`일 때만 `[복사]·[닫기]·[다시 받기]` 3버튼 열, 지난 실패는 `[복사]·[닫기]` 읽기 전용. 취소 기록은 사용자가 직접 멈춘 것이라 그대로 `[다시 받기]`를 둡니다.

### 2. 확인 기록 실패 분류별 다음 행동 정리 · `[기록 요약]` 필터 상태 줄·분류 바로가기 (v0.6.6 후보 2)

- **`UpdateHistory.categoryNextAction(category)`** — `403`→`NEXT_HTTP_403`, `5xx`→`NEXT_HTTP_5XX`, `timeout`→`NEXT_TIMEOUT`, `offline`→`NEXT_OFFLINE`, `other`→`NEXT_OTHER`. 모르는 키·기본 필터는 빈 문자열.
- **`MainActivity.buildUpdateCard`** — 확인 기록의 `다음 행동` callout이 분류 필터면 `categoryNextAction(histFilter)`, 아니면 `inlineAction(newestFailure)`를 씁니다. 모든 실패 분류에 안내가 있고(그 밖의 실패 → `NEXT_OTHER`), 마지막 오류 fallback도 `inlineAction(err)`.
- **`UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, downloadFilter)` 4인자** — 확인·다운로드 블록의 성공률 추세 아래에 `필터 선택: …` 줄을 더합니다(2인자는 기존 그대로). **`DownloadHistory.filterStateLine(filter, records)`** — `필터 선택: 전체 3`·`필터 선택: HTTP 5xx 1`, 기록이 없으면 빈 문자열.
- **`UpdateHistory.filterShortcutLabel`·`DownloadHistory.filterShortcutLabel`** — `확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1`. `showUpdateSummaryDialog`가 `effectiveFilter`로 필터 상태를 넘기고, 1건 이상 있는 실패 분류의 바로가기 버튼을 최대 2개(버튼 합계 6개를 넘지 않게) 붙입니다. 누르면 그 필터를 켜고 기록 영역을 펼쳐(`open.update_records`) 카드에서 걸러진 기록을 바로 보여 줍니다.

### 3. 패리티 — 설치 직전 호환성 검사 `InstallArchiveCache`·`InstallCheck` (PadFont v1.3.19 · PadCTS v1.3.22)

- **`AppUpdater.InstallArchive`·`InstallArchiveCache`** — 대기 APK 아카이브의 패키지명·서명 이력 지문(정규형)·버전 코드를 `SignerCache.cacheKey`(경로·크기·수정 시각)로 기억합니다(`matches`/`value`/`store`/`clear`, `hits`/`misses`). 링크·디렉터리·특수 파일·0바이트·null 값은 거부하고 기억한 값을 지웁니다.
- **`UpdateCenter.readPendingArchive`** — `PackageManager.getPackageArchiveInfo(GET_SIGNING_CERTIFICATES)` 한 번의 결과로 서명 캐시·메타 캐시·설치 캐시(`pendingInstallCache`)를 함께 채웁니다. **`pendingInstallArchive(c, fileName)`** 은 캐시 적중이면 아카이브를 다시 읽지 않습니다. `installedSignerFingerprints(c)`(프로세스 캐시). 세 캐시는 `PENDING_CLEAR`·SHA 불일치 삭제·`[파일 지우기]`·다운로드 성공·링크 거부 등 7곳에서 함께 비웁니다.
- **`InstallCheck`**(순수 Java) — `normalizeFingerprints`·`sameSigners`·`signersCoverInstalled`(v3 키 회전 계보 허용)·`isDowngrade`·`check`(패키지 불일치 · 서명 불일치 · 다운그레이드 · 확인 불가 값은 막지 않음)·`messageText`·`statusText`·`titleText`.
- **`MainActivity.launchPendingInstall`** — 기존 서명 불일치 확인 뒤 `installCompatibility(pending)`가 아니면 카드 상태 줄(`InstallCheck.statusText`)과 `업데이트를 설치할 수 없어요` 다이얼로그로 이유를 설명하고 설치 화면을 열지 않습니다. `[그래도 설치 시도]`(강제) 경로는 그대로입니다.

### 4. 패리티 — 다운로드 기록 5건 기본 접힘 + `[자세히 보기]` (PadCTS v1.3.22)

- **`DownloadHistory.COLLAPSED_VISIBLE_RECORDS = 5`·`MIN_COLLAPSE_RECORDS = 6`·`PREF_KEY = "update_dl_history"`**, `collapsible(shown)`·`visibleRecords(shown, expanded)`·`toggleLabel(expanded)`(`자세히 보기`/`접기`)·`toggleA11y(shown, expanded)`(`다운로드 기록 10건 자세히 보기`).
- **`MainActivity.buildUpdateCard`** — 필터 결과가 6건 이상이면 접힌 상태로 최신 5건만 그리고 `[자세히 보기]`/`[접기]` 토글을 둡니다. 펼침 상태는 ui prefs `open.update_dl_history`(AccordionPrefs 허용 목록에 `update_dl_history` 추가)에 기억하고, 접을 수 없게 되면 pref를 지웁니다.

### 5. 발견·수정한 실제 버그

1. **`[진단 공유]` 머리말이 사라진 분류 필터를 그대로 적던 문제** (`MainActivity.shareUpdateDiagnostics`): 카드는 `effectiveFilter`로 전체로 돌아갔는데 공유는 저장된 필터를 정규화만 해 넘겨 `필터 선택: HTTP 403 0`이 나갔습니다 → `effectiveFilter(updateHistoryFilter, shareHist)`. 테스트: `v067Audit` 소스 계약.
2. **모르는 결과 코드를 통계·접힘·최신 실패 창이 세던 문제** (`DownloadHistory.validCount`·`statsLine`·`newestFailureLabel`, `UpdateHistory.recordsSummary`): `normalizeResult`가 빈 문자열인 기록을 filter·failureCount는 건너뛰는데 나머지는 세어 성공률·저장 건수·`실패 없음`·최신 실패 라벨(10건 창)이 어긋났습니다 → 같은 기준으로 건너뜀. 테스트: `v067Audit` 실동작(validCount 2 · statsLine · 10건 창 newestFailureLabel).
3. **버튼 6개 이상 다이얼로그가 85% 예산에서 하단 버튼을 자르던 문제** (`FormDialogBox.onMeasure`): 고정 영역 + 최소 스크롤(72dp)이 85% 예산을 넘으면 상자를 예산에서 잘라 마지막 버튼이 화면 밖으로 밀렸습니다 → `DialogLayout.boxCapPx`로 그때만 고정 영역 + 스크롤 상한까지 늘림(NextStop v0.1.39 패리티). 테스트: `v067Audit` `boxCapPx(459,400,72)=472`.
4. **`UpdateHistory.filterStateLine`의 유효 기록 수가 10건 창을 보지 않던 문제** → `validCheckCount` 사용(창 정합). 테스트: `v067Audit`.
- 회전·테마 재구성 점검(SmoothOS v0.6.1 감사 유형): PayCal은 `render()`가 `frame.removeAllViews()`로 페이지를 매번 새로 만들어 렌더 서명 캐시가 없고(`dlRowsKey`류 0건), `render()` 시작에서 `updateBusyView`·`updateBarView`·`updateAnnounceBucket`을 초기화하며, 새 다운로드 접힘 상태는 화면 캐시가 아니라 ui prefs로 기억합니다.

### 6. 저장·검증

- JVM 테스트: 기존 3,493 유지 + `v067Audit` 회귀 — **3,514/3,514 PASS**.
- 매니페스트 `versionCode 67` / `versionName 0.6.7`, `AppUpdater.USER_AGENT` `PayCal/0.6.7`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 64절, 6개 언어 README v0.6.7, `docs/releases/v0.6.7.md`.
- 릴리스 자산 `PayCal-0.6.7.apk` 10,020,231 B = 10.02 MB · SHA-256 `eb07e7756c55de796b30f5a81fa2120f65dfffa40b3023d6793d0ef848256c11` — GitHub Releases `Latest` (릴리스 id `503480309`, 자산 id apk `969680877` · sha256 `969681000`), `/workspace/downloads/PayCal-0.6.7.apk`·`.sha256`, `sha256sum -c` OK. 커밋 `5e483aa2628b9ad4268c6853dd01feef7bdcabd3` · annotated tag `v0.6.7` 객체 `c38bd4d5b8f4afc55c1cf15cc4f714fb8d451567`.

## v0.6.6 — 2026-12-30

`versionCode 66`. **HTTP 5xx 전용 라벨·다음 행동 + 확인 기록 실패 분류 필터 칩 + 지운 기록 1회 되돌리기 + 최근 4초 창 남은 시간(`EtaWindow`) + 대기 APK 메타 캐시(`PendingMetaCache`)·아카이브 1회 읽기 공유 + 요약 다이얼로그 스크롤 상한 + 10건 창 정합 감사** — 다운로드·확인의 HTTP 5xx 실패가 `실패 · HTTP 5xx` 라벨과 `NEXT_HTTP_5XX`(잠시 뒤 다시 받기·다시 확인) 문구로 나뉘고, 확인 기록에도 **HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패** 실패 분류 필터 칩(건수 배지·`effectiveFilter`)이 생기며 **[진단 공유]** 머리말·**[기록 요약]**에 확인 기록의 실패 분류별 건수 한 줄이 붙습니다. 기록을 지우면 **한 번만 [되돌리기]**로 그대로 복원하고, 업데이트 다운로드 남은 시간은 최근 4초 구간 평균(`EtaWindow`, 멈춤 시간 반영·재시도 시 창/시계 리셋)으로 계산합니다. 대기 APK의 매니페스트 메타는 경로·크기·수정 시각 키 캐시(`PendingMetaCache`)로 기억하며 서명 캐시(`SignerCache`)와 `getPackageArchiveInfo` 한 번 읽기를 공유합니다. **[기록 요약]** 다이얼로그는 버튼 5개 이상 세로 열에서도 본문 최대 높이 제한 + 스크롤로 버튼을 밀어내지 않으며(스크롤 영역 여백도 높이 예산에 포함), 0건 분류 고아 칩·10건 창 밖 통계를 정리했습니다. 새 권한 0개(권한 2개 유지)·단색 배경·v3 전용 서명 그대로입니다.

### 1. HTTP 5xx 전용 라벨·다음 행동 (v0.6.5 후보 1)

- **`UpdateHistory.NEXT_HTTP_5XX`·`isHttp5xx`** — `HTTP 500~599`(HTTP 403 아니고 `HTTP 500 / timed out`처럼 첫 원인이 HTTP인 경우 포함)는 `HTTP 5xx` 라벨(`failureLabel`·`detailTitle`)과 `NEXT_HTTP_5XX` 다음 행동(`nextAction`·`inlineAction`)을 씁니다. `myhttp 500 / timed out`처럼 단어 경계 밖이면 시간 초과 그대로입니다.
- **`DownloadHistory.resultDetail`·`nextAction`·`detailTitle`·`NEXT_HTTP_5XX`** — `실패 · HTTP 5xx` / `다운로드 실패 상세 · HTTP 5xx` / `서버가 잠시 응답하지 않았어요(HTTP 5xx). 잠시 뒤 [다시 받기]를 눌러 주세요.`(그 밖의 실패 `NEXT_OTHER`와 분리). `failureLabel(rec)`·`newestFailureLabel`도 `HTTP 5xx`를 돌려줍니다. 테스트: `v066Audit`.

### 2. 확인 기록 실패 분류 필터 칩 · [진단 공유]·[기록 요약] 건수 (v0.6.5 후보 2)

- **`UpdateHistory`** — `FILTER_HTTP_403="403"`·`FILTER_HTTP_5XX="5xx"`·`FILTER_TIMEOUT="timeout"`·`FILTER_OFFLINE="offline"`·`FILTER_OTHER="other"`, 라벨 `HTTP 403 · HTTP 5xx · 시간 초과 · 오프라인 · 그 밖의 실패`, `categoryFilterCount()` 5·`categoryFilterKeyAt`·`isCategoryFilter`·`failureCategory(rawError/rec)`·`categoryLabel`·`categoryCountsLine`·`diagShareCheckLine`·`visibleCategoryFilters`·`effectiveFilter`. `normalizeFilter`·`filterLabel`·`filter`가 분류 키를 처리합니다(기본 3필터 `filterCount()==3` 유지).
- **[진단 공유] 머리말** — `diagShareCheckLine(records)` = `확인 실패 분류: HTTP 403 0 · HTTP 5xx 1 · 시간 초과 0 · 오프라인 0 · 그 밖의 실패 0`(기록 없으면 빈 문자열, 실패 없으면 `확인 실패 없음`)이 첫 줄 아래 한 줄로 붙고, 다운로드 줄은 그 아래 셋째 줄입니다.
- **[기록 요약]** — 실패가 있는 쪽에만 `확인 실패 분류 · …` / `다운로드 실패 분류 · …` 줄을 더합니다.
- **`MainActivity.buildUpdateCard`** — 확인 기록 기본 3칩 아래에 실패가 있을 때만 두 칩씩 분류 칩을 그리고 `effectiveFilter(updateHistoryFilter, checkHistory)`를 씁니다. 테스트: `v066Audit`·`v066Auth`.

### 3. 지운 기록 1회 되돌리기 (v0.6.5 후보 3)

- **`UpdateCenter.clearCheckHistory`·`clearDownloadHistory`** — 지우기 전 원문과 건수를 메모리(`lastClearedCheckRaw`/`lastClearedDownloadRaw`)에 한 번만 보관하고, `undoClearCheckHistory`·`undoClearDownloadHistory`가 그사이 새 기록이 없으면 그대로 다시 씁니다(한 번 쓰면 보관 지움). `clearedCheckHistoryCount`·`clearedDownloadHistoryCount`.
- **`UpdateHistory.CLEAR_UNDO_TITLE`·`clearUndoBody(count)`·`undoDoneToast(count)`**, **`DownloadHistory.CLEAR_UNDO_TITLE`·`clearUndoBody(count)`·`undoDoneToast(count)`** — 지운 직후 `showGlassDialog(제목, 본문, "되돌리기", "닫기", undo*)` 확인 창(`confirmClear*`의 건수 확인 창 뒤에 한 번 더).

### 4. 패리티 — 최근 4초 창 남은 시간 `EtaWindow` (PadFont v1.3.18 · PadCTS v1.3.21)

- **`UpdateProgress.ETA_WINDOW_MS=4_000L`·`ETA_WINDOW_MAX_SAMPLES=32`·`EtaWindow`** — `reset`·`add(done, elapsedMs)`(단조·중복 무시, 최대 32표본)·`size`·`etaSeconds(total[, nowElapsedMs])`·`etaText(total[, nowElapsedMs])`. 최소 1초 구간, 구간 동안 받은 양 0(멈춤)·1시간 초과·완료·전체 크기 모름은 -1(생략), `nowElapsedMs`로 멈춤 시간이 남은 시간을 늘립니다.
- **`UpdateProgress.progressLine(…, EtaWindow, nowElapsedMs)`** 7인자 오버로드(기존 6인자 유지) — `… · 남은 시간 약 N초`, 완료(100%)·0바이트·미상 총량은 붙이지 않습니다.
- **`UpdateCenter.downloadEtaWindow`** — `resetDownloadProgress`·받은 양 0 재시작·`noteDownloadRetry`에서 창과 시계(`downloadStartedNanos`)를 함께 비우고, `noteDownloadProgress`가 진행 이벤트마다 `(done, elapsed)` 표본을 넣습니다. `downloadProgressText`가 이번 시도 현재 경과 시간을 넘깁니다.

### 5. 패리티 — 대기 APK 메타 캐시 `PendingMetaCache` · 아카이브 1회 읽기 공유 (PadFont v1.3.18 · PadCTS v1.3.21)

- **`AppUpdater.PendingMeta`·`PendingMetaCache`** — 경로·크기·수정 시각 키(`SignerCache.cacheKey`), `get`/`put`/`clear`, `hits`/`misses`, 음수 정제·버전 이름 trim, 링크·특수 파일 거부.
- **`UpdateCenter.pendingMeta`·`pendingSignerInfo`·`readPendingArchive`·`PendingArchive`** — `getPackageArchiveInfo(GET_SIGNING_CERTIFICATES)` 한 번으로 서명 지문·일치 상태·매니페스트 메타를 함께 읽어 두 캐시를 채웁니다(카드 한 번 그리기에 아카이브 3회 → 1회). `PENDING_CLEAR`·손상 SHA 삭제·`deletePendingApk`·다운로드 성공에서 `pendingSignerCache`와 함께 비웁니다.

### 6. 요약 다이얼로그 스크롤 상한 · 10건 창 정합 (교차 패치·감사)

- **`FormDialogBox`** — 높이 예산에서 스크롤 영역(`CappedScrollView`) 자신의 위아래 여백도 스크롤 밖 고정 높이로 셉니다(PadCTS v1.3.21 감사 패리티). 버튼 5개 이상 세로 열의 **[기록 요약]** 다이얼로그도 `FormDialogBox`+`CappedScrollView`가 본문 최대 높이를 제한하고 스크롤합니다.
- **`DownloadHistory.visibleCategoryFilters(records, selected)`** — 0건인 선택 분류를 억지로 칩에 넣지 않습니다(0건 분류는 숨김·고아 칩 없음). 사라진 분류는 `effectiveFilter`가 이미 `전체`로 되돌립니다.
- **10건 창 정합** — `UpdateHistory.filter`·`countFilter`·`failureCount`·`newestFailure`가 모두 최근 `MAX_RECORDS`(10)건만 봅니다(칩 건수·통계·요약이 같은 창). `DownloadHistory.visibleCategoryFilters`·`categoryCountsLine`도 10건 창 기준 그대로.

### 7. 발견·수정한 실제 버그

1. **대기 APK 카드 한 번 그리기에 `getPackageArchiveInfo` 3회** (`UpdateCenter.pendingSignerInfo`·`pendingMeta`·`readArchiveSignerFingerprint`/`compareSignerState`/`archiveSignerDigests`): 지문용 1회 + 서명 비교용 1회 + 메타용 1회를 매 렌더마다 읽었습니다 → `readPendingArchive` 한 번으로 합치고 `PendingMetaCache`로 재사용. 테스트: `v066Audit` 소스 계약·`PendingMetaCache` 실동작.
2. **재시도 시작 때 남은 시간 창을 비우지 않던 문제** (`UpdateCenter.noteDownloadRetry`): 재시도 번호만 되돌리고 ETA 시계·창을 그대로 둬 이전 시도의 표본이 섞였습니다 → `downloadStartedNanos` 재설정 + `downloadEtaWindow.reset()`. 테스트: `v066Audit`.
3. **`visibleCategoryFilters`가 0건 선택 분류를 칩으로 남기던 문제** (`DownloadHistory.visibleCategoryFilters`): 선택 분류의 기록이 0건이어도(오래된 선택 상태) 0건 배지 칩이 그려졌습니다 → 1건 이상 분류만. 테스트: `v066Audit`.
4. **`UpdateHistory.filter`·`countFilter`·`failureCount`·`newestFailure`가 10건 창 밖 기록까지 세던 문제**: `summaryLine`·`historySummary`는 10건 창인데 칩 건수·실패 수는 목록 전체를 셌습니다 → `MAX_RECORDS` 창 제한. 테스트: `v066Audit`.
5. **다이얼로그 높이 예산이 스크롤 영역 여백을 빼고 계산하던 문제** (`FormDialogBox.onMeasure`): `cappedScroll(content, 10)`의 위 여백이 chrome에 안 들어가 상자가 85%를 최대 10dp 넘칠 수 있었습니다 → 스크롤 영역 `topMargin+bottomMargin` 합산. 테스트: `v066Audit`.

### 8. 저장·검증

- JVM 테스트: 기존 3,460 유지 + `v066Audit` 회귀 — **3,493/3,493 PASS**.
- 릴리스 자산 `PayCal-0.6.6.apk` 10,016,135 B = 10.02 MB · SHA-256 `188ef7895a9bd48ac6c192f97256e78d52827e39b88666d95c9c6869fbd4239d` — GitHub Releases `Latest` (릴리스 id `503435110`, 자산 id apk `969456121` · sha256 `969456240`), `/workspace/downloads/PayCal-0.6.6.apk`·`.sha256`, `sha256sum -c` OK. 커밋 `542c8e8f0dc35a36fbb2ea18617e554fb4176ffe` · annotated tag `v0.6.6` 객체 `8aca62a4e71618d511248c92f1961ba1adca2fb5`.
- 라이브 `AppUpdater` 확인(789 ms, 2026-12-30 실제 GitHub 응답): `fetchLatest()` ok·tag `v0.6.6`·`isNewer("0.6.5")=true`·`isNewer("0.6.6")=false`, 실제 GitHub 302 `Location` 943자(서명 쿼리 819자, `release-assets.githubusercontent.com`)·`isAllowedDownloadUrl(location)=true`·`downloadVerified` 10,016,135 B · 381 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회, `EtaWindow`·`PendingMetaCache`·확인 분류 칩·되돌리기·10건 창 실측.

## v0.6.5 — 2026-12-30

`versionCode 65`. **다운로드·확인 기록 한도 확대(최근 3건 → 10건) + 기록 지우기 확인 창 + [진단 공유] 머리말 실패 분류·성공률 추세 + HTTP 5xx·그 밖의 실패 필터 칩 + `effectiveFilter` + 심층 감사 수정** — 다운로드·확인 기록을 최근 **10건**까지 남기고 성공률 추세를 최근 10건 기준(`성공률 추세 · 이전 9건 100% → 최신 1건 0% (하락)`)으로 보여 줍니다. `[기록 요약]`의 `[확인 기록 지우기]`·`[다운로드 기록 지우기]`와 카드의 기록 지우기 버튼은 **건수 확인 창**을 한 번 더 띄우고, `[진단 공유]` 머리말 둘째 줄에 다운로드 실패 분류별 건수(HTTP 403·HTTP 5xx·시간 초과·체크섬·저장 공간·그 밖의 실패)와 성공률 추세 한 줄이 붙습니다. 다운로드 기록에 **HTTP 5xx**·**그 밖의 실패** 필터 칩이 생겨 모든 실패가 정확히 한 칩에 들고(0건 분류는 숨김), `effectiveFilter`가 성공 칩(0건)·기록 0건일 때의 복원 필터는 유지하며 사라진 실패 분류만 `전체`로 되돌립니다. 새 권한 0개(권한 2개)·단색 배경·v3 전용 서명 그대로입니다.

### 1. 기록 한도 확대(최근 3건 → 10건) · 성공률 추세 10건 기준 · 저장 JSON 상한

- **`UpdateHistory`·`DownloadHistory`** — `MAX_RECORDS` 3 → **10**, `MAX_RAW_CHARS` 4,096 → **16,384**, `UpdateHistory.MAX_REPORT_CHARS` 2,000 → **4,096**. `MIN_COMPRESS_RECORDS` 3 유지.
- **기존 3건 데이터 호환** — v0.6.4까지의 3건 JSON이 그대로 3건으로 읽히고 새 기록으로 4건까지 이어집니다. `statsLine`·`trendLine`·`summaryLine`·`checkTrendLine`·`historySummary`·`summaryDialogBody`가 최근 10건 기준으로 계산합니다.
- **`UpdateHistory.append` 상한 가드** — JSON이 `MAX_RAW_CHARS`를 넘으면 오래된 기록부터 떨어뜨립니다(`DownloadHistory.append` 패리티). 테스트: `v065Audit`.

### 2. [기록 요약]·카드 기록 지우기 확인 창

- **`UpdateHistory.CLEAR_CONFIRM_TITLE`/`clearConfirmBody(count)`**, **`DownloadHistory.CLEAR_CONFIRM_TITLE`/`clearConfirmBody(count)`** — `확인 기록을 지울까요?` / `업데이트 확인 기록 10건을 지울까요?\n\n마지막 확인 결과·받아 둔 업데이트는 그대로 남습니다.` · `다운로드 기록을 지울까요?` / `다운로드 기록 7건을 지울까요?\n\n받아 둔 업데이트 파일·확인 기록은 그대로 남습니다.`(0건 이하면 빈 문자열).
- **`MainActivity.confirmClearUpdateHistory`·`confirmClearDownloadHistory`** — 건수 확인 뒤 `showGlassDialog(제목, 본문, "지우기", "취소", clear*, null, false)`. [기록 요약] 바로가기와 카드 [기록 지우기]·[다운로드 기록 지우기]가 모두 확인 창을 거칩니다. 테스트: `v065Audit`.

### 3. [진단 공유] 머리말 분류별 실패 건수·성공률 추세

- **`DownloadHistory.categoryCountsLine(records)`** — `HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 체크섬 1 · 저장 공간 1 · 그 밖의 실패 1` · 실패 없으면 `실패 없음` · 기록 없으면 `""`.
- **`UpdateHistory.diagShareDownloadLine(downloads)`** — `다운로드 실패 분류: … · 성공률 추세 · 이전 7건 0% → 최신 1건 100% (상승)` 한 줄(2건 미만은 추세 생략).
- **`UpdateHistory.diagShareBody(version, report, filter, records, downloads)`** 5인자 오버로드(4인자는 다운로드 없음과 같음) — 머리말 첫 줄 아래 둘째 줄로 붙입니다. `shareUpdateDiagnostics`가 `UpdateCenter.downloadHistory(this)`를 넘깁니다.

### 4. 패리티 — HTTP 5xx·그 밖의 실패 분류 · `effectiveFilter`

- **`DownloadHistory.FILTER_HTTP_5XX="5xx"`·`FILTER_OTHER="other"`** — 분류 칩 6개(`HTTP 403 · HTTP 5xx · 시간 초과 · 체크섬 · 저장 공간 · 그 밖의 실패`), `categoryFilterCount()` 6. `failureCategory`가 HTTP 500~599를 `5xx`, 나머지 실패를 `other`로 보내 **모든 실패가 정확히 한 칩에 속합니다**(성공·취소만 `""`).
- **`visibleCategoryFilters(records, selected)`** — 실패가 있을 때만 1건 이상 있는 분류를 두 칩씩 그립니다(0건 분류 숨김·고른 분류 유지).
- **`effectiveFilter(saved, records)`** — 전체·성공·실패 기본 칩(성공 0건 포함)과 기록 0건일 때의 복원 필터 유지, 사라진 실패 분류만 `전체`로 복귀. `buildUpdateCard`가 `dlFilter`로 쓰고 사라진 분류면 `downloadHistoryFilter`를 `전체`로 되돌립니다. 테스트: `v065Audit`.

### 5. 발견·수정한 실제 버그

1. **`UpdateCenter.clearCheckHistory`·`startCheck` 3곳** — 진행 중 확인 워커의 기록 append(읽기-수정-쓰기)와 [기록 지우기]가 잠금 없이 경합해 지운 확인 기록이 되살아날 수 있음 → `CHECK_HISTORY_LOCK`으로 clear와 실패·성공·예외 실패 기록 쓰기 3곳을 직렬화(`DOWNLOAD_HISTORY_LOCK` 패리티). 테스트: `v065Audit`.
2. **`UpdateHistory.append`** — 10건 최악 크기(따옴표·역슬래시 120자 + 400자 × 10 ≈ 11 KB)가 기존 `MAX_RAW_CHARS` 4,096을 넘으면 `parse()`가 전체를 거부 → `MAX_RAW_CHARS` 16,384 + 넘치면 오래된 기록부터 떨어뜨리는 가드. 테스트: `v065Audit`.

### 6. 저장·검증

- JVM 테스트: 기존 3,438 + `v065Audit` 회귀 — **3,460/3,460 PASS**.
- 릴리스 자산 `PayCal-0.6.5.apk` 10,012,039 B = 10.01 MB · SHA-256 `0b1659aac8d388bfb81e75526eed934bbc493d8040fe97b36dc92f3c5d8d809e` — GitHub Releases `Latest` (릴리스 id `503382551`, 자산 id apk `969181874` · sha256 `969181949`), `/workspace/downloads/PayCal-0.6.5.apk`·`.sha256`, `sha256sum -c` OK. 커밋 `05d28eee248f2a47ea2394fbd2d8c7389df63e2a` · annotated tag `v0.6.5` 객체 `3b6f3aef4240edd96f24b9eb1e773304bd81d565`.
- 라이브 `AppUpdater` 확인(696 ms, 2026-12-30 실제 GitHub 응답): `fetchLatest()` ok·tag `v0.6.5`·`isNewer("0.6.4")=true`·`isNewer("0.6.5")=false`, 실제 GitHub 302 `Location` 945자(서명 쿼리 821자, `release-assets.githubusercontent.com`)·`isAllowedDownloadUrl(location)=true`·`downloadVerified` 10,012,039 B · 577 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회, 10건 추세·분류 6개(HTTP 5xx·그 밖의 실패 포함)·`effectiveFilter`·5인자 진단 공유 머리말·확인 창 문구 실측.

## v0.6.4 — 2026-12-30

`versionCode 64`. **다운로드 기록 실패 분류별 필터 칩 + 대기 APK 서명 키 캐시 + [기록 요약] 지우기 바로가기·성공률 추세 + 보관 근무지 선택 감사** — 다운로드 기록에 HTTP 403·시간 초과·체크섬·저장 공간 실패 분류별 건수 배지 필터 칩(실패가 있을 때만 두 줄)이 생기고, `[기록 요약]` 다이얼로그가 현재 기록 한도(최근 3건) 안의 `성공률 추세 · 이전 2건 50% → 최신 1건 100% (상승)`과 `[확인 기록 지우기]`·`[다운로드 기록 지우기]` 바로가기를 제공합니다. 대기 APK 서명 키 지문·일치 상태는 경로·크기·수정 시각 키로 캐시(`AppUpdater.SignerCache`)합니다. 심층 감사로 보관 근무지가 앞에 있을 때 휴무·휴가 편집 근무지 칩의 선택 어긋남, 날짜 상세 새 휴가·휴무의 보관 활성 근무지 기본 선택, 출근 표시·스캔 기본 대상의 보관 근무지 대체, 위젯 되돌리기 특근 표시 경합, `launchInstall`의 심볼릭 링크 추적을 고쳤습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. 다운로드 기록 실패 분류별 필터 칩 (v0.6.3 후보 1)

- **`DownloadHistory`** — `FILTER_HTTP_403`·`FILTER_TIMEOUT`·`FILTER_CHECKSUM`·`FILTER_SPACE`, `categoryFilterCount`·`categoryFilterKeyAt`·`isCategoryFilter`·`failureCategory`·`failureCount`·`hasFailure`. `normalizeFilter`·`filterLabel`·`filter`가 분류 키를 함께 처리합니다(기본 줄 `filterCount()==3` 유지).
- **`MainActivity.buildUpdateCard`** — 실패가 있을 때만 분류 칩을 두 줄(두 칩씩)로 그리고 `downloadHistoryFilter`에 저장·복원합니다. 테스트: `v064Audit`.

### 2. 대기 APK 서명 키 캐시 (v0.6.3 후보 2)

- **`AppUpdater.SignerCache`** — `Entry { fingerprint, state }`·`get`·`put`·`clear`·`cacheKey`(경로·크기·수정 시각, 링크·비정상 파일 제외).
- **`UpdateCenter.pendingSignerInfo`** — 지문·일치 상태를 한 번에 조회해 `pendingSignerCache`에 저장하고 `signerState`·`pendingSignerFingerprint`가 읽습니다. 새 대기 APK·`PENDING_CLEAR`·손상 SHA 삭제·`deletePendingApk`에서 비웁니다. 테스트: `v064Audit`.

### 3. [기록 요약] 지우기 바로가기·성공률 추세 (v0.6.3 후보 1·3)

- **`showGlassDialog` 중립 버튼 목록** — `String[] extraLabels`·`Runnable[] extraActions` 오버로드(기존 9인자·7인자 위임 유지). `showUpdateSummaryDialog`가 [복사]·조건부 [확인 기록 지우기]·[다운로드 기록 지우기]를 같은 버튼 열에 둡니다.
- **`DownloadHistory.trendLine`·`UpdateHistory.checkTrendLine`** — `성공률 추세 · 이전 N건 P% → 최신 1건 Q% (상승/하락/유지)`, `summaryDialogBody`에 두 줄 추가. 테스트: `v064Audit`.

### 4. 발견·수정한 실제 버그

1. `MainActivity.openLeaveEditor` — 보관 근무지가 앞에 있으면 `data.workplaces.get(idx)`를 읽어 엉뚱한/보관된 근무지가 선택되고 다른 칩이 강조됨 → `leaveWorkplaces` 기준으로 수정.
2. `MainActivity.showDayDialog` — 새 휴가·휴무 기록 기본 근무지가 보관된 활성 근무지일 수 있음 → `containsWorkplace(workplaces, wid[0])`로 확인.
3. `MainActivity.buildTimerStrip` — 사라진 출근 근무지 id 대체가 `data.workplaces.get(0)`라 보관 근무지가 출근 중으로 보일 수 있음 → `firstOpenWorkplaceId()`로 대체.
4. `MainActivity.showScanConfirmDialog` — 기본 반영 대상이 활성 근무지가 아니라 첫 근무지(보관 가능) → 활성 근무지 우선.
5. `HomeCalendar.undo` — `addedShiftId` 경합 검사에 `specialWork` 변화 누락 → `addedShifts`와 같이 비교.
6. `UpdateCenter.launchInstall` — `f.isFile()`이 심볼릭 링크를 따라감 → `isSymlink || !isRegularNoFollow` 거절.

### 5. 저장·검증

- JVM 테스트: 기존 3,418 + `v064Audit` 회귀 — **3,438/3,438 PASS** (3,418 유지 + `v064Audit` 20개).
- 릴리스 자산 `PayCal-0.6.4.apk` 10,012,039 B = 10.01 MB · SHA-256 `7b89277ea7ea6867d8df17b53b81aadd9a2c3d2079f9b5ed08e90ca285ce0e28` — GitHub Releases `Latest` (릴리스 id `503331642`, 자산 id apk `968931910` · sha256 `968932248`), `/workspace/downloads/PayCal-0.6.4.apk`·`.sha256`, `sha256sum -c` OK. 커밋 `8b2021fa9918a7f92bc17b79e998b888873bbbea` · annotated tag `v0.6.4` 객체 `a872451cb78ac1e7993dbfec13ddd0539edd6093`. 기존 키 v3-only(`ace365e5…6470`)·zipalign -c 4 OK·권한 2개.
- 라이브 `AppUpdater` 확인(612 ms, 2026-12-30 11:40 KST 실제 GitHub 응답): `fetchLatest()` ok·tag `v0.6.4`·`isNewer("0.6.3")=true`·`isNewer("0.6.4")=false`, 실제 GitHub 302 `Location` 941자(서명 쿼리 817자, `release-assets.githubusercontent.com`)·`isAllowedDownloadUrl(location)=true`·`downloadVerified` 10,012,039 B · 634 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회, 분류 필터·추세·`SignerCache`·`undo` 경합·경계값 실측은 `docs/releases/v0.6.4.md`와 완료 보고에 기록.

## v0.6.3 — 2026-12-30

`versionCode 63`. **`.sha256` 자산 자체 손상 원인 세분화 + 기록 3건 이상 압축 표시 + 다운로드 필터 칩·[기록 요약] + `[파일 지우기]` 확인 창 + 성공 상세 서명 키 요약 + 대기 APK SHA-256 캐시·NOFOLLOW 가드 강화 + 심층 감사 수정** — 발행된 `.sha256` 체크섬 파일 내용이 손상됐을 때 원인(65자 해시·파일 이름 안 해시·서로 다른 해시 2개·빈 파일·형식 오류)을 구분해 `체크섬 파일 손상 · 원인: …` 라벨·`NEXT_SHA_ASSET`으로 보여 주고 파일 SHA-256 불일치·API 다이제스트 불일치와 나눕니다. 확인 기록과 다운로드 기록이 둘 다 3건 이상이면 카드의 기록 영역을 `확인 N건(성공률 P%) · 다운로드 N건(성공률 P%)` 한 줄로 접어 `[기록 펼치기]`/`[기록 접기]`(open.update_records)로 엽니다. 다운로드 기록에는 전체/성공/실패 필터 칩과 건수 배지, `[기록 요약]` 다이얼로그([복사]·[공유])가 생겼고, `[파일 지우기]`는 파일명·십진 크기·SHA-256 앞부분을 확인 창으로 한 번 더 묻습니다. 성공 기록 상세에는 대기 APK 서명 키 요약이 붙고, 대기 APK SHA-256 검증은 경로·크기·수정 시각 키로 캐시합니다. 심층 감사로 보관 근무지의 급여일이 D-day로 보이던 문제, 다운로드 기록 지우기 뒤 남은 필터, 대기 파일 메타·서명 경로의 심볼릭 링크 추적을 고쳤습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. `.sha256` 자산 자체 손상 원인 세분화 (SmoothOS v0.5.7 패리티)

- **`AppUpdater.parseSha256Asset` → `ShaAsset { digest, cause }`** — `len65`·`name`·`two`·`empty`·`format` 원인을 고정 순서로 판정(`ASSET_*`·`SHA_ASSET_TOKEN`), `parseSha256Text`는 digest만 돌려줍니다.
- **`UpdateCenter.downloadAndVerify`** — API 다이제스트가 없고 `.sha256` 자산이 손상됐으면 `reasonKey="update_sha_asset_failed"`, `detail="sha-asset:<원인>"`. `MainActivity.handleUpdateDownloadResult` 안내 분기 추가.
- **`DownloadHistory`** — `shaAssetCause`·`isShaAssetCorrupt`·`shaAssetCauseLabel`·`shaAssetSummaryLine` = `체크섬 파일 손상 · 원인: 65자 해시`(라벨 `체크섬 파일 손상`, 결과/제목/사유/`NEXT_SHA_ASSET`, `failureShortLabel`·`failureLabel`·`newestFailureLabel`). 테스트: `v063Audit`.

### 2. 기록 3건 이상 압축 표시 (PadGuard v0.3.9 패리티)

- **`UpdateHistory.recordsCompressible`·`recordsSummary`·`recordsToggleLabel`·`recordsToggleA11y`** — `확인 N건(성공률 P%) · 다운로드 N건(성공률 P%)`, `기록 펼치기`/`기록 접기`, `AccordionPrefs.KEYS`에 `update_records` 추가.
- **`MainActivity.buildUpdateCard`** — 압축 시 두 기록 블록을 접고 요약·[기록 펼치기]만, 펼치면 [기록 접기]. `[기록 지우기]`·`[진단 복사]`·`[진단 공유]`·마지막 확인 실패 다음 행동은 유지. 테스트: `v063Audit`.

### 3. 다운로드 기록 필터 칩 + `[기록 요약]` 다이얼로그

- **`DownloadHistory` 필터** — `FILTER_ALL/OK/FAIL`, `filterCount`·`filterKeyAt`·`normalizeFilter`·`filterLabel`·`filter`·`countFilter`·`chipLabel`(`전체 3`·`성공 1`·`실패 2`)·`chipDesc`·`validCount`.
- **`MainActivity`** — 다운로드 기록 필터 칩·건수 배지, `downloadHistoryFilter` 저장·복원, `clearDownloadHistory`가 `전체`로 리셋, `[기록 요약]` 버튼 → `showUpdateSummaryDialog`(`UpdateHistory.summaryDialogBody`·`SUMMARY_DIALOG_TITLE`·`SUMMARY_SHARE_SUBJECT`, `showGlassDialog` [복사]·[공유]·[확인]). 테스트: `v063Audit`.

### 4. `[파일 지우기]` 확인 창 + 성공 상세 서명 키 요약

- **`DownloadHistory.deleteConfirmBody`·`DELETE_CONFIRM_TITLE`** — 파일명·십진 크기·SHA-256 앞 12자 확인 창. `deletePendingApkFromCard`·`confirmDeletePendingApkFromDetail` → `[지우기]` 뒤 `performDeletePendingApk`·`deletePendingApkFromDetail`.
- **`DownloadHistory.signerLine`·`detailMessage` 7인자** — `대기 APK 서명 키 · ace365e5…a06470 · 서명 일치`(v0.6.3 후보 3), 카드 롱프레스 복사·`showDownloadDetail`이 같은 본문 사용. 테스트: `v063Audit`.

### 5. 대기 APK SHA-256 캐시·NOFOLLOW 가드 강화 (PadGuard v0.3.9 · PadFont v1.3.15)

- **`AppUpdater.ShaMatchCache`** — 경로·크기·수정 시각·기대 해시 키 캐시(`hits`/`misses`/`clear`/`cacheKey`), `UpdateCenter.pendingShaCache`가 `pendingApk`에 사용하고 다운로드 성공·PENDING_CLEAR·`deletePendingApk`에서 비웁니다.
- **NOFOLLOW** — `AppUpdater.fileSha256Hex`·`fileMatchesSha256`이 `isRegularNoFollow` 확인(열기 전·후), `UpdateCenter.pendingSizeBytes`·`pendingMeta`·`signerState`·`pendingSignerFingerprint`와 `UpdateProvider.resolveApk`도 링크·특수 파일 거부. 테스트: `v063Audit`.

### 6. 심층 감사 — 발견·수정한 실제 버그

1. **보관한 옛 근무지의 급여일이 다음 급여일 D-day로 보이던 문제** (`PaydayCountdown.nearest`): `archived` 근무지를 건너뛰지 않아 그만둔 일터의 급여일이 위젯·급여 탭 D-day로 보였습니다 → `archived` 건너뛰기. 테스트: `v063Audit`.
2. **다운로드 기록을 지운 뒤 이전 필터가 남아 새 기록을 가리던 문제** (`MainActivity.clearDownloadHistory`): 지우기와 함께 `downloadHistoryFilter = DownloadHistory.FILTER_ALL`. 테스트: `v063Audit`.
3. **대기 파일 메타·서명 확인 경로가 심볼릭 링크를 따라가던 문제** (`UpdateCenter.pendingSizeBytes`·`pendingMeta`·`signerState`·`pendingSignerFingerprint`, `UpdateProvider.resolveApk`): `File.isFile()`·PackageManager 경로가 링크를 따라갔습니다 → `isRegularNoFollow` 가드. 테스트: `v063Audit`.
4. **대기 APK SHA-256을 카드 그리기마다 다시 해시하던 비용** (`UpdateCenter.pendingApk`): `ShaMatchCache`로 재사용. 테스트: `v063Audit`.
5. **`.sha256` 자산 손상이 'SHA 없음'·파일 불일치와 구분되지 않던 문제** (`UpdateCenter.downloadAndVerify`·`DownloadHistory`): `sha-asset:<원인>`·`체크섬 파일 손상` 라벨 분리. 테스트: `v063Audit`.

### 7. 저장·검증

- JVM 단위 테스트: 기존 3,396 유지 + `v063Audit` 22개 회귀 추가 — **3,418/3,418 PASS**.
- 매니페스트 `versionCode 63` / `versionName 0.6.3`, `AppUpdater.USER_AGENT` `PayCal/0.6.3`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 60절, 6개 언어 README v0.6.3, `docs/releases/v0.6.3.md`.
- 릴리스 자산 `PayCal-0.6.3.apk` **10,007,943 bytes = 10.01 MB** · `.sha256` 83 B · SHA-256 `60aabd205b5e6fd42f7f1052ec1f96023f0b542a94ce86415eed8f9b985b4559` — GitHub Releases `Latest` (릴리스 id `503284311`, 자산 id apk `968696780` · sha256 `968696897`), `/workspace/downloads/PayCal-0.6.3.apk`·`.sha256`, `sha256sum -c` OK. 기존 키 v3-only(`ace365e5…6470`)·zipalign -c 4 OK·권한 2개.
- 커밋 `7a865e85469ba3d1b4aba3f7427e8e82e228a344` · annotated tag `v0.6.3` 객체 `5eecaa9b538b0968de0702383892e0aee8c3e3e8`.
- 라이브 `AppUpdater` 확인(558 ms, 2026-12-30 10:44 KST 실제 GitHub 응답): `fetchLatest()` ok·tag `v0.6.3`·`isNewer("0.6.2")=true`·`isNewer("0.6.3")=false`, 실제 GitHub 302 `Location` 945자(서명 쿼리 821자, `release-assets.githubusercontent.com`)·`isAllowedDownloadUrl(location)=true`·`releaseDownloadPath=true`·다른 자산 거절 true·`downloadVerified` 10,007,943 B · 1,124 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회. 상세 값은 `docs/releases/v0.6.3.md`와 완료 보고에 기록.

## v0.6.2 — 2026-12-30

`versionCode 62`. **대기 APK 블록 [파일 지우기] + 평균 속도 기반 남은 시간(`남은 시간 약 N초`) + 교차 패치(SmoothOS v0.5.6·PadCTS v1.3.17·PadGuard v0.3.8 — `API 다이제스트 … · 체크섬 …` 라벨 분리, chunked 십진 `KB`/`MB` 수신 크기, TalkBack 진행 낭독 버킷(10%·1 MB), `DownloadHistory.wholeElapsed` 정수 리터럴 검증·빈 시각 줄 차단) + 심층 감사 수정** — 받아 둔 업데이트 블록에서 바로 **[파일 지우기]**로 대기 APK를 정리하고 SHA-256 접이식·설치 요약 상태(`update_sha_open`·`update_sha_apk`)를 함께 지웁니다. 다운로드 진행 줄에는 단조 시계로 잰 평균 속도 기반 `남은 시간 약 N초`가 붙고(전체 크기를 알 때만·재시도/크기 모름 중 생략·360dp 1줄 예산), Content-Length 없는 chunked 응답은 `0%` 대신 받은 크기를 십진 `KB`/`MB`로 보여 주며 TalkBack은 10%·1 MB 버킷이 바뀔 때만 읽습니다. API 다이제스트와 `.sha256` 체크섬 파일이 서로 다른 실패는 `API 다이제스트 … · 체크섬 …` 라벨·`API 다이제스트 불일치` 제목/다음 행동으로 파일 SHA-256 불일치(`SHA 기대 … · 실제 …`)와 구분합니다. `DownloadHistory.wholeElapsed`는 JSON 정수 리터럴만 인정해 `1e3`·`1.9`를 거부하고 빈 시각 줄을 차단합니다. 카드 한 번 그리기에 10 MB 대기 APK를 3번 해시하던 것을 `verifiedPendingSha` 재사용으로 한 번으로 줄였습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. 받아 둔 업데이트 블록 [파일 지우기] (PadCTS v1.3.17 패리티)

- **`MainActivity.buildUpdateCard`**: `받아 둔 업데이트: …` caption 아래 `Views.button(Views.actions(card), "파일 지우기", this::deletePendingApkFromCard)`(TalkBack `받아 둔 업데이트 파일 <이름> 지우기`, 확인·다운로드 중 비활성·alpha 0.45).
- **`MainActivity.deletePendingApkFromCard`**: 다운로드 중 가드 → `UpdateCenter.deletePendingApk(this)` → `clearPendingShaPrefs()` → `updateNotice = null` → 토스트 → `render()`. `deletePendingApkFromDetail`도 같은 정리(`clearPendingShaPrefs`, `updateNotice = null`)를 거칩니다.
- **`MainActivity.clearPendingShaPrefs`**: `update_sha_open`·`update_sha_apk`를 RuntimeException 가드 안에서 제거해 SHA-256 접이식·설치 요약 상태를 함께 정리합니다.
- 테스트: `v062Audit`.

### 2. 평균 속도 기반 남은 시간

- **`UpdateProgress.etaSeconds(done, total, elapsedMs)`**: 평균 속도 `done / elapsedMs` 기반 올림 초. 전체 크기 모름·받은 양 0·완료·경과 1,000 ms 미만(`ETA_MIN_ELAPSED_MS`)·3,600초 초과(`ETA_MAX_SECONDS`)는 -1(생략), NaN·무한대·오버플로 거부.
- **`UpdateProgress.etaText`**: `남은 시간 약 N초`(360dp·1.15× 한 줄 예산 안).
- **`UpdateProgress.progressLine(…, elapsedMs)`** 6인자 오버로드: 5인자 결과 뒤에 ` · 남은 시간 약 N초`, 취소 중·재시도 중·크기 모름·경과 부족은 생략.
- **`UpdateCenter.downloadStartedNanos`**: `resetDownloadProgress()`·`noteDownloadProgress(done<=0)`에서 단조 시계 기준 시각 재설정(재시도 대기 제외), `downloadProgressText()`가 `elapsedSince`로 6인자 `progressLine` 호출.
- 테스트: `v062Audit`.

### 3. 교차 패치 (SmoothOS v0.5.6 · PadCTS v1.3.17 · PadGuard v0.3.8)

- **digest-disagree vs SHA-256 mismatch**: `UpdateCenter`가 `update_digest_failed`/`digest-disagree`와 두 발행 값을 기록하고 그 밖은 `update_sha_failed`/`no usable SHA-256`. `DownloadHistory.isDigestDisagree`·`resultCode`(→`sha`)·`shaApiSummaryLine`(`API 다이제스트 01234567… · 체크섬 fedcba98…`)·`shaLine` 분기·`NEXT_DIGEST`·`detailTitle`/`resultDetail`/`reasonText`/`line` 라벨, `MainActivity.handleUpdateDownloadResult` 안내 분기.
- **chunked 십진 KB/MB**: `UpdateProgress.size`(0 B·999 B·621 KB·1.0 MB·10.0 MB·1.00 GB)와 `progressLine`의 크기 모름 분기(`업데이트 내려받는 중… 621 KB 수신 · 전체 크기 확인 중`).
- **TalkBack 버킷**: `UpdateProgress.announceBucket`(10%마다 0..10·1 MB마다 0..64, 오버플로 안전)·`UpdateCenter.downloadAnnounceBucket()`·다운로드 busy 줄 polite 라이브 리전 + 초기 contentDescription + 현재 버킷·`refreshUpdateProgressBar()` 버킷 비교 갱신·`onRetry` `updateAnnounceBucket = -1` 강제 안내·`render()` `-1` 초기화·작은 스피너 `IMPORTANT_FOR_ACCESSIBILITY_NO`.
- **`DownloadHistory.wholeElapsed(Object)`**: JSON 정수(Long/Integer/Short/Byte)만 0~1시간, `1e3`·`1.9`·문자열·불리언·null 거부, `parse` 적용.
- **빈 시각 줄 차단**: `DownloadHistory.line` 시각이 빈 문자열·null·공백·줄바꿈이면 `""`, `detailA11y`·`rowA11y`도 `""`.
- `op_ic_info_outline.xml` 원형 `ⓘ`/×, 아코디언 헤더 48dp 전체 탭, 실제 GitHub 302 `Location`(~947자) 라이브 검증 유지.

### 4. 심층 감사 — 발견·수정한 실제 버그

1. **digest 불일치가 파일 SHA 불일치와 같은 라벨·기술 토큰으로 보이던 문제** (`UpdateCenter.downloadAndVerify`·`DownloadHistory`): `update_sha_failed`·`no usable SHA-256 (missing or sources disagree)`·`SHA 기대 … · 실제 …`로 기록돼 파일 손상으로 오해됐습니다 → `update_digest_failed`/`digest-disagree`·`API 다이제스트 … · 체크섬 …`·`NEXT_DIGEST` 분리. 테스트: `v062Audit`.
2. **카드 한 번 그리기에 10 MB 대기 APK를 최대 3번 해시하던 문제** (`MainActivity.buildUpdateCard`·`showDownloadDetail`): `pendingSha`가 다시 `pendingApk()` 검증(파일 전체 해시)을 불러 UI 스레드 3중 해시 → `UpdateCenter.verifiedPendingSha`(저장된 64-hex 읽기, 재해시 없음) 재사용으로 1회. 테스트: `v062Audit`.
3. **chunked 응답에서 작은 수신량이 `0.0 MB`로 보이던 문제** (`UpdateProgress.progressLine`·`size`): 621 KB→`0.6 MB`, 40 KB→`0.0 MB` → 십진 `B`/`KB`/`MB`/`GB`. 테스트: `v062Audit`(로컬 chunked HTTP 서버 실동작).
4. **TalkBack 진행 안내 누락(버킷 없이 라이브 리전을 두면 조각마다 낭독)**: polite 라이브 리전 + 10%·1 MB 버킷에서만 `contentDescription` 갱신 + 작은 스피너 장식 제외. 테스트: `v062Audit`.
5. **빈 시각으로 기록 줄을 만들던 문제** (`DownloadHistory.line`): 빈 시각은 빈 문자열(줄 숨김)로 차단. 테스트: `v062Audit`.
6. **`ms` 정수 리터럴 검증 계약이 흩어져 있던 문제** (`DownloadHistory.parse`): `wholeElapsed(Object)` 공개 메서드로 정수 리터럴만 인정(`1e3`·`1.9`·`1e300` 거부). 테스트: `v062Audit`.

### 5. 저장·검증

- JVM 단위 테스트: 기존 3,378 유지 + `v062Audit` 18개 회귀 추가 — **3,396/3,396 PASS**.
- 매니페스트 `versionCode 62` / `versionName 0.6.2`, `AppUpdater.USER_AGENT` `PayCal/0.6.2`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 59절, 6개 언어 README v0.6.2, `docs/releases/v0.6.2.md`.
- 릴리스 자산 `PayCal-0.6.2.apk` **10,003,847 bytes = 10.00 MB** (10,003.85 KB) · `PayCal-0.6.2.apk.sha256` 83 B · SHA-256 `a2818141f387f0b256b3b3101ffdd8092f7568fdc4f4ae07318320c4f3935b99` — GitHub Releases `Latest` (릴리스 id `502576366`, 자산 id apk `965796368` · sha256 `965796531`).
- 커밋 `8ce2b3ad4a5fef2ec56a993f8a63a535382e69d5` · annotated tag `v0.6.2` 객체 `58905414a6da56536eefdf884c852f256a86e9a0`.
- 라이브 `AppUpdater` 확인(641 ms, 2026-12-30 00:14 KST 실제 GitHub 응답): `fetchLatest()` ok·tag `v0.6.2`·`isNewer("0.6.1")=true`·`isNewer("0.6.2")=false`·`isNewer("0.6.3")=false`, 실제 GitHub 302 `Location` 943자(서명 쿼리 819자, `release-assets.githubusercontent.com`)·`isAllowedDownloadUrl(location)=true`·`releaseDownloadPath=true`·다른 자산 거절 true·`downloadVerified` 10,003,847 B · 613 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회. 기존 `/workspace/paycal-keystore/` 서명키 재사용(v1 false·v2 false·**v3 true**·인증서 SHA-256 `ace365e5…6470`), `zipalign -c 4` OK, `versionCode='62' versionName='0.6.2'`, 권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`·`provides-component:'app-widget'`). 상세 값은 `docs/releases/v0.6.2.md`와 완료 보고에 기록.

## v0.6.1 — 2026-12-29

`versionCode 61`. **다운로드 기록 통계 한 줄(성공률·평균 소요 ms) + 실패 상세 [복사]/롱프레스 복사·SHA 기대/실제 앞부분 요약 + 다운로드 기록 상세의 대기 APK 정보·[파일 지우기] + 설정 탭 [도움말 모두 접기] + 교차 패치(PadCTS v1.3.16·SmoothOS v0.5.5 — CANCEL_LOCK·DOWNLOAD_HISTORY_LOCK·단일 finishedAt·오래된 워커 경합 점검) + 심층 감사 수정** — 최근 다운로드 기록 아래에 `최근 3건 중 성공 1건 (33%) · 평균 447 ms` 통계 한 줄이 붙고 같은 값이 `[진단 복사]`·`[진단 공유]` 본문의 `다운로드 통계:` 줄에도 들어갑니다. 실패·취소 상세 다이얼로그에는 `[복사]`(다운로드 기록 줄을 길게 눌러도 같은 masked 본문을 복사)가 추가되고, SHA-256 불일치 실패에는 저장된 기대/실제 해시의 앞 8자 요약(`SHA 기대 01234567… · 실제 fedcba98…`)이 붙습니다. 받아 둔 대기 APK가 있으면 성공 기록 줄을 탭해 이름·용량·SHA-256 요약을 보고 `[파일 지우기]`로 정리할 수 있습니다. 설정 탭에는 열어 둔 도움말 `help.*` 25개를 한 번에 접고 고아·손상 키도 정리하는 `[도움말 모두 접기]` 버튼이 생겼습니다. 취소·시작·배달 경합을 `CANCEL_LOCK`, 기록 append/지우기 경합을 `DOWNLOAD_HISTORY_LOCK`, 완료 시각을 단일 `finishedAt`으로 묶었습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. 다운로드 기록 상세에 대기 APK 정보 + `[파일 지우기]`

- **`DownloadHistory`**: `pendingSummary(name, sizeBytes, sha256)` = `받아 둔 업데이트 파일 · PayCal-0.6.1.apk · 10.00 MB · SHA-256 036d5a483b37…`(십진 `KB`/`MB`/`GB`, 64-hex일 때만 `shortSha`, 이름은 `cleanFile`로 토큰·제어문자 정제). `detailMessage(rec, timeText, pendingName, pendingSizeBytes, pendingSha256)`가 본문 끝에 이 블록을 붙입니다(대기 APK 없으면 기존 본문 그대로). `detailOpenable(rec, hasPendingApk)` = 실패·취소(v0.6.0) 또는 대기 APK가 있을 때의 성공 기록.
- **`UpdateCenter.pendingSizeBytes`·`deletePendingApk`**: 대기 APK 바이트 크기(심볼릭 링크·없는 파일 0)와 `[파일 지우기]`(다운로드 중 거짓, 심볼릭 링크는 링크만 삭제, 진짜 디렉터리 보존, pending prefs 제거 + `cleanupStaleApks`).
- **`MainActivity`**: `buildUpdateCard`가 `pendingApk`를 한 번만 읽어(`pendingApkNow`) 다운로드 기록 블록과 받아 둔 업데이트 블록이 같은 값을 씁니다. `showDownloadDetail(rec, pendingName)` — 실패·취소는 `[복사] · [닫기] · [다시 받기]`, 대기 APK가 있는 성공은 `[복사] · [닫기] · [파일 지우기]` 3버튼 열. `deletePendingApkFromDetail`은 진행 중 가드·토스트·`render()`.
- 테스트: `v061Audit` — `pendingSummary`(십진 용량·잘못된 SHA 생략·null·토큰 정제)·`detailMessage` 대기 APK 블록·`detailOpenable`·`rowA11y`·소스 계약.

### 2. 설정 탭 `[도움말 모두 접기]` (`AccordionPrefs` · `MainActivity`)

- **`AccordionPrefs`**: `openHelpKeys(all)`(Boolean.TRUE인 허용 `help.*`만 `HELP_KEYS` 순서)·`countOpenHelp(all)`·`helpResetKeys(all)`(남아 있는 모든 `help.*` 키 — 열림·닫힘·손상 — 와 `staleKeys`의 고아·손상 `open.*` 키를 합쳐 정렬, 허용 `open.<키>`·`lang` 등은 보존).
- **`MainActivity.buildSettingsPage`**: 헤더 아래 `열어 둔 도움말 N개` caption + `[도움말 모두 접기]` 버튼(열린 도움이 없으면 비활성·alpha 0.45·TalkBack `열어 둔 도움말 없음`). `collapseAllHelp()`가 `helpResetKeys`만 지우고 토스트·`render()`(RuntimeException 가드).
- 테스트: `v061Audit` — `openHelpKeys`/`countOpenHelp`/`helpResetKeys` 경계·순서·보존, 설정 화면·`collapseAllHelp` 소스 계약.

### 3. 교차 패치 (PadCTS v1.3.16 · SmoothOS v0.5.5)

- **다운로드 통계 한 줄**: `DownloadHistory.Record`에 `elapsedMs`(0~1시간 밖은 0), `statsLine(records)` = `최근 3건 중 성공 1건 (33%) · 평균 447 ms`(성공은 `ok`만, 평균은 소요 시간이 있는 기록만; 없으면 성공률 문장만). `UpdateHistory.diagnostics` 12인자 오버로드가 `다운로드 통계:` 줄을 `다운로드 기록` 블록 뒤·`설치 서명 키` 앞에 넣습니다(11인자 호환). `buildUpdateCard`가 기록 제목 아래 caption으로, `buildUpdateDiagnostics`가 `dlStats`를 12번째 인자로 넘깁니다.
- **실패 상세 `[복사]` / 롱프레스 복사**: `Views.historyTap(row, a11y, onClick, onLongClick)` 오버로드(48dp·리플·TalkBack 그대로, 롱프레스는 `true` 반환). `DownloadHistory.rowA11y`에 `길게 눌러 상세 내용을 복사합니다` 안내. `MainActivity.copyDownloadDetail`(빈 본문 안내, `복사할 내용이 없거나…` 실패 토스트).
- **SHA 기대/실제 앞부분 요약**: `AppUpdater.Sha256MismatchException`(메시지 `SHA-256 mismatch` 그대로, `expectedSha`/`actualSha` 동봉)·`fileSha256Hex` 스트리밍 해시·`DownloadResult`가 불일치 해시를 실어 `downloadVerified`가 하위 예외로 던집니다. `UpdateCenter`가 예외에서 기대/실제를 기록하고, API `digest`와 `.sha256` 자산이 둘 다 있고 다를 때도 두 앞 hex를 기록합니다. `DownloadHistory.Record.shaExpected/shaActual`(hex 소문자 최대 16자)·`shaPrefix`(앞 8자+…)·`shaSummaryLine` = `SHA 기대 01234567… · 실제 fedcba98…`을 `detailMessage` 사유 뒤에 붙입니다. JSON `ms`·`shaWant`·`shaGot` 저장·파싱(잘못된 타입은 0/빈 값, 기록은 보존).
- **`CANCEL_LOCK` / `DOWNLOAD_HISTORY_LOCK` / 단일 `finishedAt` / 오래된 워커 `finally` 경합 점검**: `cancelDownload()`→`cancelLocked()` 잠금, `begin()`+플래그 초기화·워커 참조 등록·`deliver()`의 `DOWNLOAD.complete()`·`take()`+플래그 해제·큐 거절 reset 모두 `CANCEL_LOCK`. 기록 append와 `clearDownloadHistory`는 `DOWNLOAD_HISTORY_LOCK`. 워커는 `elapsedSince(nanoTime)`와 `System.currentTimeMillis()`를 한 번씩만 읽어 `finishedAt`을 기록하고, `finally`는 `downloadWorker == self`일 때만 참조를 해제합니다(v0.6.0 유지).
- 테스트: `v061Audit` — `statsLine` 혼합/100%/0%/소요 없음/빈 목록/3건 상한, 12인자 진단 줄 위치·11인자 호환, SHA 정리·요약·왕복, 로컬 HTTP 서버 실동작(`Sha256MismatchException` 기대/실제, `.part`/dest 없음, 올바른 SHA 성공), 잠금·`finishedAt`·`deletePendingApk` 소스 계약.

### 4. 심층 감사 — 발견·수정한 실제 버그

1. **취소 요청이 다운로드 시작 직후의 플래그 초기화에 지워지던 경합** (`UpdateCenter.downloadAndVerify` 시작부): `begin()` 뒤 `downloadCancelRequested=false`·`downloadCanceling=false`를 잠금 없이 되돌려, 그 사이에 누른 `[다운로드 취소]`가 사라지고 워커가 끝까지 내려받았습니다 → 시작·초기화·`cancelDownload()`를 `CANCEL_LOCK` 하나로 묶었습니다. 테스트: `v061Audit`.
2. **`[다운로드 기록 지우기]`와 동시 기록 append가 지운 기록을 되살리던 경합** (`UpdateCenter.recordDownloadOutcome`·`clearDownloadHistory`): 읽기-수정-쓰기와 지우기가 서로 잠금 없이 실행돼 지우기 직후 오래된 스냅샷이 다시 저장될 수 있었습니다 → `DOWNLOAD_HISTORY_LOCK`으로 함께 감쌌습니다. 테스트: `v061Audit`.
3. **SHA-256 불일치 실패가 기대/실제 해시를 잃던 문제** (`AppUpdater.downloadAttempt`·`downloadVerified`): `IOException("SHA-256 mismatch")`만 던져 상세에 어느 파일이 왜 다른지 알 수 없었습니다 → `.part` 삭제 전에 받은 파일의 SHA-256을 한 번 계산해 `Sha256MismatchException`으로 두 해시를 실었습니다. 테스트: `v061Audit`(실동작).
4. **기록 완료 시각을 두 번 읽던 여지** (`UpdateCenter` worker): 소요 시간과 기록 시각을 각각 다른 시점에 읽지 않도록 `elapsedMs`(단조 시계)와 `finishedAt`(한 번)을 명시적으로 넘겨 `at`과 기록이 어긋나지 않게 했습니다. 테스트: `v061Audit`.

### 5. 저장·검증

- JVM 단위 테스트: 기존 3,357 유지 + `v061Audit` 21개 회귀 추가 — **3,378/3,378 PASS**.
- 매니페스트 `versionCode 61` / `versionName 0.6.1`, `AppUpdater.USER_AGENT` `PayCal/0.6.1`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 58절, 6개 언어 README v0.6.1, `docs/releases/v0.6.1.md`.
- 릴리스 자산 `PayCal-0.6.1.apk` **9,999,751 bytes = 10.00 MB** (9,999.75 KB) · SHA-256 `33d1a61ebbc732868e3af2296b4890407222535418acdb34d10728b1bc3d2bab` · `.apk.sha256` 83 B — GitHub Releases `Latest` (릴리스 id `502535900`, 자산 id apk `965652427` · sha256 `965652581`).
- 커밋 `700b366bf2eff55dcdb242966002bbeb21e847a3` · annotated tag `v0.6.1` 객체 `686fa53dd2e4aa0a7d5658a02c9218981f10c160` (docs 후속 커밋이 main을 이어감).
- 라이브 `AppUpdater` 확인(768 ms, 2026-12-29 23:48 KST 실제 GitHub 응답): `fetchLatest()` ok·tag `v0.6.1`·`isNewer("0.6.0")=true`·`isNewer("0.6.1")=false`·`isNewer("0.6.2")=false`, 실제 GitHub 302 `Location` 947자(서명 쿼리 823자, `release-assets.githubusercontent.com`)·`isAllowedDownloadUrl(location)=true`·`releaseDownloadPath=true`·다른 자산 거절 true·`downloadVerified` 9,999,751 B · 332 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회. 상세 값은 `docs/releases/v0.6.1.md`와 완료 보고에 기록.

## v0.6.0 — 2026-12-29

`versionCode 60`. **도움말(ⓘ) 열림 상태 기억(`help.*` 허용 목록) + 다운로드 기록 실패·취소 줄 탭 상세 다이얼로그(사유 전문·다음 행동·[다시 받기]) + 단색 가로 진행 막대(0~100% 결정적·전체 크기 모름 indeterminate·취소/완료/실패 숨김) + 교차 패치(늦은 취소 시 설치 화면 미오픈·오래된 워커 `finally` 경합 방지) + 심층 감사 수정** — 섹션 `ⓘ` 도움말을 열어 둔 상태를 화면 재생성·탭 이동 뒤에도 이어 보여 주고(허용 목록 `AccordionPrefs.HELP_KEYS` 25개 밖 `help.*`·손상 값은 정리), 최근 다운로드 기록의 실패·취소 줄을 탭(48dp·TalkBack)하면 시각·결과·파일·정제된 사유 전문(최대 200자)과 분류별 다음 행동을 다이얼로그로 보여 주며 `[다시 받기]`로 바로 다시 내려받습니다. 업데이트를 내려받는 동안 진행 줄 아래 단색 가로 진행 막대가 움직이며, 전체 크기를 모르면 indeterminate, 취소·완료·실패에는 숨겨집니다. 늦게 누른 취소가 설치 화면을 자동으로 열지 않도록 결과 배달 순간까지 취소 상태를 유지하고, 오래된 워커의 `finally`가 새 다운로드의 상태를 지우지 않게 했습니다. 새 권한 0개(권한 2개 유지)·단색 `#FFFFFF`/`#000000` 배경·선명한 크리스탈 유리 하단바·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. 도움말(ⓘ) 열림 상태 기억 (`AccordionPrefs` · `MainActivity.section`)

- **`AccordionPrefs`**: `HELP_KEYS` 25개(=`section()` 호출의 오버라인을 `normalizeKey`로 다듬은 키 — `by_workplace`·`weekly_40h_52h`·`export_backup` 등), `helpPref(key)`(`help.<키>`), `isKnownHelpKey`·`isKnownHelpPref`. `staleKeys`는 이제 `help.*` 가운데 허용 목록 밖 키·Boolean 아닌 손상 값만 고아로 돌려줍니다(허용 키의 Boolean 값은 보존).
- **`MainActivity.section()`**: `AccordionPrefs.bool(Views.prefSnapshot(helpPrefs), helpPref, false)`로 초기 상태를 복원해 `detail` 표시·`ⓘ`/`×` 아이콘·`op_text` 강조·`setSelected`·TalkBack(`도움말 접기`/`도움말 보기`)을 맞추고, 클릭할 때 `helpPrefs.edit().putBoolean(helpPref, show).apply()`로 기억합니다. 48dp 터치·ripple·`help.setText` 없음 유지.
- 테스트: `v060Audit` — `HELP_KEYS`=오버라인 정규화 대조·`normalizeKey` 경계·`helpPref`·`isKnownHelpPref`·`staleKeys` 보존/고아/손상·`section()` 소스 계약.

### 2. 다운로드 기록 실패·취소 줄 탭 상세 다이얼로그 (`DownloadHistory` · `MainActivity`)

- **`DownloadHistory`**: `tappable(rec)`(실패·취소만), `resultDetail(rec)`(성공 · 취소 · 실패 · 저장 공간 부족 · SHA-256 검증 실패 · 오프라인 · HTTP 403 · 시간 초과 (16초 예산)), `nextAction(rec)`(분류별 다음 행동 — 모두 `[다시 받기]` 안내), `detailTitle(rec)`, `detailMessage(rec, timeText)`(시각·결과·파일·정제된 사유 전문·다음 행동, 취소 사유 `interrupted`는 사람 문장으로), `reasonText(rec)`, `detailA11y(rec, timeText)`.
- **`MainActivity.buildUpdateCard`**: 다운로드 기록 줄을 `TextView dlRow`로 만들고 `DownloadHistory.tappable(dlRec)`일 때만 `Views.historyTap(dlRow, detailA11y, () -> showDownloadDetail(dlDetailRec))`(48dp·리플·`›`·TalkBack). 성공 줄은 캡션 그대로.
- **`MainActivity.showDownloadDetail` · `retryUpdateDownload`**: `showGlassDialog(detailTitle, detailMessage, "다시 받기", "닫기", this::retryUpdateDownload, null, false)`. `[다시 받기]`는 진행 중이 아니면 최신 릴리스를 다시 확인해 새 버전이 있으면 `startUpdateDownload(release)`로 바로 내려받습니다.
- 테스트: `v060Audit` — `tappable`·`resultDetail`·`nextAction`·`detailTitle`·`detailMessage`(마스킹·상한·취소 문장·빈 사유·null)·`detailA11y`·`MainActivity` 소스 계약.

### 3. 단색 가로 진행 막대 (`UpdateProgress` · `UpdateCenter` · `MainActivity`)

- **`UpdateProgress.barState(active, canceling, done, total)`**: 비활성·취소 → `BAR_HIDDEN`(-2, 완료·실패도 `active=false`라 숨김), 전체 크기 모름 → `BAR_INDETERMINATE`(-1), 그 밖에는 0~100 결정적 퍼센트(`percent` 경계·음수·초과·`Long.MAX_VALUE` 안전).
- **`UpdateCenter.downloadProgressBarState(active)`**: 불변 진행 스냅샷 + `downloadCanceling`으로 `barState`를 계산.
- **`MainActivity`**: `updateBarView` 필드(render 시작에서 비움), `addUpdateProgressBar` — `progressBarStyleHorizontal`에 `Views.SliderTrack`(단색 트랙·채움, 0% 그라데이션) 8dp, `IMPORTANT_FOR_ACCESSIBILITY_NO`(진행 줄 글자가 같은 상태를 말함). `applyUpdateProgressBarState`로 결정적 %·indeterminate 전환·`GONE`, `refreshUpdateProgressBar()`를 진행·재시도·`onDownloadProgress` 콜백에서 호출. `buildUpdateCard`는 `downloadProgressBarState(updateDownloading && !histCanceling)`이 `BAR_HIDDEN`이 아니면 막대를 그립니다.
- 테스트: `v060Audit` — `barState` 경계·`downloadProgressBarState`·`MainActivity` 막대 소스 계약.

### 4. 교차 패치·발견·수정한 실제 버그 (`MainActivity` · `UpdateCenter`)

1. **결과 배달 순간의 늦은 취소가 설치 화면을 자동으로 열던 문제** (`MainActivity.cancelUpdateDownload`): `UpdateCenter.cancelDownload()`가 `false`(이미 검증 끝·결과 배달 대기)일 때 `updateCancelRequested`를 되돌리면 곧바로 도착한 성공 결과가 `CANCEL_TOO_LATE`를 거치지 않고 설치 화면을 열었습니다 → 취소 요청을 유지해 결과가 오면 `CANCEL_TOO_LATE`(설치 화면 미오픈·받은 APK는 `[업데이트 설치]`에 남김)로 처리합니다. 테스트: `v060Audit`.
2. **오래된 워커의 `finally`가 새 다운로드의 상태를 지울 수 있던 경합** (`UpdateCenter.downloadAndVerify` worker `finally`): 예전에는 참조 확인 없이 `downloadCancelRequested`·`downloadCanceling`을 지우고 참조도 조건부였다 → `downloadWorker == Thread.currentThread()`일 때만 참조를 해제하고, 취소 플래그는 결과 배달(`deliver`)의 `DOWNLOAD.take()` 직후에 지웁니다. 전달 직전 화면이 재생성돼도 `isDownloadCancelling()`이 남아 늦은 취소(`CANCEL_TOO_LATE`)를 알 수 있습니다. 테스트: `v060Audit`.
3. **화면 재생성 중 늦은 취소 상태 상실** (`UpdateCenter.deliver`): 취소 플래그를 워커가 미리 지우지 않고 배달 시점에 지우도록 바꿔 재생성된 화면이 `updateCancelRequested = UpdateCenter.isDownloadCancelling()`로 복원한 뒤에도 `CANCEL_TOO_LATE`를 받게 했습니다. 테스트: `v060Audit`.

### 5. 저장·검증

- JVM 단위 테스트: 기존 3,339 유지 + `v060Audit` 회귀 추가 — **3,357/3,357 PASS**.
- 매니페스트 `versionCode 60` / `versionName 0.6.0`, `AppUpdater.USER_AGENT` `PayCal/0.6.0`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 57절, 6개 언어 README v0.6.0, `docs/releases/v0.6.0.md`.
- 릴리스 자산 `PayCal-0.6.0.apk` **9,995,655 bytes = 10.00 MB** · SHA-256 `036d5a483b377000abf7c386bdc0154e1a40f9f54fbde01682e86e21cb35ce0e` · `.apk.sha256` 83 B — GitHub Releases `Latest` (릴리스 id `502485024`, 자산 id apk `965469495` · sha256 `965469683`).
- 커밋 `bdff2a8c6c230c33c1f29d0aeee8906134f719a2` · annotated tag `v0.6.0` 객체 `6a66aed72e9763b692851952f77fdce6acc03e9b`.
- 라이브 `AppUpdater` 확인(639 ms): `fetchLatest()` ok·tag `v0.6.0`·`isNewer("0.5.9")=true`·`isNewer("0.6.0")=false`, 실제 GitHub 302 `Location` 941자(`release-assets.githubusercontent.com`)·서명 쿼리 817자·`downloadVerified` 9,995,655 B · 617 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회. 상세 값은 `docs/releases/v0.6.0.md`와 완료 보고에 기록.

## v0.5.9 — 2026-12-29

`versionCode 59`. **도움말 `?` → 선형 원형 `ⓘ` 아이콘 + 아코디언 헤더 전체 행 탭(화살표·하단 포함) + 다운로드 진행률·재시도 스냅샷(재생성 뒤에도 이어 표시) + 최근 다운로드 결과 3건 구조화 기록(성공·취소·실패 — 시각·파일·사유·진단 포함) + 교차 패치(`Authorization: Bearer ghp_…` 이중 마스킹 `Bearer ******` → `Bearer ***` 정규화) + 심층 감사 수정** — 섹션·아코디언 제목 옆 맨 글자 `?`를 선형 원형 `ⓘ` 정보 아이콘(24dp·48dp 터치·열면 닫기 `×`)으로 바꾸고, 헤더 행의 제목·빈 공간·화살표와 그 아래 어디를 눌러도 펼쳐지고 접히게 했습니다. 다운로드 진행률·재시도 번호는 `UpdateCenter`의 변경 불가 스냅샷에 두어 화면이 재생성돼도 이어 표시하며, 최근 다운로드 결과 3건을 UPDATE 카드와 진단 보고서에 넣습니다. 새 권한 0개(권한 2개 유지).

### 1. 사용자 UI 지시 ① — `?` → 둥근 `ⓘ` 정보 아이콘 (`MainActivity`·`res/drawable`)
- **`res/drawable/op_ic_info_outline.xml` · `op_ic_close.xml`**: 24dp 뷰포트 선형 벡터 — 1.6dp 원형 링 + 둥근 세로줄 + 점, 투명 채움(outline만), 열면 `×` 닫기 아이콘. 그라데이션·블러 0%.
- **`MainActivity.section()`**: `TextView help` + `help.setText("?")`를 `ImageView help` + `op_ic_info_outline`으로 교체. 48dp 터치 상자(24dp 아이콘 + 12dp 여백), `op_text_secondary` 단색 틴트, 열면 `op_ic_close` + `op_text` 강조 + `setSelected(true)`, ripples, `contentDescription`/`tooltipText` `제목 + " 도움말 보기"` ↔ `" 도움말 접기"` 유지.
- 테스트: `v059Audit` — 아이콘 리소스·48dp·`help.setText("?")` 부재·drawable 내용(선형·투명 채움·그라데이션 없음) 계약.

### 2. 사용자 UI 지시 ② — 헤더 전체(화살표·하단 포함) 탭해 펼치기 (`Views.disclosure`·`MainActivity`)
- **`Views.disclosure`**: 헤더 `row`에 `setClickable(true)`·`setFocusable(true)`·`minimumHeight 48dp`. 셰브런 `ImageView`는 `setClickable(false)`·`setFocusable(false)`·`IMPORTANT_FOR_ACCESSIBILITY_NO`로 탭을 가로채지 못하게 하고, 48dp `FrameLayout` 상자(`arrowBox`) 안 가운데에 24dp 아이콘을 둬 화살표 아래쪽 절반을 눌러도 행의 클릭 리스너가 받도록 했습니다. 제목·빈 공간·화살표·하단 어디를 눌러도 동일하게 토글되고, `ⓘ` 도움말 버튼만 별도 클릭을 유지합니다.
- **`settingsGroupRow`·`calendarMonthTitleButton`·`buildMonthBand`**: 셰브런에 `setClickable(false)`·`setFocusable(false)`·`IMPORTANT_FOR_ACCESSIBILITY_NO` 추가(헤더 행/알약/띠 전체가 탭 대상).
- 테스트: `v059Audit` — 소스 계약(행 클릭·셰브런 비클릭·48dp 상자·단일 클릭 리스너) + 360dp 1.15× 폭 예산.

### 3. 다운로드 진행률·재시도 스냅샷 (`UpdateCenter`·`UpdateProgress`·`MainActivity`)
- **`UpdateCenter.DownloadProgress`**: `done`·`total`·`retry`·`retryMax`가 모두 `final`인 변경 불가 스냅샷을 `volatile` 참조로 두고, `resetDownloadProgress()`·`noteDownloadProgress(done,total)`·`noteDownloadRetry(retry,total)`·`downloadProgressText()`를 추가했습니다(재시도 번호 1..total 보정, 진행률 0·음수·total≤0 정리).
- **`UpdateProgress.progressLine(canceling, retry, totalRetries, done, total)`**: 취소 중 → `취소하는 중…`, 재시도 중 → `다시 시도 r/total · 업데이트 내려받는 중… 50% · 1.0 / 2.0 MB`(숫자 없으면 `다시 시도 1/2 · 업데이트 내려받는 중…`), 전체 크기 모름 → 받은 용량만. `DOWNLOADING_TEXT` = `업데이트 내려받는 중…`.
- **`UpdateCenter.DownloadCallback.onDownloadProgress(bytesRead,totalBytes)`** 기본 메서드 + `deliverProgress()`: 진행률을 지금 콜백을 소유한 화면(재생성 뒤 adopt된 새 화면)으로 메인 스레드에서 보내 재생성 뒤에도 진행률이 계속 움직입니다.
- **`MainActivity`**: `onCreate` adopt 복원·`startUpdateDownload` 진행 콜백·`onRetry`·`onDownloadProgress` 모두 `UpdateCenter.downloadProgressText()` 스냅샷을 읽어 표시합니다(취소 중 동결 유지).
- 테스트: `v059Audit` — `progressLine` 경계(기본·재시도·취소·알 수 없는 크기·보정), 스냅샷 불변 소스 계약, 폭 예산.

### 4. 최근 다운로드 결과 3건 구조화 기록 (`DownloadHistory`·`UpdateCenter`·`UpdateHistory`·`MainActivity`)
- **`DownloadHistory.java`** (순수 Java): `Record(result, atMs, file, detail)` · 결과 코드 `ok`·`canceled`·`space`·`sha`·`failed` · `resultCode(ok, reasonKey, detail)` · `parse`/`append`(최신 3건 JSON, 4096자 상한, 손상·타입 불일치·범위 밖 시각 거부) · `line(rec,time)` (`성공 · 12-29 21:40 · PayCal-0.5.9.apk` · `취소 · 12-29 21:40` · `실패 · 12-29 21:40 · HTTP 503`) · 파일 80자·사유 200자 상한, 토큰 마스킹.
- **`UpdateCenter`**: `KEY_DOWNLOAD_HISTORY`·`downloadHistory(c)`·`clearDownloadHistory(c)`(RuntimeException 가드)·`recordDownloadOutcome(...)` — 워커가 결과 전달 직전에 한 번만 기록해 화면 재생성과 무관하게 남습니다.
- **`UpdateHistory.diagnostics(…, String cancelElapsed, List<String> downloadLines)`** 11인자 오버로드: `다운로드 기록 (최근 N건):` 제목과 `• …` 줄을 `다운로드 취소` 뒤·`설치 서명 키` 앞에 넣습니다(10인자 결과와 호환, MAX_REPORT_CHARS 유지).
- **`MainActivity.buildUpdateCard`**: `다운로드 기록 (최근 N건)` caption + 3줄 + `[다운로드 기록 지우기]`(확인 기록·대기 APK는 유지). `buildUpdateDiagnostics`가 `dlLines`를 11번째 인자로 전달.
- 테스트: `v059Audit` — append 4→3건·왕복·line·resultCode 진리표·손상/타입/NaN 거부·토큰 마스킹·상한·비우기·진단 줄 위치/상한.

### 5. 교차 패치 — `Authorization: Bearer ghp_…` 이중 마스킹 수정 (`UpdateHistory`)
- `AUTH_HEADER`·`BEARER` 정규식을 PadCTS v1.3.14·PadFont v1.3.11과 같이 고쳐, GitHub 토큰 규칙이 먼저 `ghp_***`로 가린 값이나 이전 버전이 남긴 `******`를 값 하나로 삼켜 정규형 `Bearer ***`로 모읍니다(`Authorization: Bearer ghp_…` → `Authorization: Bearer ***`).
- 테스트: `v059Audit` — `Authorization: Bearer ghp_…`/`github_pat_…` → `Bearer ***`, `Bearer ******` 정규화, `Bearer ghp_***` → `Bearer ***`, 멱등성, 비밀 아닌 문장 불변, 기존 마스킹 계약 유지.

### 6. 심층 감사 수정
1. **`Authorization: Bearer ghp_…` 이중 마스킹(`Bearer ******`)** (`UpdateHistory.maskTokens`): `ghp_`만 값으로 보고 이어지는 `***`를 또 가렸습니다 → 접두어+별표·여러 별표를 한 값으로 소비해 `Bearer ***`로 정규화. 테스트: `v059Audit`.
2. **화살표 셰브런이 헤더 아래 절반 탭을 가로챌 수 있던 문제** (`Views.disclosure`·`MainActivity`): 셰브런을 48dp 상자 안 비클릭 이미지로 바꾸고 행 전체가 클릭을 받도록 수정. 테스트: `v059Audit`.
3. **화면 재생성 뒤 진행률 콜백이 끊겨 진행 줄이 멈추는 문제** (`UpdateCenter.deliverProgress`·`DownloadCallback.onDownloadProgress`): 진행률을 스냅샷에 먼저 기록하고 현재 adopt된 콜백으로 계속 배달. 테스트: `v059Audit`.
4. **진단 본문에 다운로드 기록 누락** (`UpdateHistory.diagnostics`·`MainActivity`): 11인자 오버로드로 최근 3건 줄을 추가. 테스트: `v059Audit`.
5. **`DownloadHistory` 손상/타입 불일치·거대 사유 방어**: 4096자·2,048자 원문 상한, JSON 정수(Long)만 `at` 인정, 모르는 결과 코드·범위 밖 시각 거부, 토큰 마스킹. 테스트: `v059Audit`.

### 7. 저장·검증
- JVM 단위 테스트: 기존 3,320 유지 + `v059Audit` 회귀 19개 추가 — **3,339/3,339 PASS**.
- 매니페스트 `versionCode 59` / `versionName 0.5.9`, `AppUpdater.USER_AGENT` `PayCal/0.5.9`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 56절, 6개 언어 README v0.5.9, `docs/releases/v0.5.9.md`.
- 릴리스 자산 `PayCal-0.5.9.apk` **9,991,559 bytes = 9.99 MB** · SHA-256 `b95b620a3262a3e39a873c9faf3470fa79a40c84876e418918c0a97611b72bfc` · `.apk.sha256` 83 B — GitHub Releases `Latest` (릴리스 id `502446411`, 자산 id apk `965325081` · sha256 `965325189`).
- 커밋 `11338ba3c7341ad852ff59ad829ab0e071485dfd` · annotated tag `v0.5.9` 객체 `1f603846d099b14bec8d6ccd7011dbbb83c5cbdd`.
- 라이브 `AppUpdater` 확인(636 ms): `fetchLatest()` ok·tag `v0.5.9`·`isNewer("0.5.8")=true`·`isNewer("0.5.9")=false`, 실제 GitHub 302 `Location` 941자(`release-assets.githubusercontent.com`)·서명 쿼리 817자·`downloadVerified` 9,991,559 B · 637 ms · `.part` 없음 · SHA/구조 일치 · 재시도 0회. 상세 값은 `docs/releases/v0.5.9.md`와 완료 보고에 기록.

## v0.5.8 — 2026-12-29

`versionCode 58`. **확인 기록 실패 2건 이상 인라인 다음 행동 caption + 취소 중 상태 형식화(취소하는 중…·진행률 동결·취소 소요 ms 진단·늦은 취소 시 설치 화면 미오픈) + 교차 패치(AUTH_HEADER 최소 1자 토큰 마스킹·빈 기록 렌더 필터 보존·storeVerifiedApk/.part 정리 재확인) + 심층 감사 수정** — 확인 기록에 실패가 2건 이상이면 각 실패 줄 아래에 분류별 다음 행동(`다음 행동: …`)을 caption으로 보여 주고(그 밖의 실패에는 `NEXT_OTHER`, 상세 다이얼로그에도 모든 실패의 다음 행동), `[다운로드 취소]`를 누른 뒤에는 결과가 올 때까지 진행률 콜백을 무시하고 `취소하는 중…` 상태를 유지하며 취소 소요 시간(ms)을 안내·진단에 남깁니다. 새 권한 0개(권한 2개 유지).

### 1. 확인 기록 실패 여러 건 인라인 다음 행동 (`UpdateHistory` · `MainActivity`)
- **`UpdateHistory.NEXT_OTHER` · `inlineAction(String/Record)` · `inlineCaption(Record)`**: 오프라인·HTTP 403·시간 초과는 기존 문장 그대로, 그 밖(HTTP 5xx·TLS·응답 형식·사유 없음)에는 `일시적인 오류일 수 있어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.`를 돌려줍니다. `inlineCaption`은 `다음 행동: …` 문구(성공·null은 빈 문자열). `nextAction`의 기존 의미(세 분류만)는 유지합니다.
- **`failureCount(List)` · `showInlineActions(List)`**: 보이는 필터 결과의 실패 수를 세어 2건 이상일 때만 인라인 caption을 켭니다.
- **`detailMessage` · `detailA11y`**: 모든 실패(그 밖 포함)에 `다음 행동` 절을 보여 주고, TalkBack 설명도 모든 실패에 `탭하여 오류 사유와 다음 행동을 자세히 봅니다`로 통일합니다.
- **`MainActivity.buildUpdateCard`**: 실패 줄(`if (!rec.ok)`) 아래 `Views.caption(card, inlineCaption(rec))`을 `op_text` 색·12dp 들여쓰기로 붙입니다(줄바꿈 허용, 360dp 1.15×에서 3줄 이내).

### 2. 취소 중 상태 형식화·진행률 동결·취소 소요 시간 (`UpdateProgress` · `UpdateCenter` · `MainActivity`)
- **`UpdateProgress.CANCEL_TEXT` · `cancelLine()`**: `취소하는 중…`. **`cancelDoneLine(ms)`**: `업데이트 다운로드를 취소했습니다 (124ms)`(ms 모르면 괄호 생략). **`cancelTooLateLine()`**: `다운로드가 이미 끝나 취소하지 못했습니다 — 받은 업데이트는 [업데이트 설치]에서 설치할 수 있습니다`. **`cancelOutcome(cancelRequested, ok, interrupted)`**: `CANCEL_NONE`/`CANCEL_DONE`/`CANCEL_TOO_LATE` 진리표. **`busyLineFor(canceling, done, total)`**: 취소 중이면 진행률 대신 `취소하는 중…`.
- **`UpdateCenter.downloadCanceling` · `cancelRequestedNanos` · `recordCancelElapsed` · `lastCancelMs` · `KEY_LAST_CANCEL_MS`**: `cancelDownload()`가 취소 시각(nanoTime)을 기록하고 `downloadCanceling=true`; 워커 `finally`가 `interrupted` 결과일 때 `UpdateHistory.elapsedSince`로 소요 ms를 계산해 prefs(`last_cancel_ms`)와 메모리에 남기고 `downloadCanceling=false`. `isDownloadCancelling()`이 이 상태를 돌려줍니다.
- **`MainActivity`**: `[다운로드 취소]` 뒤 진행률 콜백과 `onRetry`가 `updateCancelRequested`이면 무시(진행률 동결), busy 줄·버튼·TalkBack 설명이 모두 `취소하는 중…`/`업데이트 다운로드 취소하는 중`(비활성·alpha 0.45). 화면이 재생성돼도 `UpdateCenter.isDownloadCancelling()`으로 상태를 복원합니다. 취소 결과는 `cancelDoneLine(lastCancelMs)`로 ms 포함 안내, 취소를 눌렀지만 이미 성공한 경우(`CANCEL_TOO_LATE`)는 설치 화면을 자동으로 열지 않고 받아 둔 APK를 남깁니다. `updateCancelDownload`에서 취소가 거절되면(결과 전달 직전) 버튼이 잠기지 않게 플래그를 되돌립니다.
- **진단**: `UpdateHistory.diagnostics` 10인자 오버로드가 `다운로드 취소: 124ms` 줄을 `받아 둔 업데이트` 뒤·`설치 서명 키` 앞에 넣습니다(`cancelElapsedText(ms)`; 0·범위 밖은 생략, 9인자 호환).

### 3. 교차 패치 (PadFont v1.3.10 · PadCTS v1.3.13 · SmoothOS v0.5.2)
- **`UpdateHistory.maskTokens` AUTH_HEADER `{1,}`**: `Authorization`/`Proxy-Authorization`/`X-Api-Key`/`X-Auth-Token` 헤더 값의 최소 길이를 1자로 낮춰 4자 미만 값(`X-Api-Key: ab`, `X-Auth-Token: z`)도 `***`로 가립니다(멱등성 유지).
- **빈 기록 렌더 필터 보존**: `buildUpdateCard`가 `checkHistory`가 비었다고 기억한 `updateHistoryFilter`를 `FILTER_ALL`로 되돌리던 줄을 제거 — 명시적 `[기록 지우기]`(`clearUpdateHistory`)만 필터를 전체로 되돌립니다(저장·복원 유지).
- **`storeVerifiedApk`/`.part` 정리 재확인**: 무관한 `other.part`(오래된 것 포함)·`other.apk`·`other.apk.sha256`은 보존하고 `PayCal-*.part`만 6시간 지난 것 정리, `Error`(OOM 등)에도 `.part`·dest 미잔존, 대기 APK prefs 쓰기 `try/catch (RuntimeException)` 유지.
- **실제 GitHub 302 `Location`(서명 쿼리 ~941자) 통과 라이브 검증 유지**.

### 4. 발견·수정한 실제 버그 (파일 / 원인 / 영향 / 테스트)
1. **4자 미만 헤더 토큰이 마스킹을 빠져나감** (`UpdateHistory.AUTH_HEADER`): `{4,}` 때문에 `X-Api-Key: ab`·`X-Auth-Token: z`가 그대로 카드·진단에 노출됐습니다 → `{1,}`로 고치고 멱등성까지 고정했습니다. 테스트: `v058Audit`.
2. **취소 뒤에도 진행률 콜백이 `취소하는 중…`을 덮음** (`MainActivity`): 다운로드 콜백·재시도 안내가 취소 중에도 글자를 바꿔 취소가 진행 중인지 보이지 않았습니다 → 취소 중 콜백 무시·`busyLineFor`·재렌더 시 `cancelLine` 고정. 테스트: `v058Audit`.
3. **취소를 눌렀는데 이미 완료된 경우 자동으로 설치 화면이 열림** (`MainActivity.handleUpdateDownloadResult`): 결과 대기 중 취소를 누르고 그 사이 검증이 끝나면 `ok=true` 경로가 설치 화면을 열었습니다 → `cancelOutcome`의 `CANCEL_TOO_LATE`로 설치 화면을 열지 않고 받아 둔 APK 안내만 남깁니다. 테스트: `v058Audit`.
4. **화면 재생성 시 취소 중 상태 상실** (`MainActivity.onCreate`·`UpdateCenter`): 재생성 adopt가 `업데이트 내려받는 중…`으로 되돌리고 취소 버튼을 다시 활성화했습니다 → `downloadCanceling`을 `UpdateCenter`에 두고 `isDownloadCancelling()`으로 복원. 테스트: `v058Audit`.
5. **빈 기록 렌더가 기억한 필터를 지움** (`MainActivity.buildUpdateCard`): 기록이 잠시 비면(손상·초기화) 복원한 필터 선택이 전체로 초기화됐습니다 → 명시적 [기록 지우기]만 전체로 되돌립니다. 테스트: `v058Audit`.
6. **진행률 스로틀이 벽시계를 써서 시계 역행 시 멈춤** (`AppUpdater.downloadBytes`·`downloadAttempt`): `System.currentTimeMillis()` 차이가 음수가 되면 같은 퍼센트 구간에서 진행률이 더 이상 갱신되지 않았습니다 → 단조 시계(`nanoTime`)로 교체. 테스트: `v058Audit`.
7. **손상된 prefs에서 `[기록 지우기]`가 던질 수 있음** (`UpdateCenter.clearCheckHistory`): `edit().remove().apply()`를 가드 없이 호출 → `try/catch (RuntimeException)` 추가. 테스트: `v058Audit`.
8. **취소 중 TalkBack 설명이 비활성 버튼에 ‘업데이트 다운로드 취소’로 남음** (`MainActivity`) · **그 밖 실패의 상세 다이얼로그에 다음 행동이 없고 TalkBack 문구도 어긋남** (`UpdateHistory.detailMessage`·`detailA11y`) → 취소 중 `업데이트 다운로드 취소하는 중`, 모든 실패에 다음 행동 문장·안내. 테스트: `v058Audit`.

### 5. 저장·검증
- JVM 단위 테스트 기존 3,294 유지 + `v058Audit` 회귀 추가 — 총계는 완료 보고에 기록.
- 매니페스트 `versionCode 58` / `versionName 0.5.8`, `AppUpdater.USER_AGENT` `PayCal/0.5.8`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 55절, 6개 언어 README v0.5.8, `docs/releases/v0.5.8.md`.
- 릴리스 자산·SHA·커밋·태그·라이브 검증 값은 완료 보고와 `docs/releases/v0.5.8.md`에 실측으로 기록(용량 표기는 십진 KB/MB/GB/TB만 사용).

## v0.5.7 — 2026-12-29

`versionCode 57`. **다운로드 재시도 진행 안내(`다시 시도 1/2`)와 [다운로드 취소](워커 스레드 interrupt·`.part` 정리) + 위젯 5초 되돌리기 안내 만료 자동 재그리기·상태 줄 48dp 터치 + 교차 패치([진단 공유] 제목 `PayCal v0.5.7 진단`·본문 머리말·`공유 앱이 없어 복사했습니다` · `UpdateHistory` 토큰 마스킹 `maskTokens` 멱등성 · `시간 초과 (16초 예산)` 라벨) + 심층 감사 수정** — 업데이트를 다시 받는 동안 진행 줄에 `다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…`을 보여 주고, `[다운로드 취소]`는 다운로드 워커를 interrupt해 800 ms 재시도 대기를 즉시 깨우고 자기 `.part`만 지웁니다(이전 대기 APK 보존). 홈 화면 위젯은 5초 되돌리기 창이 닫히면 스스로 다시 그려 `탭하여 되돌리기`를 상태 안내로 되돌리고 상태 줄 터치 영역을 48dp로 넓혔습니다. 새 권한 0개(권한 2개 유지).

### 1. 다운로드 재시도 진행 안내 + [다운로드 취소]
- **`AppUpdater.RetryListener` · `downloadVerified(..., RetryListener)` · `downloadWithRetries(..., RetryListener)`**: 재시도 쉼 직전에 `onRetry(attempt, tries - 1)`(`다시 시도 1/2`)를 부르고, 시도 시작 전·리다이렉트 홉·본문 읽기 루프에서 `Thread.currentThread().isInterrupted()`를 확인해 취소 시 즉시 `interrupted`로 멈춥니다. `InterruptedException`이면 플래그를 복원하고 `interrupted`를 돌려줍니다. `isInterruptError(String)` 추가.
- **`UpdateProgress.retryLine(retry, totalRetries)`**: `다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…` (범위 밖 값은 1..total 보정).
- **`UpdateCenter.downloadThread`·`downloadCancelRequested`·`cancelDownload()`**: `[다운로드 취소]`가 워커 스레드를 `interrupt()`합니다(결과 전달 중이면 거절). 워커 `finally`에서 `Thread.interrupted()`로 플래그를 지우고 스레드 참조·취소 표시를 초기화합니다. `DownloadCallback.onRetry` 기본 메서드로 재시도 안내가 지금 화면(adopt 포함)의 콜백으로 전달됩니다.
- **`MainActivity`**: 다운로드 중 `[다운로드 취소]` 버튼(취소 후 `취소하는 중…` 비활성·alpha 0.45·contentDescription), `downloadCallback()`이 `onRetry`에서 진행 줄을 갱신, 취소로 끝나면 오류가 아니라 `업데이트 다운로드를 취소했습니다` 안내.

### 2. 위젯 되돌리기 안내 만료 처리 + 상태 줄 48dp
- **`PayWidget.undoRefreshDelayMs` · `shouldClearUndo`**: 5초 창이 닫히기까지 남은 시간과 스냅샷 정리 여부(시계 역행·시각 0 보호).
- **`PayCalWidget.scheduleUndoRefresh` · `expireUndoIfDue`**: 창이 닫히면 메인 `Handler`(≈5초)와 불정밀 `AlarmManager.set`(새 권한 없음)으로 앱 내부 리시버 `ACTION_UNDO_CHECK`를 깨워 `KEY_UNDO`·`KEY_UNDO_AT`·`KEY_UNDO_DATE`를 지우고 위젯을 다시 그립니다. `updateAll`·`updateOne`이 예약을 새로 겁니다. 새 탭이 들어오면 이전 예약은 새 시각으로 다시 잡힙니다.
- **`res/layout/widget_paycal.xml`**: `widget_status`에 `minHeight="48dp"`·`center_vertical`(48dp 터치 총 3곳: 버튼 2 + 상태 줄).

### 3. 교차 패치 (SmoothOS v0.5.1 · PadCTS v1.3.11 · PadFont v1.3.9)
- **[진단 공유] 템플릿**: `UpdateHistory.diagShareSubject(version)` = `PayCal v0.5.7 진단`, `diagShareBody(version, report, filter, records)` = 머리말 `PayCal v0.5.7 업데이트 진단 · 필터 선택: … · 최근 성공률` + 빈 줄 + 마스킹된 보고서, `filterStateLine`. `EXTRA_SUBJECT`로 제목을 보내고, 공유 앱이 없으면 `공유 앱이 없어 복사했습니다`(`shareFallbackMessage`).
- **토큰 마스킹**: `UpdateHistory.maskTokens` — GitHub 토큰(`ghp_`·`github_pat_`…), `Authorization`/`Proxy-Authorization`/`X-Api-Key`/`X-Auth-Token` 헤더 값, 홀로 나온 `Bearer <토큰>`, URL `user:pass@`, 비밀스러운 쿼리·폼 파라미터(`token`·`sig`·`X-Amz-Signature`·`X-Amz-Credential`·`key`·`password`…) 값만 `***`로 바꾸고 비밀 아닌 파라미터는 유지하며 멱등입니다. `cleanAndClip`(sanitizeError·sanitizeDetail·cleanLine)에 적용해 카드·저장 이력·진단·상세 어느 경로로도 자격 증명이 나가지 않습니다.
- **시간 초과 예산 라벨**: `UpdateHistory.timeoutBudgetLabel()` = `시간 초과 (16초 예산)` (`UpdateCheck.TOTAL_MS / 1000`에서 읽음). `failureLabel`·`reasonLabel`·`line`·`detailTitle`·카드 `확인 실패:`·진단 `마지막 확인` 줄에 적용하고, HTTP 403·HTTP 503 원문은 그대로 둡니다.
- **실제 GitHub 302 `Location`(서명 쿼리 ~943자) 통과 라이브 검증 유지**.

### 4. 발견·수정한 실제 버그 (파일 / 원인 / 영향 / 테스트)
1. **진행률 용량이 1024×1024 기준 MB로 표시됨** (`UpdateProgress.megabytes`): 카드의 APK 크기(`AppUpdater.formatBytes`, 십진 KB/MB)와 진행률 숫자가 서로 어긋났습니다(9.98 MB APK가 진행률에서 9.52 MB처럼 보임) → 십진 1,000,000 B = 1 MB로 바꿨습니다. 테스트: `v057Audit`.
2. **재시도 예산 부족이 마지막 네트워크 오류로 보고됨** (`AppUpdater.downloadWithRetries`): 남은 시간이 쉼보다 짧을 때 `HTTP 503` 같은 마지막 오류를 돌려줘 사용자가 예산 소진을 알 수 없었습니다 → 항상 `download timeout`으로 끝냅니다. 테스트: `v057Audit` 로컬 503 서버(≈100ms 예산).
3. **되돌리기 안내가 5초 뒤에도 남음** (`PayCalWidget`·`WidgetActionReceiver`): 위젯이 다음 갱신(최대 30분)까지 `탭하여 되돌리기`를 그대로 보여 주고 상태 줄 터치 영역이 글자 높이뿐이었습니다 → 만료 자동 재그리기 예약(Handler + 불정밀 Alarm)과 48dp 터치.
4. **저장된 확인 기록·진단의 오류 사유에 자격 증명이 그대로 남을 수 있음** (`UpdateHistory`): 예외 메시지에 GitHub 토큰·Authorization 헤더·URL 자격 증명·비밀 쿼리 파라미터가 섞이면 카드·클립보드·공유로 노출됐습니다 → `maskTokens`를 정리 공통부에 적용하고 멱등성을 고정했습니다. 테스트: `v057Audit`(12종 마스킹·멱등·경로 4곳).
5. **대기 중 취소 시 시계 역행으로 유효한 되돌리기를 지울 수 있음** (`PayWidget.shouldClearUndo`): 시계가 뒤로 가면 `undoAvailable`이 거짓이 되어 만료 처리로 스냅샷을 지웠습니다 → `now < undoAt`이면 지우지 않습니다. 테스트: `v057Audit`.
6. **다운로드 워커가 interrupt 플래그를 들고 재사용될 수 있음** (`UpdateCenter`): 취소 후 단일 스레드 풀 작업이 interrupt 상태로 남으면 다음 작업이 바로 중단될 수 있었습니다 → 워커 `finally`에서 `Thread.interrupted()`로 지우고 같은 스레드에서 다음 작업의 플래그가 clear임을 테스트로 고정했습니다.
7. **시간 초과 기록이 원인 예산 없이 `timeout`으로만 표시됨** (`UpdateHistory`): `(16초 예산)` 라벨을 기록 줄·상세 제목·카드·진단에 붙였습니다. 테스트: `v057Audit`.

### 5. 저장·검증
- JVM 단위 테스트 3,264 유지 + `v057Audit` 회귀 추가(완료 보고에 총계 기록).
- 매니페스트 `versionCode 57` / `versionName 0.5.7`, `AppUpdater.USER_AGENT` `PayCal/0.5.7`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 54절, 6개 언어 README v0.5.7, `docs/releases/v0.5.7.md`.
- 릴리스 자산·SHA·커밋·태그·라이브 검증 값은 완료 보고와 `docs/releases/v0.5.7.md`에 실측으로 기록(용량 표기는 십진 KB/MB/GB/TB만 사용).

## v0.5.6 — 2026-12-29

`versionCode 56`. **업데이트 다운로드 재시도(최대 3회·800/1,600 ms)·`.part` 안전 정리·선언 Content-Length 64 MB 사전 거부·short read 재시도·ENOSPC 즉시 중단·다운로드 전체 시간 예산 3분 + 확인 기록 요약(건수 배지·최근 성공률)을 진단 본문에 반영·소요 ms 단조 시계 + 교차 패치(UpdateCheck 시계 뺄셈 오버플로·나노초 경계·소켓 누수·Error 뒤 .part 정리) + 심층 감사 수정** — 업데이트 APK를 `cache/updates/PayCal-<버전>.apk.part`로 스트리밍하며 실패하면 800 ms → 1,600 ms 쉬고 최대 3회 다시 받습니다. 선언된 `Content-Length`가 64 MB를 넘으면 읽기 전에 거부하고, `short read`는 재시도하며, 저장 공간 부족(ENOSPC)은 첫 실패에서 멈춥니다. 다운로드 한 번은 3분 예산 안에서만 진행합니다. `[진단 복사]`·`[진단 공유]` 본문에 `확인 요약: 전체 3 · 성공 2 · 실패 1 · 최근 3건 중 성공 2건 (67%)` 줄이 추가됩니다. 새 권한 0개(권한 2개 유지).

### 1. 다운로드 재시도 · `.part` 정리 · 전체 시간 예산
- **`AppUpdater.downloadWithRetries` · `DownloadResult` · `Sleeper` · `PartOpener`**: 최대 `DOWNLOAD_MAX_TRIES`(3)회 시도, 실패 뒤 `downloadRetryPauseMs`(800 ms → 1,600 ms, 60초 상한), 재시도 때 진행률 `(0, -1)` 초기화. `isSpaceFailure`(ENOSPC) 즉시 중단, `isRetryableDownloadError`(5xx·408/429·short read·stalled·timeout·network만 재시도, 4xx·64 MB·크기/체크섬/무결성·정책·rename은 최종 실패).
- **`AppUpdater.downloadVerified` · `downloadAttempt`**: `.part`에 `CREATE_NEW` 배타 생성으로 스트리밍, 선언 `Content-Length` 64 MB(`MAX_APK_BYTES` 상향) 사전 거부, 자산 크기 불일치 거부, `short read N/M` 재시도, `fileMatchesSha256`·`apkFileIntact` 통과 뒤에만 rename·`cleanupStaleApks`. `stored` 플래그 + `finally`로 `Error` 뒤에도 `.part` 삭제.
- **`AppUpdater.openFollowingRedirects`**: 수동 5홉·홉마다 `isAllowedDownloadUrl`, 모든 비-반환 경로에서 `conn.disconnect()`(소켓 누수 방지). `DOWNLOAD_TOTAL_MS = 180_000`·`downloadDeadline(startNanos)`·`UpdateCheck.expired`로 읽기 사이 예산 확인(`download timeout`).
- **`UpdateCenter.downloadAndVerify`**: APK를 메모리로 받지 않고 `downloadVerified` 경유. `.sha256` 자산·API `digest`를 먼저 `reconcileSha`로 대조(`update_sha_failed`), `SHA-256 mismatch` → `update_sha_failed`, 그 밖 → `update_download_failed`. 대기 APK prefs 쓰기 실패를 정직하게 실패로 보고. `MainActivity`는 ENOSPC에 `저장 공간이 부족합니다 — 불필요한 파일을 정리한 뒤 다시 시도하세요`.

### 2. 확인 기록 요약을 진단에 + 소요 ms
- **`UpdateHistory.historySummary(List<Record>)`**: `전체 3 · 성공 2 · 실패 1 · 최근 3건 중 성공 2건 (67%)` — 최신 3건만 세고 `chipLabel`·`summaryLine`과 같은 범위.
- **`UpdateHistory.diagnostics` 9인자 오버로드**: `확인 요약: …` 줄을 `설치 서명 키` 뒤·`확인 기록` 앞에 추가(빈 요약은 생략, 8인자 호환). `MainActivity.buildUpdateDiagnostics`가 `historySummary(histRecords)`를 넘겨 `[진단 복사]`·`[진단 공유]` 본문에 포함.
- **`UpdateHistory.elapsedSince`**: `System.nanoTime()` 단조 시계로 확인 소요 ms 측정(`UpdateCenter.startCheck`의 성공·실패·Throwable 3경로) — 벽시계 변경에 흔들리지 않음.

### 3. 교차 패치 · 발견·수정한 실제 버그
- **`UpdateCheck.remainingMs`/`hopTimeout`/`expired`**: 뺄셈 오버플로(deadline > now)를 예산 충분으로 처리, `expired`는 나노초 정확 판단(1ns 전은 아님).
- **`UpdateHistory.parse`**: `ms`·`at`은 JSON 정수(`Long`)만 인정(소수·지수 거부).
- 다운로드 성공 뒤 prefs 쓰기 예외를 다운로드 실패로 뒤집던 문제, 벽시계 소요 시간 측정, `expired` 1ms 미만 절삭, drip 다운로드 무한 지연, 메모리 전체 다운로드·크기 미확인, `Error` 뒤 `.part` 잔존, 리다이렉트 예외 시 소켓 누수를 수정했습니다.

### 4. 저장·검증
- JVM 단위 테스트 **3,264/3,264 PASS** (기존 3,224 유지 + `v056Audit` 회귀 40개).
- 매니페스트 `versionCode 56` / `versionName 0.5.6`, `AppUpdater.USER_AGENT` `PayCal/0.5.6`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 53절, 6개 언어 README v0.5.6, `docs/releases/v0.5.6.md`.
- 릴리스 자산 `PayCal-0.5.6.apk` **9,983,212 bytes = 9.98 MB** (십진, 9,983.21 KB) · SHA-256 `a9fcb1edcba372bba8b023bd58165483d8e34edbe1faa8edb1d9ace6b9c0bfbd` + `.sha256` 83 B (GitHub Releases `Latest`, 릴리스 id `502320471`). 라이브 확인: `fetchLatest()` → `v0.5.6`(935 ms, 16초 예산 안)·실제 GitHub 302 `Location` **943자**(`release-assets.githubusercontent.com`) 통과, `downloadVerified` 9,983,212 B·414 ms·`partLeft=false`·`apkIntact=true`·SHA 일치, `historySummary=전체 3 · 성공 1 · 실패 2 · 최근 3건 중 성공 1건 (33%)`·9인자 진단 `확인 요약` 줄 확인. 상세는 `docs/releases/v0.5.6.md`(십진 KB/MB/GB/TB만 사용).

## v0.5.5 — 2026-12-29

`versionCode 55`. **확인 기록 필터 칩 건수 배지·최근 성공률 한 줄·실패 시 원탭 [다시 확인]과 다음 행동 안내 + 교차 패치(httpStatus 단어 경계·HTTP 우선 분류·isHostOnlyOffline 구분자-only·hopTimeout 올림 오버플로) + 심층 감사 수정** — 필터 칩에 `전체 3 · 성공 2 · 실패 1` 건수 배지와 TalkBack 선택 상태를 넣고, 최근 3건의 성공률을 `최근 3건 중 성공 2건 (67%)` 한 줄로 요약합니다. 필터 결과에 실패가 보이면 그 실패의 다음 행동 안내(오프라인 · HTTP 403 · 시간 초과)를 카드에 바로 보여 주고 원탭 `[다시 확인]` 버튼을 둡니다(진행 중 비활성). 새 권한 0개(권한 2개 유지).

### 1. 확인 기록 강화
- **`UpdateHistory.count` · `chipLabel` · `chipDesc`**: 필터 칩 글자 `전체 N`·`성공 N`·`실패 N`과 TalkBack 설명(`전체 3 필터, 선택됨`). `MainActivity` 필터 칩은 `setSelected(active)` + `chipDesc`를 쓰고, 360dp/1.15× 폭 예산(칩 3개 합 ≤ 카드 안쪽 296dp)을 테스트로 고정했습니다.
- **`UpdateHistory.summaryLine(List<Record>)`**: 최근 3건의 성공률 한 줄 `최근 N건 중 성공 M건 (K%)`(반올림 1/3→33%, 2/3→67%, null·빈 기록은 빈 문자열, 최대 3건).
- **`UpdateHistory.newestFailure(List<Record>)`**: 보이는 필터 결과에서 가장 최근 실패 기록을 찾습니다. `MainActivity.buildUpdateCard`는 그 실패의 `nextAction`을 `Views.callout`으로 보여 주고, 별도 줄에 `[다시 확인]` 버튼(확인·다운로드 진행 중이면 비활성·alpha 0.45)을 둡니다. 마지막 확인은 실패인데 기록 쓰기가 실패해 묵은 성공이 앞에 있거나 필터에 가려져도 마지막 오류로 다음 행동을 한 번 더 계산합니다.

### 2. 교차 패치
- **`UpdateHistory.httpStatus`(SmoothOS v0.4.9 · PadCTS v1.3.10 · NextStop v0.1.29)**: 단어 경계의 `HTTP 400~599`만 읽습니다 — `myhttp 500`·`myhttp 403` 거부(`isWordChar`).
- **HTTP 우선 분류**: `failureKind`가 403이 아닌 HTTP 상태(`HTTP 500 / timed out`·`redirect HTTP 404 / timeout`)도 오프라인·시간 초과보다 먼저 `KIND_OTHER`로 분류합니다 — 예전에는 시간 초과로 흘러 잘못된 `NEXT_TIMEOUT` 안내가 붙었습니다.
- **`isHostOnlyOffline`**: 실제 GitHub 호스트가 하나도 없는 구분자-only 문자열(`/` · `,` · `/ , /` · `; |`)을 오프라인으로 보지 않습니다.
- **`UpdateCheck.hopTimeout(int wait, long deadlineNanos, long nowNanos)`**: 마감·지금 나노초에서 남은 예산을 몫과 나머지 올림으로 계산해 `leftNanos + 999999` 오버플로를 막고 1ms 미만 남으면 1ms로 올림합니다(`NO_DEADLINE` 지원, 기존 `hopTimeoutMs`·`remainingMs` 유지).

### 3. 발견·수정한 실제 버그
1. **조용한 자동 확인이 진행 중인 수동 확인 콜백을 가로챔** (`UpdateCenter.startCheck`): `!CHECK.begin(cb)`에서 `adoptable=false`인 조용한 확인도 `CHECK.adopt(cb)`로 수동 확인의 콜백을 바꿔 화면이 "확인 중…"에 갇힐 수 있었습니다 → `adoptable=true`일 때만 콜백을 넘겨받고 조용한 확인은 건너뜁니다. 테스트: `v055Audit` 소스 계약.
2. **확인·다운로드 작업 큐 거절·메인 루퍼 게시 실패 시 슬롯이 영구 잠금** (`UpdateCenter.startCheck` · `downloadAndVerify` · `deliver`): `CHECK_NET.execute`/`NET.execute`가 RuntimeException을 던지거나 `MAIN.post`가 실패하면 슬롯이 RUNNING/DELIVERING에 남아 버튼이 계속 잠겼습니다 → try/catch로 슬롯을 되돌리고 실패를 전달합니다. 테스트: `v055Audit` 소스 계약.
3. **손상된 prefs 파일에서 UPDATE 카드가 죽을 수 있던 쓰기** (`UpdateCenter.available` 정리 쓰기·`setWaitingInstallPermission`·`snoozeVersion`·`setPopupEnabled`·`pendingApk` 정리 쓰기 2곳): 카드 렌더 경로에서 RuntimeException 가드가 없었습니다 → 전부 try/catch RuntimeException으로 가드하고, 성공 확인의 기록 쓰기가 실패해도 성공 결과를 실패로 뒤집지 않습니다. 테스트: `v055Audit` 소스 계약.
4. **기록이 비었을 때 남은 필터가 다음 기록(특히 실패)을 숨김** (`MainActivity.buildUpdateCard`): 상태 복원·비정상 경로로 필터가 성공/실패에 남아 있는데 기록이 비면 칩이 사라져 되돌릴 수 없었습니다 → `checkHistory.isEmpty()`이면 `updateHistoryFilter`를 전체로 되돌립니다. 테스트: `v055Audit` 소스 계약.
5. **확인 실패 안내 문구에 제어 문자·줄바꿈 원문 노출** (`MainActivity.onUpdateCheckClick`·`onUpdateInstallClick`·`handleAdoptedCheckResult`·`handleUpdateDownloadResult`): 예외 메시지를 정제 없이 `updateNotice`에 넣었습니다 → `updateErrorText`(`UpdateHistory.sanitizeError`, 빈 값 "알 수 없는 오류")로 정제합니다. 테스트: `v055Audit` 소스 계약.
6. **재생성 직후 `adoptCheck`/`adoptDownload`가 거절되면 busy 플래그가 영구 유지** (`MainActivity.onCreate`): `isCheckInFlight()` 확인과 adopt 사이에 작업이 끝나면 반환값을 무시해 "확인 중…"에 머물렀습니다 → 반환값이 false면 busy 플래그를 되돌립니다. 테스트: `v055Audit` 소스 계약.
7. **`httpStatus`가 `myhttp 500`을 HTTP 500으로 오인** · **HTTP 500 + timeout이 시간 초과로 분류**: 위 교차 패치 참고. 테스트: `v055Audit`.

### 4. 저장·검증
- JVM 단위 테스트 **3,224/3,224 PASS** (기존 3,200 유지 + `v055Audit` 회귀 24개).
- 매니페스트 `versionCode 55` / `versionName 0.5.5`, `AppUpdater.USER_AGENT` `PayCal/0.5.5`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 52절, 6개 언어 README v0.5.5, `docs/releases/v0.5.5.md`.
- 릴리스 자산 `PayCal-0.5.5.apk` **9,979,116 bytes = 9.98 MB** (십진, 9,979.12 KB) · SHA-256 `282ec210009e50c8a240fdbbfb6ef894bdf6ad7832e70e20eef90b4db3e03974` + `.sha256` 83 B (GitHub Releases `Latest`, 릴리스 id `502292707`). 라이브 확인: `fetchLatest()` → `v0.5.5`, 실제 GitHub 302 `Location` **941자**(`release-assets.githubusercontent.com`) 통과·다운로드 9,979,116 B·API digest·`.sha256` 일치, 확인 751ms(16초 예산 안)·지난 마감 0ms `timeout`. 상세는 `docs/releases/v0.5.5.md`(십진 KB/MB/GB/TB만 사용).

## v0.5.4 — 2026-12-29

`versionCode 54`. **확인 기록 접이식(최근 1줄 + [자세히 보기])·실패 줄 탭 오류 사유 전문 다이얼로그·실패별 다음 행동 안내 + 교차 패치(업데이트 확인 16초 시간 예산·아코디언 고아 pref 정리·digest/.sha256 불일치 거부) + 심층 감사 수정** — 업데이트 카드의 확인 기록이 **최근 1줄**만 보이고 `[자세히 보기]`로 최근 3줄을 펼치며, **실패한 줄을 탭하면** 앱 안 다이얼로그로 **오류 사유 전문**과 실패별 **다음 행동 안내**(오프라인 · HTTP 403 · 시간 초과)를 보여 줍니다. 업데이트 확인 한 번의 전체 시간은 **16초 예산**(`UpdateCheck.TOTAL_MS`)으로 묶어 응답 없는 망에서도 API 시도 + 웹 폴백이 오래 잠기지 않습니다(새 권한 0개·권한 2개 유지).

### 1. 확인 기록 접이식 · 실패 줄 상세 다이얼로그
- **`UpdateHistory.visibleRecords(shown, expanded)` · `collapsible(shown)` · `toggleLabel(expanded)`**: 접힘이면 최근 1줄, 펼침이면 최대 3건. 필터 결과가 2건 이상일 때만 `[자세히 보기]`/`[접기]` 버튼. 펼침 상태는 ui prefs `open.update_history`(기록이 비면 함께 정리).
- **`UpdateHistory.Record.detail` · `MAX_DETAIL_CHARS = 400` · `sanitizeDetail`**: 상세 다이얼로그용 **오류 사유 전문**을 카드용 120자 요약과 따로 저장(옛 기록은 `error`에서 채움, JSON `detail`).
- **`UpdateHistory.failureKind` · `failureLabel` · `nextAction` · `detailTitle` · `detailMessage` · `detailA11y`**: 오프라인 → `인터넷 연결을 확인한 뒤 [업데이트 확인]을 다시 눌러 주세요.` · HTTP 403 → `GitHub 요청 한도일 수 있어요. 15분 뒤 다시 확인하거나 [릴리스 페이지 열기]로 직접 받아 주세요.` · 시간 초과 → `네트워크가 느려요. 연결을 확인한 뒤 [업데이트 확인]을 다시 눌러 주세요.` 그 밖의 사유는 안내 없음.
- **`Views.historyTap(row, a11y, onClick)`**: 실패 줄을 48dp 터치 영역·리플·`›` 표시·TalkBack 설명이 붙은 탭 가능한 행으로 바꾸고 `showCheckDetail` 다이얼로그를 연다.

### 2. 교차 패치 — 16초 시간 예산 · 아코디언 pref 정리 · digest/.sha256 불일치 거부
- **`UpdateCheck`(SmoothOS v0.4.8)**: `TOTAL_MS = 16000` · `deadline(startNanos)` · `remainingMs` · `expired` · `hopTimeoutMs(configured, remaining)`(남은 예산이 0이면 연결을 열지 않음). `AppUpdater.fetchLatestFromUrls/fetchLatestApi/fetchLatestTag`가 홉마다 `min(TIMEOUT_MS, 남은 예산)`을 connect/read 제한 시간으로 쓰고, `readText`·`readHtmlTagWithin`이 읽기 사이에 마감을 확인한다. 확인 슬롯(`SingleFlight`)은 콜백 한 자리(`MAX_QUEUED_CALLBACKS = 1`)만 들고 마지막 화면이 대신한다.
- **`AccordionPrefs`(PadFont v1.3.7·PadCTS v1.3.8)**: 허용 목록(`KEYS` — `Views.disclosure` 7곳 + `update_history`) 밖의 `open.*`·모든 `help.*`·Boolean이 아닌 손상 값만 골라 `MainActivity.cleanOrphanAccordionPrefs()`가 시작 시 1회 정리. `Views.disclosure`는 가드된 `getAll()` 스냅샷(`prefSnapshot`) + `AccordionPrefs.bool`로 읽는다.
- **체크섬 불일치 거부 확인**: `.sha256` 자산과 API `digest`가 둘 다 있을 때 다르면 `AppUpdater.reconcileSha`가 null을 돌려 `downloadAndVerify`가 `update_sha_failed`로 멈춘다 — 회귀 테스트로 고정.

### 3. 발견·수정한 실제 버그
1. **마지막 확인이 실패해도 예전 성공이 남긴 `latest`로 "최신 버전입니다"를 표시** (`MainActivity.buildUpdateCard`): 확인 실패 뒤 `latest_version`이 남아 있으면 `확인 실패` 줄 대신 `최신 버전입니다 (v0.5.4)`가 보였습니다 → `lastCheckOk`를 먼저 보고 실패면 정제한 사유(`알 수 없는 오류` 대체)를 보여 줍니다. 테스트: `v054Audit` 소스 계약·분기.
2. **설정 묶음 요약이 확인 실패 뒤에도 "최신"으로 표시** (`MainActivity.settingsGroupSubtitle` · `SettingsGroups.updateFailedSubtitle`): 실패 시 `v0.5.4 · 확인 실패`.
3. **확인 기록 접이식 펼침 상태 pref가 기록을 지워도 남음** → 기록이 비면 `open.update_history`를 제거.
4. **응답 없는 망에서 확인 한 번이 최악 약 80초까지 걸릴 수 있던 문제** (`AppUpdater` 홉별 8초 제한 × 최대 10홉): 전체 16초 예산 `UpdateCheck.TOTAL_MS`와 홉별 남은 예산 축소·본문 읽기 예산 확인으로 고정.
5. **한 홉의 `timeout` 0 전달 위험**: 예산이 떨어졌을 때 `setConnectTimeout(0)`(무한 대기)을 넘기지 않고 연결 전에 `timeout`으로 멈춥니다.

### 4. 저장·검증
- JVM 단위 테스트 **3,200/3,200 PASS** (기존 3,152 유지 + `v054Audit` 회귀 48개).
- 매니페스트 `versionCode 54` / `versionName 0.5.4`, `AppUpdater.USER_AGENT` `PayCal/0.5.4`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 51절, 6개 언어 README v0.5.4, `docs/releases/v0.5.4.md`.
- 릴리스 자산 `PayCal-0.5.4.apk` **9,979,116 bytes = 9.98 MB** (십진, 9,979.12 KB) · SHA-256 `4d28e733181ffd25e956612c51f3e3e434098546e8a375a951c67ee2b41d858c` + `.sha256` 83 B (GitHub Releases `Latest`, 릴리스 id `502255677`). 라이브 확인: `fetchLatest()` → `v0.5.4`, 실제 GitHub 302 `Location` **955자**(`release-assets.githubusercontent.com`) 통과·다운로드 9,979,116 B·API digest·`.sha256` 일치, 확인 724ms(16초 예산 안)·지난 마감 0ms `timeout`. 상세는 `docs/releases/v0.5.4.md`(십진 KB/MB/GB/TB만 사용).

## v0.5.3 — 2026-12-29

`versionCode 53`. **위젯 5초 되돌리기(Undo)·전월 대비 양수/음수 단색 강조·진단 기기 줄 + 교차 패치(digest 알고리즘 엄격 검증·JSON 깊이 64·확인 슬롯 가드) + 심층 감사 수정** — 홈 화면 위젯에서 [정상]/[휴무]를 누른 직후 5초 동안 상태 줄(`탭하여 되돌리기 · …`)을 누르면 방금 기록을 되돌립니다(새 권한 0개). 넓은 위젯의 전월 대비 1줄은 증감 방향에 따라 늘면 `op_success`·줄면 `op_danger` 단색으로 강조하고(그라데이션 0%), 진단 본문에 `기기: Android 15 · versionCode 53 · ko-KR` 한 줄을 더했습니다. GitHub API 자산 `digest`는 `sha256:` 또는 64-hex만 인정하고 `sha512:`·`md5:`를 거부합니다. 기존 기능·데이터·권한 2개·v3 전용 서명·순수 `#FFFFFF`/`#000000` 단색 배경·크리스탈 유리 하단바는 그대로입니다.

### 1. 위젯 5초 되돌리기(Undo) · 전월 대비 색 강조 · 진단 기기 줄
- **`PayWidget.ACTION_UNDO`·`UNDO_WINDOW_MS = 5000`·`undoAvailable(undoAt, now, undoDate, today)`**: [정상]/[휴무] 탭 후 5초 안, 같은 날의 기록만 되돌릴 수 있습니다(시계 역행·자정 넘김·경계 5000ms 거절).
- **`PayWidget.handleTap` → `TapResult.undo` · `encodeUndo`/`decodeUndo` · `handleUndo` · `UndoResult`**: 성공한 탭의 `HomeCalendar.Undo`를 JSON으로 위젯 prefs(`undo_payload`·`undo_at`·`undo_date`)에 남기고, 상태 줄을 누르면 `HomeCalendar.undo`의 경합 보호를 그대로 거쳐 되돌립니다. `decodeUndo`는 타입·정수 범위(0~2879분·휴게 0~1440)·id 글자·2KB 상한을 검증해 손상 값을 거절합니다.
- **`PayWidget.model(..., boolean undoReady)`·`Model.canUndo`**: 5초 안이고 방금 탭 안내가 떠 있을 때만 상태 줄 맨 앞에 `탭하여 되돌리기 · ` 안내를 붙이고 TalkBack 문장에도 포함합니다.
- **`PayCalWidget`**: `loadModel`이 같은 `wPrefs.getAll()` 스냅샷에서 되돌리기 상태를 읽어 `canUndo`일 때만 `widget_status`에 `ACTION_UNDO` PendingIntent(요청 코드 4)를 겁니다. `buildViews`는 `widget_compare` 글자색을 `compareSign`에 따라 `op_success`/`op_danger`/`op_text_secondary`로 칠합니다(부호 글자 유지, 대비 라이트 5.34/6.54·다크 11.53/9.20).
- **`MonthCompare.Summary.direction()`**: +1(늘음)·-1(줄음)·0(같음·기록 없음) — 실수령 증감 우선, 같으면 연장·특근·근무일의 첫 변동 부호.
- **`WidgetActionReceiver`**: `ACTION_UNDO` 처리(`applyUndo`) — 성공 시 데이터 저장·dirty 표시·중복 탭 시계 해제·대기 목록(`pending_undo`) 추가·내부 브로드캐스트, 실패 시 스냅샷 삭제. 바뀐 탭에만 `KEY_LAST_TAP_MS`를 적습니다.
- **`UpdateHistory.environmentLine`·8인자 `diagnostics` · `UpdateCenter.currentVersionCode`**: 진단 본문에 `기기: Android … · versionCode … · 언어` 한 줄(앱 줄 바로 아래). 7인자 `diagnostics`는 그대로 호환됩니다.

### 2. 교차 패치 — digest 엄격 검증 · JSON 깊이 64 · 확인 슬롯 가드
- **`AppUpdater.sha256Digest` (PadFont v1.3.6·PadRemote v0.1.25·NextStop v0.1.27)**: `sha256:<64 hex>` 또는 맨 64-hex만 소문자 64-hex로 정규화하고 `sha512:`·`md5:`·길이/문자 오류는 null로 거부합니다. `parseReleaseJson`은 자산 `digest`를 이 값으로만 저장(아니면 `""`)하고, `expectedSha`도 이 헬퍼만 씁니다.
- **JSON 중첩 깊이 64**: `Json.Parser.MAX_DEPTH`와 `AppUpdater.JsonParser.MAX_JSON_DEPTH`가 65단계부터 예외로 거절해 `StackOverflowError`를 막습니다(회귀 테스트로 64 허용·65 거절·적대적 10만 중첩 확인).
- **`UpdateCenter.startCheck` 실패 경로**: `!r.ok` 실패 기록 쓰기와 `catch (Throwable)` 실패 기록 쓰기 모두 `RuntimeException`을 삼켜 `CHECK.complete()`가 항상 실행됩니다 — 손상된 prefs로 확인 슬롯이 영구히 잠기지 않습니다.

### 3. 발견·수정한 실제 버그
1. **`MainActivity.mergePendingWidgetChanges`가 위젯 되돌리기(Undo) deletions를 되살림**: 화면이 들고 있던 옛 사본에 위젯이 더한 기록이 남아 있으면 다이얼로그 저장 때 다시 저장해 되돌린 기록을 되살렸습니다 → 위젯이 성공한 되돌리기를 `pending_undo`에 남기고, 합치기 전에 `HomeCalendar.undo`로 적용한 뒤 지웁니다(`reloadIfWidgetChanged`도 전체 재읽기 때 비움). 테스트: `v053Audit` 대기 목록 왕복·상한·손상 + 소스 계약.
2. **`WidgetActionReceiver`가 실패·거절 탭에도 5초 중복 탭 시계를 걸었음**: 기록이 바뀌지 않은 탭 뒤 5초 동안 정상 탭이 "방금 눌렀습니다"로 막혔습니다 → `res.changed`인 탭에만 `KEY_LAST_TAP_MS` 기록. 테스트: 소스 계약 + `handleTap` 실패 결과.
3. **되돌린 뒤에도 5초 동안 같은 버튼이 막힘**: undo 성공 시 `KEY_LAST_TAP_MS`를 0으로 풀어 바로 다시 기록할 수 있게 했습니다. 테스트: 소스 계약.
4. **위젯 prefs의 손상된 되돌리기 스냅샷을 검증 없이 적용할 수 있던 경로**: `decodeUndo`가 비객체·타입 불일치·소수·범위 밖 정수·허용 밖 id·2KB 초과를 거절합니다. 테스트: `v053Audit` 손상 입력 10종.
5. **digest 알고리즘 검증 부재**: `sha512:`·`md5:` 등 비-SHA-256 digest를 명시적으로 거부하는 `sha256Digest`를 한 곳에서 쓰도록 통일했습니다. 테스트: 허용/거절 경계 + `parseReleaseJson`·`expectedSha` 회귀.

### 4. 저장·검증
- JVM 단위 테스트 **3,152/3,152 PASS** (기존 3,111 유지 + `v053Audit` 회귀 41개).
- 매니페스트 `versionCode 53` / `versionName 0.5.3`, `AppUpdater.USER_AGENT` `PayCal/0.5.3`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 50절, 6개 언어 README v0.5.3, `docs/releases/v0.5.3.md`.
- 릴리스 자산 `PayCal-0.5.3.apk` **9,970,924 bytes = 9.97 MB** (십진, 9,970.92 KB) · SHA-256 `a3c5c48a699c1a47d4138b0a19f72579c303eb1e76c1a686d0899c6d1c96632e` + `.sha256` 83 B (GitHub Releases `Latest`). 라이브 확인: `fetchLatest()` → `v0.5.3`, 실제 GitHub 302 `Location` **943자**(`release-assets.githubusercontent.com`) 통과·다운로드 9,970,924 B·API digest·`.sha256` 일치. 용량은 십진 `KB`/`MB`/`GB`/`TB`만 사용.

## v0.5.2 — 2026-12-29

`versionCode 52`. **위젯 갱신 시각·넓은 위젯 전월 대비 한 줄 + 확인 기록 성공/실패 필터·진단 공유 + 교차 패치(api.github.com releases 제한·타입 안전 pref 읽기) + 심층 감사 수정** — 홈 화면 위젯에 마지막 갱신 시각(`12/29 18:45 갱신`)이 표시되고, 넓은 위젯(4×2 등)에 전월 대비 1줄 요약(`MonthCompare` — 예: `전월 +124,500원 (+6.4%)`)이 붙습니다. 업데이트 카드에는 `[진단 복사]` 옆에 OS 공유 시트로 진단을 보내는 `[진단 공유]`(실패 시 클립보드 폴백, 새 권한 0개)와 확인 기록 성공/실패 필터 칩(전체·성공·실패·개수)을 추가했습니다. `api.github.com` 다운로드 경로는 이 저장소의 `releases`만 허용하고, 모든 설정 읽기가 `SafePrefs` 타입 검사를 거칩니다. 기존 기능·데이터·권한 2개·v3 전용 서명·순수 `#FFFFFF`/`#000000` 단색 배경·크리스탈 유리 하단바는 그대로입니다.

### 1. 위젯 갱신 시각 · 넓은 위젯 전월 대비 1줄
- **`PayWidget.Model.updated` · `updatedLabel(today, nowMs, zone)`**: `M/d HH:mm 갱신` 표시(예: `12/29 18:45 갱신`). `nowMs`가 0 이하이거나 2100년 이후면 시:분 없이 날짜만. 시간대를 지정하는 6인자 `model(..., ZoneId)`를 추가하고 기존 5인자는 `ZoneId.systemDefault()`로 위임합니다.
- **`MonthCompare.shortLine(Summary)` · `widgetLine(...)` · `SHORT_SAME = "전월과 같음"`**: 위젯·홈 월 띠용 짧은 전월 한 줄 — `전월 +124,500원 (+6.4%)` / `전월 실수령 같음 · 연장 +2시간` / `전월과 같음` / `지난달 기록 없음`. 실수령이 바뀌면 금액·증감률만, 실수령이 같으면 첫 번째로 바뀐 항목 하나만 덧붙입니다. `HomeCalendar.monthStrip`도 `shortLine`을 공유합니다.
- **`PayWidget.Model.compare`·`a11y`·`a11yCompact`**: 전월 계산은 이번 달과 같은 `PayCalculator`·`PayAdjustment.monthKey`로 바로 전 달을 계산합니다. `a11yCompact`에 갱신 시각, `a11y`에 전월 대비 한 줄까지 포함합니다.
- **`res/layout/widget_paycal.xml`**: `widget_compare`(11sp, 넓은 위젯 전용)·`widget_updated`(10sp, 두 레이아웃 모두) 추가 — `singleLine` + `ellipsize=end`, 기본 문자열 `widget_compare_default`·`widget_updated_default`. `PayCalWidget.buildViews`가 좁은 위젯에서 `widget_compare`를 `View.GONE`으로 숨깁니다.

### 2. 진단 공유 · 확인 기록 성공/실패 필터
- **`MainActivity.buildUpdateDiagnostics()`**: `[진단 복사]`·`[진단 공유]` 공통 진단 본문(필터와 무관하게 확인 기록 전체 3줄).
- **[진단 공유] (`shareUpdateDiagnostics`)**: `Intent.ACTION_SEND` `text/plain` + `Intent.createChooser` — 새 권한 0개·`<queries>` 없음. 공유 화면을 열지 못하면(`RuntimeException`) 클립보드로 대신하고 `UpdateHistory.shareFallbackMessage(copied)` 안내 토스트.
- **`UpdateHistory.FILTER_ALL`·`FILTER_OK`·`FILTER_FAIL` · `normalizeFilter` · `filterLabel` · `filter` · `countFilter`**: 확인 기록을 전체/성공/실패로 거르는 순수 Java 규칙. 모르는 필터는 전체로, null 목록·항목 안전.
- **UPDATE 카드 필터 칩**: `전체 N · 성공 N · 실패 N` `choiceChip`(TalkBack `contentDescription`), 필터 결과가 없으면 `• 실패 기록이 없습니다`. `onSaveInstanceState` `updateHistoryFilter`로 상태 유지, `[기록 지우기]`는 필터도 전체로 되돌립니다.

### 3. 교차 패치 — api.github.com releases 제한 · 타입 안전 pref 읽기
- **`AppUpdater.isAllowedDownloadUrl` `api.github.com` 분기 (SmoothOS v0.4.6·PadRemote v0.1.24·PadCTS v1.3.6·PadFont v1.3.5)**: `/repos/WaraGe/PayCal/releases` 또는 `/repos/WaraGe/PayCal/releases/...`만 다운로드 대상으로 허용(`issues`·`contents` 등 거절).
- **`MainActivity`**: `uiPrefs.getBoolean(KEY_UPDATE_NOTES_OPEN/KEY_UPDATE_SHA_OPEN, false)` 두 곳을 `SafePrefs.getBoolean(uiPrefs.getAll(), …)`로 교체 — 모든 SharedPreferences 읽기가 `getAll()` + `instanceof` 검사를 거칩니다.

### 4. 발견·수정한 실제 버그
1. **`MainActivity` 직접 `uiPrefs.getBoolean`이 타입 불일치 값에서 `ClassCastException`으로 앱을 죽임** → `SafePrefs`로 교체. 테스트: `v052Audit` 타입 불일치 맵 + 소스 계약.
2. **`PayCalWidget.updateOne`이 최소 폭 키가 없는 빈 옵션을 받으면 작은 위젯을 넓은 레이아웃으로 그림** → 키가 있을 때만 새 옵션을 쓰고 아니면 `mgr.getAppWidgetOptions`로 폴백.
3. **`PayCalWidget.loadModel`이 위젯 상태 prefs를 두 번 읽어 문장과 시각이 엇갈리는 경합** → `wPrefs.getAll()` 한 번의 스냅샷.
4. **`PayWidget.sanitizeStatus`의 O(n²) 공백 접기** → 한 번 훑는 선형 루프 + 80자 조기 중단(서로게이트 안전 유지).
5. **`UpdateHistory.parse`·`append`가 2100년 이후·1e300 시각을 기록으로 받아들임** → `MAX_AT_MS = 4,102,444,800,000` 상한.
6. **`MainActivity.clearUpdateHistory`가 필터를 남겨 지운 뒤 다음 성공 기록을 숨김** → 기록을 지우면 필터를 `FILTER_ALL`로 되돌림.

### 5. 검증
- JVM 단위 테스트 **3,111/3,111 PASS (기존 3,068 유지 + v0.5.2 회귀 43개, `v052Audit`)**.
- 매니페스트 `versionCode 52` / `versionName 0.5.2`, `AppUpdater.USER_AGENT` `PayCal/0.5.2`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 49절, 6개 언어 README v0.5.2, `docs/releases/v0.5.2.md`.
- 릴리스 자산 `PayCal-0.5.2.apk` **9,966,828 bytes = 9.97 MB** (십진 1 MB = 1,000,000 B), SHA-256 `a3bbd9f181b2f11c6f2a861b9a536d0d264a7fd7a7a422e220beb193dbb60931` — GitHub Releases `Latest`, 라이브 확인 `v0.5.2`·`isNewer("0.5.1","0.5.2")=true`·실제 GitHub 302 `Location` **943자**(`release-assets.githubusercontent.com`·`isAllowedDownloadUrl=true`)·SHA-256 일치(`sha256sum -c` OK).
- 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5e…6470` 전체 `ace365e5d0d614da5116e4d5369a2ee56321d5f61a275a6a19f7b79d67a06470`, `apksigner verify` v3 전용)·`zipalign -c 4` OK·권한 2개 그대로.

## v0.5.1 — 2026-12-29

`versionCode 51`. **위젯 크기별 레이아웃 + 업데이트 확인 기록 지우기·진단 복사(오류 사유·소요 시간 ms) + GitHub 릴리스 경로 자산 바인딩(SmoothOS v0.4.5 교차 패치) + 심층 감사 수정** — v0.5.0 보고의 v0.5.1 후보 ①(위젯 크기별 레이아웃)과 ③(업데이트 확인 기록 정리·진단 복사)을 반영하고, 교차 패치로 GitHub 릴리스 다운로드 경로를 정확히 `<tag>/<asset>` 두 구간(`PayCal-<버전>.apk`/`.apk.sha256`만)으로 좁혔습니다. 새 권한 0개(기존 2개 그대로)·기존 데이터·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 단색 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 위젯 크기별 레이아웃 — 좁은 위젯은 금액·D-day만, 넓은 위젯은 [정상]·[휴무]까지
- **`PayWidget.compactForWidth(int minWidthDp)` · `COMPACT_WIDTH_DP = 220`**: 위젯 최소 폭이 220dp 미만(2×2·180~219dp)이면 좁은 레이아웃, 250dp(4×2) 이상이면 넓은 레이아웃입니다. 폭을 모르면(0 이하·잘못된 값) 넓게 그립니다. `Model.a11yCompact`는 화면에 보이는 예상 실수령액·급여일 D-day만 읽고, 넓은 위젯의 `a11y`는 오늘 상태·안내까지 포함합니다.
- **`PayCalWidget.onAppWidgetOptionsChanged` → `updateOne(…, newOptions)`**: 크기를 바꾸면 그 위젯 하나만 새 옵션의 `OPTION_APPWIDGET_MIN_WIDTH`로 좁은/넓은 레이아웃을 골라 다시 그립니다. `updateAll`은 위젯마다 `mgr.getAppWidgetOptions(id)`를 읽어 각자 폭에 맞는 `RemoteViews`를 만듭니다(모델은 한 번만 계산).
- **`buildViews(c, model, compact)`**: 좁은 위젯은 `widget_today`·`widget_buttons`·`widget_status`를 `View.GONE`으로 숨기고 숨긴 버튼에는 `PendingIntent`를 걸지 않으며 TalkBack 문장도 `a11yCompact`로 바꿉니다. 넓은 위젯은 기존 그대로 [정상]·[휴무] 원탭 버튼·오늘 상태·안내 줄을 보여 줍니다. 요약 영역 탭 → `MainActivity` 열기는 두 레이아웃 모두 동작합니다.
- **레이아웃 `res/layout/widget_paycal.xml`**: D-day 배지를 제목 줄 오른쪽으로 옮겨 금액(`widget_amount`, 19sp)이 전체 폭을 쓰게 했습니다. 버튼 줄에 `widget_buttons` id를 붙여 통째로 숨길 수 있게 했습니다. 단색 표면·0% 그라데이션·버튼 minHeight 48dp·contentDescription 유지, **새 권한 0개**.

### 2. 업데이트 확인 기록 정리 · 진단 복사
- **`UpdateHistory.Record.elapsedMs` · `append(…, elapsedMs)` · `parse` `"ms"` · `cleanElapsed`**: 확인에 걸린 소요 시간(ms)을 이력에 함께 저장합니다(0~3,600,000ms 밖·문자열·음수는 0=모름, 옛 기록처럼 `ms`가 없어도 그대로 읽음).
- **`UpdateHistory.line(rec, time)`**: `성공/실패 · 시각 · 320ms — 사유` 한 줄을 카드와 진단 복사가 같은 규칙으로 만듭니다.
- **`UpdateHistory.diagnostics(...)` · `clipReport` · `cleanLine`**: `[PayCal 업데이트 진단]` 헤더에 앱 버전·마지막 확인(성공/실패·소요 시간 ms·사유)·최신 버전·APK 크기(십진 MB)·받아 둔 업데이트·설치 서명 키·확인 기록 3줄을 담습니다. 모든 줄은 ANSI·제어·FORMAT 문자를 걷어 내고 한 줄로 접으며 200자 상한, 전체 2,000자 상한(서로게이트 안전)입니다. 빈 줄은 생략합니다.
- **`UpdateCenter`**: `KEY_LAST_ELAPSED`(마지막 확인 소요 시간)를 성공·실패 응답·예외 세 경로 모두 저장하고 `lastElapsedMs`는 검증된 값만 돌려줍니다. `startCheck`는 확인 시작 전 시각을 재 `now - startedAt`(시계 역행 시 0)을 이력·진단에 남깁니다. `clearCheckHistory`는 `check_history` 키만 지웁니다(마지막 확인 결과·최신 버전 정보는 유지).
- **UPDATE 카드(`MainActivity`)**: 확인 기록 3줄 아래에 `[기록 지우기]`(기록이 있을 때만)와 `[진단 복사]`(항상)를 둔 동작 줄을 추가했습니다. `copyUpdateDiagnostics`가 진단 본문을 만들어 `copyToClipboard` 반환값을 확인하고 `toastCopied(copied, "업데이트 진단 정보를 복사했습니다")`로 성공/실패 토스트를 구분합니다(실패: "복사할 내용이 없거나 클립보드에 복사하지 못했습니다").

### 3. 교차 패치 — GitHub 릴리스 경로 자산 바인딩 (SmoothOS v0.4.5)
- **`AppUpdater.releaseDownloadPath(path)`**: `github.com/WaraGe/PayCal/releases/download/<tag>/<asset>`은 정확히 두 구간만 허용합니다. 태그는 `v<버전>`(소문자 v, `isValidVersion` 통과), 자산은 그 버전의 `PayCal-<버전>.apk` 또는 `PayCal-<버전>.apk.sha256`만 허용합니다. 다른 태그·다른 자산 이름·버전 불일치·추가 경로 구간·대문자 `V`·`..` 구간·`PayCal-<버전>.sha256`은 거절합니다.
- **`isAllowedDownloadUrl`**: `github.com` 분기가 접두사 검사 대신 `releaseDownloadPath(path)`를 씁니다. `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 서명 302 호스트와 `api.github.com` 정책은 그대로입니다.

### 4. 발견·수정한 실제 버그 (파일 / 원인 / 영향 / 테스트)
1. **입력 다이얼로그가 열린 동안 위젯이 기록한 근무가 화면의 다음 저장에 덮어써짐** (`MainActivity.saveData`): v0.5.0은 다이얼로그 중 `reloadIfWidgetChanged`를 미뤘는데, 다이얼로그 확정 동작이 오래된 `data`로 `saveData()`를 부르면 그 사이 위젯이 저장한 근무·휴무가 사라졌습니다 → 저장 전 `mergePendingWidgetChanges()`가 `PayWidget.mergeExternal(data, PayStore.load(storage()))`로 위젯이 더한 근무·휴무와 [휴무]가 켠 특근 표시를 합칩니다(시각이 다른 편집 기록은 건드리지 않음). 테스트: `v051Audit` mergeExternal 4종·saveData 순서 계약.
2. **잘못된 날짜·같은 요일만 켜진 「월~금」/요일 복사 되돌리기에서 [다시 복사]가 떴음** (`HomeCalendar.copyWeekdayUndo`·`copyWeekdaysUndo`): 원본 날짜가 ISO 날짜가 아니거나(`2026-02-30` 포함) 대상 요일이 원본과 같거나 mask에 원본 요일만 켜져 있으면 재시도가 아무 일도 하지 않거나 "같은 요일" 안내로 끝났는데 [다시 복사] 막대가 떴습니다 → `isoDate`·`maskHasOtherWeekday`로 걸러 재시도 정보를 비웁니다. 테스트: `v051Audit` 경계 6종·월 경계(12/31→1/1) 복사·되돌리기.
3. **손상된 Undo의 재시도 종류가 엉뚱한 복사를 실행할 수 있었음** (`HomeCalendar.hasCopyRetry`·`MainActivity.retryCopy`): `hasCopyRetry`가 날짜만 확인해 `retryWeekday=9/-5` 같은 값이면 `retryCopy`의 `else`로 떨어져 지난주 복사가 실행됐습니다 → `hasCopyRetry`가 재시도 종류(지난주 -1·요일 0..6·여러 요일 -2는 mask≠0)까지 확인하고, `retryCopy`는 알 수 없는 종류를 안내 토스트로 끝냅니다. 테스트: `v051Audit` 손상 Undo 3종.
4. **좁은 위젯에서 숨은 글자를 TalkBack이 읽고 숨긴 버튼에 클릭 PendingIntent가 남았음** (`PayCalWidget.buildViews`): v0.5.0은 위젯 크기와 무관하게 오늘 상태·버튼·안내를 모두 붙였습니다 → 좁은 레이아웃은 세 줄을 `GONE`, 버튼 PendingIntent 생략, TalkBack 문장을 `a11yCompact`로 바꿔 화면에 보이는 금액·D-day만 읽습니다. 테스트: `v051Audit` a11yCompact·buildViews 계약.
5. **위젯 D-day 배지가 금액 폭을 줄여 큰 글꼴에서 금액이 잘릴 수 있었음** (`res/layout/widget_paycal.xml`): D-day를 금액과 같은 줄에 두어 19sp 금액이 좁은 폭에 밀렸습니다 → D-day를 제목 줄 오른쪽으로 옮겨 금액이 전체 폭을 씁니다. 180dp 안쪽 156dp 예산에서 1.15× 금액(≈127dp)·제목+D-day(≈152dp)가 들어가는 것을 테스트로 고정했습니다.

### 5. 검증
- JVM 단위 테스트 **3,068/3,068 PASS (기존 3,035 유지 + v0.5.1 회귀 33개, `v051Audit`)** (기존 3,035 유지 + `v051Audit` 회귀).
- 매니페스트 `versionCode 51` / `versionName 0.5.1`, `AppUpdater.USER_AGENT` `PayCal/0.5.1`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 48절, 6개 언어 README v0.5.1, `docs/releases/v0.5.1.md`.
- 릴리스 자산 `PayCal-0.5.1.apk` **9,966,828 bytes = 9.97 MB** (십진 1 MB = 1,000,000 B, 9,966.83 KB), SHA-256 `d29ff04587223dafeea8cc330735da743ffc91958c925f9dc3f198fdc08521de` — GitHub Releases `Latest`, 라이브 302 `Location` `fetchLatest()` → `v0.5.1`·`isNewer("0.5.0","0.5.1")=true`, 실제 GitHub 302 `Location` **945자**(호스트 `release-assets.githubusercontent.com`) `isAllowedDownloadUrl=true`, 9,966,828 B 다운로드·API digest·`.sha256` 자산 모두 SHA-256 일치·`verify=true`, `fetchLatestTag` → `v0.5.1`, 출시 자산 URL `releaseDownloadPath=true`·다른 자산 URL 거절.
- 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5d0d614da5116e4d5369a2ee56321d5f61a275a6a19f7b79d67a06470`, `apksigner verify` v1 false·v2 false·**v3 true**·v3.1 false·v4 false)·APK Signature Scheme v3 전용·`zipalign -c 4` OK·`aapt dump badging` `versionCode='51' versionName='0.5.1'`·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로. 용량 표기는 `KB`/`MB`/`GB`/`TB`만 씁니다.

## v0.5.0 — 2026-12-29

`versionCode 50`. **홈 화면 위젯·오늘 [정상]·[휴무] 원탭 기록 + 「월~금」 한 번에 복사 + 교차 패치(자산 size 상한 검증·copyToClipboard null/빈 값 거부와 반환값 토스트·업데이트 펼침 상태 pref 위생) + 심층 감사 수정** — v0.4.9 보고의 v0.5.0 후보(홈 화면 위젯·오늘 원탭 기록, 월~금 한 번에 복사)를 반영했습니다. 새 권한 0개(그대로 2개)·기존 데이터·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 단색 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 홈 화면 위젯 — 이번 달 예상 실수령·급여일 D-day·오늘 원탭 기록
- **`PayWidget.java` 신설(순수 Java)**: `model(data, today, lastStatus, lastStatusAt, nowMs)`가 이번 달 예상 실수령액(`PayCalculator.calculate` + 이번 달 `PayAdjustment`), 급여일 D-day(`PaydayCountdown.nearest`), 오늘 상태(정상·휴무·휴가·결근·없음), 안내 문장, 접근성 문장을 만듭니다. 마지막 탭 안내는 5분(`STATUS_SHOW_MS = 300_000`) 안에서만 보이고 지나면 오늘 상태 안내로 돌아갑니다. `sanitizeStatus`는 제어·ANSI·FORMAT 문자를 걷어 내고 줄바꿈을 공백으로 접어 80자(서로게이트 안전, `…`)로 자릅니다.
- **`handleTap(data, today, kind, workplaceId, nowMs, lastTapMs)`**: 기존 `HomeCalendar.addNormal`·`addOff` 규칙을 그대로 쓰고, 5초(`DUP_TAP_MS = 5000`) 안의 중복 탭은 `blockedByCooldown`으로 거절해 아무것도 바꾸지 않습니다(시계 역행·0·음수·`Long.MIN_VALUE` 안전). 마지막으로 쓰던 기본 근무지(`active_workplace_id`)를 기억해 같은 근무지에 기록합니다.
- **`PayCalWidget`(AppWidgetProvider) · `WidgetActionReceiver`(exported=false)**: `RemoteViews` 레이아웃 `res/layout/widget_paycal.xml`(요약·금액·D-day 배지·오늘 상태·[정상]·[휴무] 버튼 wrap_content + minHeight 48dp·상태 줄), `res/xml/paycal_widget_info.xml`(4×2, 250×110dp, 최소 180×100dp, 30분 갱신 `updatePeriodMillis=1800000`, home_screen). 요약을 누르면 `PendingIntent.getActivity(MainActivity)`로 앱이 열리고, 버튼은 `PendingIntent.getBroadcast(WidgetActionReceiver)` + `FLAG_IMMUTABLE`(새 권한 0). 버튼은 액션 `WIDGET_NORMAL`·`WIDGET_OFF`만 받아 `PayStore.save`·`paycal_widget` prefs(마지막 탭 시각·상태 문장)·`widget_data_dirty` 표시·패키지 한정 `WIDGET_DATA_CHANGED` 내부 브로드캐스트를 남기고 위젯을 다시 그립니다.
- **MainActivity 연동**: `onResume`에서 내부 브로드캐스트 등록(`RECEIVER_NOT_EXPORTED`), `onPause`에서 해제. `reloadIfWidgetChanged()`가 `widget_data_dirty`를 `SafePrefs`로 읽어 `PayStore.load`·`render`로 다시 읽고(입력 다이얼로그 중엔 미루고 다이얼로그가 닫히면 반영), `saveData()`·`onResume`에서 위젯을 갱신합니다.
- **위젯 디자인**: `res/drawable/widget_bg.xml`(단색 `op_background`, 1dp `op_outline`, 20dp 모서리), `widget_badge_bg.xml`(`op_primary_container`), `widget_btn_primary_bg.xml`(`op_primary`), `widget_btn_choice_bg.xml`(`op_choice_fill`) — 그라데이션 0%, 누르는 곳마다 48dp 이상 터치, TalkBack `contentDescription`.

### 2. 요일 반복 칩 확장 — `[월~금]` 한 번에 복사
- **`ShiftPlanner.MON_FRI_MASK`(31) · `maskDayCount` · `WeekdayCopyResult` · `copyToWeekdaysIds(data, source, mask)` · `hasRecordOn`**: 선택한 날 근무를 같은 주의 켜진 요일로 복사합니다. 이미 근무·휴무·휴가가 있는 날은 덮어쓰지 않고 `skippedDates`에 세어 건너뛰고, 실제로 채운 날·건수를 돌려줍니다.
- **홈 선택일 패널**: 「지난주 복사」 옆에 `[월~금]` 칩(`선택한 날 근무를 이번 주 월~금요일로 한 번에 복사`)을 추가. `copySelectedToWeekdays`가 복사 결과를 `이번 주 N일에 근무 N건을 복사했습니다 · 이미 기록된 N일은 건너뜀`으로 알리고 5초 [되돌리기] 막대를 띄웁니다. `HomeCalendar.copyWeekdaysUndo`·`Undo.retryMask`·`RETRY_WEEKDAYS(-2)`로 되돌린 뒤 [다시 복사]도 같은 요일 묶음을 다시 실행합니다.

### 3. 교차 패치 (PadCTS v1.3.5 · SmoothOS v0.4.4 · PadRemote v0.1.23)
- **`AppUpdater.MAX_ASSET_BYTES`(=`MAX_APK_BYTES`, 20,971,520 B) · `isValidAssetSize` · `cleanAssetSize`**: 릴리스 자산 `size`가 1~상한 밖(0·음수·거대값)이면 `parseReleaseJson`에서 그 자산을 버리고, `UpdateCenter.latestApkSize`·`startCheck`는 검증된 값만 저장·표시합니다.
- **`copyToClipboard` null/빈 문자열 선거부 + 반환값**: `boolean`을 돌려주도록 바꾸고 모든 호출부가 `toastCopied(copied, 성공 문구)`로 성공/실패 토스트를 구분합니다. 실패 시 "복사할 내용이 없거나 클립보드에 복사하지 못했습니다".
- **업데이트 펼침 상태 pref 위생**: `update_notes_version`·`update_sha_apk`를 두어 새 버전이 없거나 버전·대기 APK가 바뀌면 `update_notes_open`·`update_sha_open`을 지웁니다.

### 4. 발견·수정한 실제 버그 (파일 / 원인 / 영향 / 테스트)
1. **잘못된 요일의 복사 되돌리기 [다시 복사]가 지난주 복사를 실행** (`HomeCalendar.copyWeekdayUndo`): 범위 밖 요일이 `-1`(지난주 복사)로 저장되어 재시도가 엉뚱한 날짜를 복사했습니다 → 유효하지 않은 요일은 `retryDate`를 비워 재시도를 끕니다. 테스트: `v050Audit` 잘못된 요일 재시도 불가.
2. **위젯 기록과 열려 있던 화면의 데이터 경합** (`MainActivity`): 홈 화면에서 위젯으로 기록한 사이 앱 화면이 옛 데이터를 들고 있으면 다음 `saveData()`가 위젯 기록을 덮어썼습니다 → `widget_data_dirty` 표시 + 패키지 한정 내부 브로드캐스트로 다시 읽고, 입력 다이얼로그 중엔 다이얼로그가 닫힌 뒤 반영합니다.
3. **자산 size 0·음수·거대값 통과** (`AppUpdater.parseReleaseJson`·`UpdateCenter.latestApkSize`): 음수·`Long.MAX_VALUE` 둔갑(1e300 등)이 업데이트 카드에 그대로 찍히던 문제 → `isValidAssetSize`/`cleanAssetSize`로 거부·정리.
4. **JSON 백업 복사 실패에도 성공 토스트·백업 시각 기록** (`MainActivity`): `copyToClipboard`가 예외를 조용히 삼키고 호출부는 무조건 성공을 알려 실패한 복사가 성공으로 보이고 `rememberBackupStamp`까지 남았습니다 → 반환값 확인 뒤에만 성공 토스트·스탬프.
5. **이전 버전 펼침 상태가 새 버전에서도 유지** (`MainActivity`): 새 릴리스 노트가 예전 `update_notes_open=true` 때문에 저절로 길게 펼쳐지고 대기 SHA가 없어도 펼침 키가 남았습니다 → 버전·APK 키로 확인해 정리.
6. **위젯 5초 방어 시계 역행·수 대입(신규 코드 자체 점검)**: `Long.MIN_VALUE` 마지막 시각에서 `now - last`가 넘쳐 막을 수 있던 경로 → `now < last` 선검사로 방어하고 테스트로 고정.

### 5. 검증
- JVM 단위 테스트 **3,035/3,035 PASS** (기존 2,980 유지 + v0.5.0 회귀 55개, `v050Audit`).
- 매니페스트 `versionCode 50` / `versionName 0.5.0`, `AppUpdater.USER_AGENT` `PayCal/0.5.0`, `AppFacts.FEATURE_SUMMARY`, `docs/SOURCES.md` 47절, 6개 언어 README v0.5.0, `docs/releases/v0.5.0.md`.
- 릴리스 자산 `PayCal-0.5.0.apk` (**9,962,732 bytes = 9.96 MB**, SHA-256 `5cd8e0a7f0d6eb6a14e7e656a3cd602977de1fd265ab1e374a63dacf758dd8b4`) — GitHub Releases `Latest`, 실제 GitHub 302 `Location` 941자(`release-assets.githubusercontent.com`) 통과·라이브 `fetchLatest` → `v0.5.0`·9,962,732 B 다운로드 SHA-256 일치.
- 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5…6470`)·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로. 용량 표기는 `KB`/`MB`/`GB`/`TB`만 씁니다.

## v0.4.9 — 2026-12-29

`versionCode 49`. **업데이트 확인 기록 3줄·[체인지로그 보기] + 업데이트 카드 버튼 2줄 분리 + 홈 반복 기록 묶음(요일 반복 칩·되돌리기 뒤 [다시 복사]) + 교차 패치(다운로드 자산 호스트 objects·release-assets 정확 일치·DOWNLOAD_URL_MAX 2,048·summarizeBody 마커 선형 스캔·boundaryHapticDue 시계 역행 오버플로 방지·설치 서명 지문 프로세스 캐시·대기 SHA-256 64자 hex 검증·확인 예외 실패 기록)** — v0.4.8 보고의 v0.4.9 후보 ①②③을 모두 반영하고 심층 감사를 수행했습니다(겹친 Undo 경합 사전 검증 포함). 기존 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 단색 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 업데이트 확인 기록 3줄 + `[체인지로그 보기]`
- **`UpdateHistory.java` 신설(순수 Java)**: `append(raw, ok, atMs, error)` 최신 3건(`MAX_RECORDS = 3`) JSON 이력, `parse(raw)`가 손상·4KB 초과·형식 불일치·`at <= 0`을 거절, `sanitizeError`가 제어·FORMAT 문자를 걷어 내고 줄바꿈을 공백으로 접어 `MAX_ERROR_CHARS = 120`자(서로게이트 안전, `…`)로 자릅니다. 성공 기록은 사유를 비웁니다.
- **`UpdateCenter`**: `KEY_CHECK_HISTORY = "check_history"`. `startCheck`의 실패 응답·성공·예외(catch) 세 경로 모두 같은 시각(`now`/`failedAt`)으로 `UpdateHistory.append`를 저장하고, 예외 경로는 `KEY_LAST_CHECK = failedAt`·`KEY_LAST_OK = false`·`KEY_LAST_ERROR`·이력을 남깁니다. `checkHistory(Context)` 접근자.
- **UPDATE 카드**: `확인 기록 (최근 N건)` + `• 성공 · 시각` / `• 실패 · 시각 — 사유` 3줄. 새 버전이 있으면 `[체인지로그 보기]` 버튼이 `AppUpdater.notesFull`(4,000자·200줄) 전문을 `showGlassDialog("릴리스 노트 · v" + latest, …)`로 열고, 긴 노트의 `[더 보기]/[접기]`와 같은 버튼 줄에 둡니다.

### 2. 업데이트 카드 버튼 2줄 분리 (PadCTS v1.3.4 교차 패치)
- `[릴리스 페이지 열기]` 단독 줄 + `[주소 복사]`·`[공유]` 둘째 줄 — 600dp 가로 화면의 420dp 버튼 줄에서 3분할로 잘리던 문제를 막고, 두 줄 모두 `isAllowedReleasePageUrl(releasePage)` 재검증을 유지합니다.

### 3. 홈 반복 기록 묶음 — 요일 반복 칩·다시 복사
- **`ShiftPlanner.weekdayTarget`·`copyToWeekdayIds`·`WEEKDAY_CHIPS_KO`**: 같은 주(월~일)의 지정 요일 날짜를 계산하고 기존 `copyDayIds` 규칙으로 복사해 새 id 목록을 반환합니다(같은 날·잘못된 요일 `null`).
- **홈 선택일 패널**: 「지난주 복사」 버튼과 `[월][화][수][목][금][토][일]` 칩을 가로 스크롤 한 줄로 묶고(칩 최소 폭 48dp·`선택한 날 근무를 이번 주 X요일로 복사` contentDescription), 칩 탭은 `copySelectedToWeekday` → 5초 [되돌리기](`HomeCalendar.copyWeekdayUndo`, `label = "요일 반복 복사"`).
- **되돌리기 뒤 `[다시 복사]`**: `Undo.retryDate`·`retryWeekday`(-1 = 지난주 복사, 0…6 = 요일 복사)·`hasCopyRetry`, 막대를 `showActionBar(message, actionLabel, actionDesc, action)`로 일반화해 `applyUndo` 뒤 5초 [다시 복사] 막대(`retryCopy`)를 띄웁니다. `showUndoBar`는 같은 막대에 [되돌리기]를 위임합니다.

### 4. 교차 패치·감사 (PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24)
- **호스트 정확 일치**: `AppUpdater.isAllowedDownloadUrl`·`isTrustedUpdateHost`의 와일드카드 `*.githubusercontent.com` 제거 → `objects.githubusercontent.com`·`release-assets.githubusercontent.com`만. `DOWNLOAD_URL_MAX = 2048` 상수로 확인·다운로드·릴리스 페이지 검사의 2,048자 상한 통일(실제 GitHub 302 서명 `Location` 약 945자 라이브 통과).
- **`summarizeBody` 선형 마커**: `>`/`#` 걷어내기를 `stripLeadingMarker` 한 번의 인덱스 스캔으로(20만 `#`도 즉시, 기존 혼합 마커 결과 유지).
- **`TabBarMath.boundaryHapticDue`**: 빼기 전에 `nowMs < lastTickMs` 검사로 `Long.MIN_VALUE` 오버플로 방지.
- **`UpdateCenter`**: `installedSignerFingerprint` 성공 지문 프로세스 캐시, `pendingSha` 64자 hex 소문자 검증, `startCheck` 예외 실패 시각·`last_ok=false`·사유·이력 기록 점검.
- **`HomeCalendar.undo` 감사 수정**: 겹친 Undo의 경합 보호 검사를 모두 변경 전에 수행해 일부만 되돌아가던 버그를 고쳤습니다.

### 5. 저장·검증
- 릴리스 자산 `PayCal-0.4.9.apk`(**9,954,073 bytes = 9.95 MB**, SHA-256 `939ba189d2a5d292a1dea52438d8f5aba7f48aa0a52bd82fa6411bd59067273e`, 실제 302 `Location` 943자 통과) — GitHub Releases `Latest`.
- JVM 단위 테스트 **2,980/2,980 PASS** (기존 2,952 유지 + v0.4.9 회귀 28개, `v049Audit`), 매니페스트 `versionCode 49` / `versionName 0.4.9`, `AppUpdater.USER_AGENT` `PayCal/0.4.9`, `docs/releases/v0.4.9.md`, `docs/SOURCES.md` 46절, 6개 언어 README v0.4.9·`PayCal-0.4.9.apk`. 기존 서명키 재사용(SHA-256 `ace365e5…6470`)·v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`). 용량 표기는 `KB`/`MB`/`GB`/`TB`만 사용합니다.
- **실기기 미검증**: OPD2515에서의 확인 기록 3줄·체인지로그 다이얼로그·2줄 버튼·가로 스크롤 요일 칩·[다시 복사] 막대는 이 빌드 환경(KVM·에뮬레이터 없음)에서 실행 검증하지 못했습니다.

### v0.4.10 / v0.5.0 개선 후보
1. **요일 반복 칩 범위 선택**: 「월~금 한 번에」·「다음 주에도」 옵션으로 반복 알바 근무 입력을 더 줄이기.
2. **업데이트 확인 기록 지우기·진단 복사**: 확인 기록 3줄을 길게 눌러 지우거나 오류 사유·소요 시간(ms)과 함께 복사.
3. **v0.5.0: 홈 화면 위젯·오늘 원탭 기록**: 이번 달 예상 실수령액과 오늘 [정상]·[휴무] 원탭 기록을 홈 화면 위젯으로(권한 추가 없이 PendingIntent + 내부 브로드캐스트).

## v0.4.8 — 2026-12-29

`versionCode 48`. **홈 「지난주 복사」 직후 5초 [되돌리기](복사한 근무 일괄 되돌리기) + 업데이트 카드 마무리(릴리스 주소 복사·공유·서명 키 지문·긴 릴리스 노트 [더 보기]/[접기]·대기 APK SHA-256 접이식) + 교차 패치(AppUpdater isAllowedDownloadUrl·downloadBytes 홉 정책 5홉·탭 바 드래그 시작 이중 햅틱 방지·45ms 스로틀·NumberInput/MoneyInput 「-0」 거부·초안 공백 trim)** — v0.4.7 보고의 v0.4.8 후보 ①②③을 모두 반영하고 심층 감사를 수행했습니다. 기존 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 단색 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 「지난주 복사」 일괄 되돌리기 — `ShiftPlanner.copySameWeekdayLastWeekIds` · `HomeCalendar.copyLastWeekUndo`
- **`ShiftPlanner.copyDayIds`·`copySameWeekdayLastWeekIds`**: 복사 규칙(중복·없어진 근무지 건너뜀, 같은 날짜 복사 안 함)은 그대로 새로 추가한 근무 id 목록을 돌려줍니다. 기존 `copyDay`·`copySameWeekdayLastWeek`(건수)는 그 목록의 크기로 남습니다.
- **`HomeCalendar.Undo.addedShifts`·`copyLastWeekUndo`**: 복사 직후 스냅샷(시작·종료·휴게·특근·결근)을 담고, `undo`는 **하나라도 바뀌었으면 아무것도 지우지 않고 거절**(경합 보호), 복사본 일부가 이미 사라졌으면 남은 복사본만 지웁니다. `doneText`로 "지난주 복사를 되돌렸습니다"를 안내합니다.
- **홈·날짜 상세 배선**: `copyLastWeekToSelected`와 「지난주 복사 (같은 요일)」 모두 `render()` 뒤 `pendingUndo = HomeCalendar.copyLastWeekUndo(data, copiedIds)`로 5초 [되돌리기] 막대(`UNDO_SHOW_MS = 5000L`)를 띄웁니다.

### 2. 업데이트 카드 마무리 — 주소 복사·공유 · 서명 키 지문 · 릴리스 노트 접기 · SHA-256 접이식
- **`[주소 복사]`·`[공유]`**: `[릴리스 페이지 열기]`와 같은 줄. 둘 다 `isAllowedReleasePageUrl(releasePage)`를 다시 확인하고 복사는 클립보드+토스트, 공유는 `shareText("PayCal 릴리스 페이지", releasePage)`로 넘깁니다.
- **`AppUpdater.shortFingerprint`**: 64자 hex SHA-256의 앞 8자·`…`·뒤 6자(`ace365e5…a06470`), 아니면 빈 문자열. `UpdateCenter.installedSignerFingerprint`·`pendingSignerFingerprint`가 카드에 `설치 서명 키:`·`대기 APK 서명 키:`를 보여 줍니다.
- **`AppUpdater.notesCollapsible`·`notesFull`**: 정제한 노트가 `NOTES_SUMMARY_CHARS = 140`보다 길면 [더 보기]/[접기] 토글. 펼친 글은 `NOTES_FULL_MAX_CHARS = 4000`자·`NOTES_FULL_MAX_LINES = 200`줄 상한(서로게이트 안전, `…`). 펼침 상태는 `ui` prefs `update_notes_open`에 유지합니다.
- **대기 APK SHA-256 전문 접이식**: 기본은 `shortSha`, `[SHA-256 전문 보기]`/`[SHA-256 접기]`로 64자 전문을 펼칩니다(`ui` prefs `update_sha_open`).

### 3. 교차 패치·감사 (PadCTS v1.3.2·PadGuard v0.2.7·NextStop v0.1.23·SmoothOS v0.4.2)
- **`AppUpdater.isAllowedDownloadUrl`·`hasUrlSafeChars`**: 다운로드(APK·`.sha256`)와 모든 홉에 `hasUrlSafeChars`·2,048자 상한·`hasSafePath`를 적용하고, `github.com`은 `/WaraGe/PayCal/releases/download/…`, `api.github.com`은 `/repos/WaraGe/PayCal…`, `*.githubusercontent.com`은 리터럴 경로만 허용(서명 쿼리는 허용 — 실제 302 `Location` 약 946자). loopback http는 테스트 서버 이음새 전용입니다.
- **`downloadBytes(url, allowed)` 홉 정책**: 공개 진입점은 `AppUpdater::isAllowedDownloadUrl` 정책으로 위임, 테스트 이음새가 첫 URL·모든 홉을 연결 전에 검사합니다. 원문 `Location` 글자 검사 후 현재 주소 기준으로 풀고, `MAX_REDIRECT_HOPS = 5`번 요청에서 멈춥니다.
- **탭 바**: `TabBarMath.boundaryHapticDue`(45ms 스로틀)·`crossedBoundary` 무한대 방어, `LiquidGlassTabBar` `wasDragging`으로 드래그 시작 동작의 이중 `CLOCK_TICK` 방지, 무한대 좌표 무시.
- **`NumberInput`·`MoneyInput`**: `-0`·`-000`(·`+0`)을 정수가 아닌 값으로 거부, `draftText`는 앞뒤 공백을 먼저 지운 뒤 길이 상한(18·21자)을 적용해 앞 공백 때문에 뒤 숫자가 잘리던 문제를 수정.

### 4. 저장·검증
- JVM 단위 테스트 **2,952/2,952 PASS** (기존 2,911 유지 + v0.4.8 회귀, `v048Audit`).
- 매니페스트 `versionCode 48` / `versionName 0.4.8`, `AppUpdater.USER_AGENT` `PayCal/0.4.8`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.8.md`, `docs/SOURCES.md` 45절, 6개 언어 README v0.4.8·`PayCal-0.4.8.apk`.
- 릴리스 자산 `PayCal-0.4.8.apk`(9,949,977 bytes = 9.95 MB, 1 MB = 1,000,000 B, SHA-256 `10d9358c19e0620e3532d7a1e0e572c8464bdaa81b82716b7203a79b777d61ff`) — GitHub Releases `Latest`. 기존 서명키 재사용(SHA-256 `ace365e5…6470`)·v3 전용·권한 2개 그대로. 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.
- **실기기 미검증**: OPD2515에서의 복사 되돌리기 막대·업데이트 카드 새 버튼·서명 지문·탭 바 햅틱·`-0` 인라인 오류는 이 빌드 환경(KVM·에뮬레이터 없음)에서 실행 검증하지 못했습니다.

### v0.4.9 개선 후보
1. **실기기 확인과 되돌리기 감각 다듬기**: OPD2515에서 「지난주 복사」→[되돌리기] 막대 위치·5초·TalkBack 낭독, 업데이트 카드 버튼 3개(태블릿 420dp 3분할 줄바꿈 여부) 확인.
2. **업데이트 확인 기록·체인지로그 보기**: 마지막 확인 결과 이력 3줄과 릴리스 노트 전문 다이얼로그 `[체인지로그 보기]`.
3. **홈 반복 기록 묶음**: 「지난주 복사」와 요일 반복 칩을 한 줄로 묶고, 되돌리기 뒤 "다시 복사" 재시도 버튼.

## v0.4.7 — 2026-12-29

`versionCode 47`. **금액 칸 보정 스텝·단축 금액 칩 + 업데이트 카드 릴리스 페이지 열기·대기 APK 설치 요약 + 홈 「지난주 복사」·급여일 D-day 배지 탭 이동 + 교차 패치(AppUpdater API 첫 URL 포함 전 홉 경로 제한·tagFromLatestPageBody 저장소 스코프·formatBytes 999,999 B→1.00 MB 경계)** — v0.4.6 보고의 v0.4.7 후보 ①②③을 모두 반영했습니다. 기존 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 단색 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 금액 칸 보정 `[−][+]` 스텝 + 단축 금액 칩 — `MoneyInput.step` · `attachMoneySteps`
- **순수 Java `MoneyInput` 확장**: `step(raw, delta)`(유효한 금액에 더해 새 ASCII 숫자 글자 반환, 빈 칸·비숫자는 0원에서 시작, long 범위는 포화), `stepLabel(delta)`(`−1만`·`+5만`·`+10만`·`+1,000`), `stepDescription(delta)`(접근성용 `금액 1만 원 더하기`), `STEPS_SALARY`(5칸: −10만·−1만·+1만·+5만·+10만), `STEPS_HOURLY`(4칸: −100·+100·+500·+1,000), `STEP_*` 상수.
- **범위 초과·음수는 기존 규칙 그대로**: `step`은 조용히 자르지 않고 결과 글자를 그대로 씁니다. 바로 위의 `MoneyCheck` TextWatcher가 `MoneyInput.state/errorText`로 즉시 인라인 오류("최대 100,000,000원까지 입력할 수 있습니다", "0원보다 작을 수 없습니다")를 띄우고 저장·추가·반영을 막습니다.
- **`MainActivity.attachMoneySteps`**: `MoneyCheck` 바로 위에 48dp 칩 줄(가로 스크롤)을 붙입니다. 입금·추가 지급·차감·계산기 월급·평균 월급·1일 평균임금·연간 상여금·연차수당·제외 금액·인상 예정액·목표 실수령액·스캔 확인·근무지 등 **금액 칸 21곳 전수**에 배선했고, 시급·통상시급·시급 환산 4곳은 100/500/1,000원 스텝을 씁니다. 칩을 누르면 입력칸 글자가 바뀌고 커서는 끝으로 갑니다.

### 2. 업데이트 카드 릴리스 링크·설치 요약 — `AppUpdater.releasePageUrl` · `shortSha` · `signerSummaryText`
- **`[릴리스 페이지 열기]` 버튼**: `UpdateCenter.latestUrl`(검증된 `html_url`)이 이 저장소 `https://github.com/WaraGe/PayCal/releases/...` 페이지일 때만 그 주소를, 아니면 고정 `releases/latest` 주소를 엽니다. `openReleasePage`는 `isAllowedReleasePageUrl`을 통과한 주소만 `ACTION_VIEW`로 넘기고, 브라우저를 열 수 없으면 주소를 클립보드에 복사합니다. 카드에 릴리스 페이지 주소도 캡션으로 보여 줍니다.
- **대기 APK 설치 요약**: `설치 요약: SHA-256 00421180c6e7… · 서명 일치` — 64자 SHA-256을 `shortSha`(앞 12자 + `…`)로 줄이고 `UpdateCenter.signerState` 결과를 `서명 일치/서명 불일치/서명 확인 불가`로 적습니다(기존 SHA-256 전문·대기 APK 메타 줄은 유지).
- **`formatBytes` 999,999 B 경계 수정(PadCTS v1.3.1 교차 패치)**: 반올림해 `1000.00`이 되는 값은 다음 단위로 올립니다 — `999,999 B` → `1.00 MB`(예전에는 `1000.00 KB`), `999,999,999 B` → `1.00 GB`, `999,999,999,999 B` → `1.00 TB`. 십진 `KB`/`MB`/`GB`/`TB`만 씁니다.

### 3. 홈 「지난주 복사」·급여일 D-day 배지 — `ShiftPlanner.copySameWeekdayLastWeek` · `PaydayCountdown` 재사용
- **「지난주 복사」 버튼**: 달력 아래 선택한 날 요약 패널의 원탭 기록 바 아래에 48dp 전폭 버튼을 추가했습니다. 누르면 그 날짜의 7일 전 같은 요일 근무를 `ShiftPlanner.copySameWeekdayLastWeek`으로 복사하고 건수 안내(없으면 "지난주 같은 요일에 복사할 근무가 없습니다")를 띄웁니다.
- **급여일 D-day 배지 탭 이동**: 월 예상 실수령액 띠 오른쪽에 `PaydayCountdown.nearest`의 `D-N`/`지급일!` 배지를 두고, 누르면 급여·통계 탭(정산 요약의 D-day 배지·다음 지급일)으로 이동합니다. 급여일이 설정된 근무지가 없으면 배지를 그리지 않습니다. 띠 자체의 급여 탭 이동은 그대로입니다.

### 4. 교차 패치·감사 (PadCTS v1.3.1·PadFont v1.3.0·PadRemote v0.1.20)
- **`AppUpdater.isAllowedCheckUrl` 경로 제한**: 호스트만 보던 것을 이 저장소 경로로 좁혔습니다 — `api.github.com`은 `/repos/WaraGe/PayCal`, `github.com`은 `/WaraGe/PayCal` 아래만(다른 저장소·dot segment·공백/제어/FORMAT·2048자 초과·양끝 공백 거절). `parseReleaseJson`의 `html_url` 필터와 `UpdateCenter.latestUrl` 재검증도 같은 규칙을 씁니다.
- **`fetchLatestApi` 첫 URL 포함 전 홉 검증**: 리다이렉트를 최대 5홉(`MAX_REDIRECT_HOPS`) 직접 따라가며 **첫 URL과 모든 홉**을 `isAllowedCheckUrl` 정책으로 검사합니다(`fetchLatest()`는 운영 정책, 테스트 서버는 loopback만 허용하는 정책을 주입).
- **`tagFromLatestPageBody` 저장소 스코프**: 200 `/releases/latest` HTML 폴백에서 이 저장소 `/WaraGe/PayCal/releases/tag/<숫자 버전>` 링크만 읽습니다(`isValidVersion`: 점 숫자 버전·선택적 `-pre`, `evil`·`v..2` 거절, 상한에서 잘린 후보 버림). 다른 저장소 링크뿐이면 실패로 처리합니다. 기존 `readHtmlTag(InputStream, int)` 스트림 스캐너는 옛 규칙 그대로 테스트에 남기고, 1인자 `readHtmlTag(InputStream)`이 새 저장소 스코프 스캐너(`readHtmlTagScoped`)를 탑니다.

### 5. 저장·검증
- JVM 단위 테스트 **2,911/2,911 PASS** (기존 2,874 유지 + v0.4.7 회귀, `v047Audit`).
- 매니페스트 `versionCode 47` / `versionName 0.4.7`, `AppUpdater.USER_AGENT` `PayCal/0.4.7`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.7.md`, `docs/SOURCES.md` 44절, 6개 언어 README v0.4.7·`PayCal-0.4.7.apk`.
- 릴리스 자산 `PayCal-0.4.7.apk`(9,945,881 bytes = 9.95 MB, 1 MB = 1,000,000 B, SHA-256 `c78076517adf991c8928d743081a5a456262a598f9cc75ed5b11263ca5ab8b10`) — GitHub Releases `Latest`.
- 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5…6470`)·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로. 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.
- **실기기 미검증**: OPD2515에서의 금액 보정 칩 터치·키보드 유지, 범위 초과 인라인 오류 표시, 업데이트 카드 릴리스 페이지 버튼·설치 요약 표시, 「지난주 복사」·D-day 배지 터치 이동은 이 빌드 환경(KVM·에뮬레이터 없음)에서 실행 검증하지 못했습니다.

### v0.4.8 개선 후보
1. **실기기 금액 칩 감각 다듬기**: OPD2515에서 스텝 칩 줄의 가로 스크롤·칩 높이 48dp·입력칸 포커스/키보드 유지 여부를 확인하고, 자주 쓰는 칸(월급·시급)에는 칩 순서를 줄이기.
2. **업데이트 카드 릴리스 링크 공유·체인지로그 보기**: `[릴리스 페이지 열기]` 옆에 주소 복사·공유를 추가하고, 대기 APK 설치 요약에서 SHA-256 전문을 접이식으로 정리.
3. **홈 반복 기록 확장**: 「지난주 복사」 직후 [되돌리기] 막대 연결(복사 건 일괄 되돌리기)과 요일 반복 칩을 한 줄로 묶기.

## v0.4.6 — 2026-12-29

`versionCode 46`. **금액 입력칸 전수 검증(MoneyCheck — 상한 초과·음수·비숫자 인라인 오류 + 저장 차단) + 입력 초안(Draft) 보존 + 교차 패치(PadCTS v1.3.0·PadFont v1.3.0·NextStop v0.1.22·SmoothOS v0.3.9) + 360dp 달력 칸 글자 맞춤 + 원탭 되돌리기 경합 보호** — v0.4.5 보고의 v0.4.6 후보 ①(금액 칸 상한 초과 안내)을 반영하고, 모든 금액 입력칸이 상한(`PayStore.MAX_*`)을 넘는 값을 조용히 상한값으로 바꿔 저장하던 것을 **"최대 100,000,000원까지 입력할 수 있습니다" 인라인 오류 + 토스트 + 저장 차단**으로 바꿨습니다. 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 단색 배경·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 금액 입력칸 전수 검증 — `MoneyInput` 확장 + `MoneyCheck`
- **순수 Java `MoneyInput` 확장**: `state(raw, min, max)`(EMPTY/VALID/INVALID/RANGE), `isValid`, `value`, `errorText(raw, label, min, max)` — ASCII 숫자와 천 단위 쉼표·끝의 「원」만 받고, 문자·소수점·전각/아랍어 숫자는 비숫자 오류, 음수는 "0원보다 작을 수 없습니다", 상한 초과는 "최대 100,000,000원까지 입력할 수 있습니다", 하한 미만은 "최소 1원 이상이어야 합니다", 빈 칸은 "값을 입력해 주세요"로 구분합니다. 18자리 초과·`Long` 범위 초과도 상한 초과로 처리합니다. 기존 `parse`·`clamp`·`parseClamped`는 백업·옛 경로 호환용으로 유지합니다.
- **`MainActivity.MoneyCheck`·`attachMoneyCheck`·`requireMoney`**: 입력 중 인라인 오류 줄을 바로 갱신하고, 저장·추가·반영 직전 `requireMoney`가 오류를 다시 보이며 토스트로 알리고 차단합니다. 잘못된 금액은 계산 미리보기에도 쓰지 않습니다(`valueOrZero`).
- **적용 위치(전수)**: 입금 기록 추가(1~100,000,000원) · 추가 지급·차감 금액(1~100,000,000원) · 연봉·퇴직금 간편 계산 월급 · 퇴직금 정밀 계산 평균 월급·1일 평균임금·연간 상여금·연간 연차수당·제외 금액·인상 예정액 · 목표 실수령액 역산 · 시급 환산 · 스캔 확인 시급·식대 · 근무지 시급·식대·월 기본급·월 고정 수당·월 비과세 식대·통상시급·결근 차감·월 목표 실수령액. 모든 `Math.min(PayStore.MAX_*, parseMoney(...))` 침묵 클램프와 `parseMoney` 호출을 없앴습니다.
- **빠른 금액 칩·단축 입력**: 최저시급 빠른 칩(2026 10,320원·2027 10,700원)과 추가 지급 프리셋 칩은 같은 `EditText`에 글자를 넣어 같은 TextWatcher 검증을 탑니다. 이번 버전 기준 별도의 `[−][+]` 금액 스텝 버튼은 없으므로(숫자 스텝은 날짜·시간 휠에만 있음) 새 스텝을 만들지 않고 기존 칩 경로를 검증으로 고정했습니다.

### 2. 입력 초안(Draft) 보존 — `NumberInput.Draft`·`MoneyInput.Draft`
- **순수 Java 초안 클래스**: `NumberInput.Draft.of/ofDecimal`(raw·state·message·valid·dirty), `MoneyInput.Draft.of` — 제어 문자를 버리고 최대 글자 수만큼만 보관하며 검증 전 원문과 오류를 함께 들고 있습니다.
- **메인 계산기 칸(연봉·퇴직금·목표 실수령·시급 환산) 11개**: `calcIntDrafts`·`calcMoneyDrafts`에 초안을 보관해 탭 이동·`render()`·`onPause`·`onConfigurationChanged`(언어/테마)·`recreate()`·`onSaveInstanceState` 재생성에도 입력 중 글자와 인라인 오류를 복원합니다(저장 전에는 값으로 적용하지 않음).
- **열린 입력 폼 3종**: 추가 지급·차감(`adj`)·근무지(`wp`)·스캔 확인(`scan`) 폼이 `activeDialogFormDraft`로 입력 중 글자를 잡아 두고, 야간/주간 테마 전환(`rethemeOpenDialog`)과 액티비티 재생성(`onSaveInstanceState` → `restoreOpenDialogs`) 뒤에도 같은 글자·오류로 다시 엽니다.

### 3. 교차 패치 (PadCTS v1.3.0·PadFont v1.3.0·NextStop v0.1.22·SmoothOS v0.3.9)
- **`TabBarMath.crossedBoundary` 같은 칸 오인 햅틱 수정**: 끌고 있는 알약이 이동할 때 `Math.floor(prev) != Math.floor(next)`로 **실제로 탭 경계를 넘을 때만**(`BOUNDARY_HAPTIC_MIN_MS=45` 간격) 가벼운 `CLOCK_TICK`을 울립니다. 같은 칸 안 이동(1.1→1.9)은 울리지 않습니다. `ACTION_MOVE`의 NaN 좌표도 알약을 첫 탭으로 끌어당기지 않습니다. `scaleRectInside`·`isTapWithin`·`elasticScale` NaN 방어는 v0.4.4 그대로 유지(회귀 고정).
- **`AppUpdater` 태그 `Location` 검증·수동 5홉**: `isAllowedTagLocation`·`hasSafePath`로 이 저장소(`WaraGe/PayCal`)의 `/releases/tag/` 경로만 허용 — protocol-relative `//evil.example/...`, 다른 저장소 `/Other/Repo/...`, `..` 구간, 공백·제어/형식 문자를 거절합니다. `fetchLatestTag`가 리다이렉트를 최대 5홉(`MAX_REDIRECT_HOPS`)까지 직접 따라가며 모든 홉을 `isAllowedUpdateUrl`로 검증합니다. API 확인의 수동 5홉·`safeRedirectUrl`도 같은 상수를 씁니다.
- **업데이트 카드 정보**: `AppUpdater.summarizeLine`(릴리스 노트를 ` · `로 이은 한 줄 요약)·`formatBytes`(십진 `KB`/`MB`/`GB`/`TB`만, 이진 단위 금지), `UpdateCenter.latestApkSize`(`latest_apk_size` 저장), `PendingMeta`/`pendingMeta`(대기 APK의 `getPackageArchiveInfo` 버전명·버전 코드·최소 SDK·바이트 크기)를 UPDATE 카드에 표시합니다.

### 4. 홈 달력·원탭 기록 다듬기
- **360dp 좁은 화면 글자 맞춤**: `NarrowLayout.calendarCellTextMaxChars`(칸 내용 폭 ÷ 0.65×sp×배율)로 칸 글자 수 예산을 잡고, 연장 태그는 `HomeCalendar.fitCellText`로 줄이며 최대 `…`로 자릅니다. 예상 금액은 `HomeCalendar.cellPayLabel`이 기본 `12.5만` 표기를 유지하되 예산을 넘으면 `13만`·`1.2억`·`…` 순으로 줄입니다. 연장·금액 줄에 `ellipsize=END`를 더했습니다.
- **5초 [되돌리기] 연속 입력 경합 보호**: `HomeCalendar.Undo`에 원탭 기록이 만든 결과 상태(`newStartMin/newEndMin/newBreakMinutes/newSpecialWork`)를 기록하고, `undo()`는 근무가 그 뒤 다른 입력으로 바뀌었으면 엉뚱한 값을 덮어쓰지 않고 거절합니다. 빠른 연속 [연장 +] 뒤에는 최신 되돌리기만 유효합니다.

### 5. 저장·검증
- JVM 단위 테스트 **2,874/2,874 PASS** (기존 2,841 유지 + v0.4.6 회귀, `v046Audit`). 검사: MoneyInput 상태·문구·초안, NumberInput.Draft, crossedBoundary(같은 칸 −1·경계 통과), AppUpdater 태그 Location(protocol-relative·다른 저장소·`..` 거절)·5홉, summarizeLine·formatBytes, UpdateCenter/카드 소스 계약, cellPayLabel·fitCellText·360dp 글자 예산, Undo 경합 거절, Draft 보존 소스 계약.
- 매니페스트 `versionCode 46` / `versionName 0.4.6`, `AppUpdater.USER_AGENT` `PayCal/0.4.6`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.6.md`, `docs/SOURCES.md` 43절, 6개 언어 README v0.4.6·`PayCal-0.4.6.apk`.
- 릴리스 자산 `PayCal-0.4.6.apk`(9,941,785 bytes = 9.94 MB, 1 MB = 1,000,000 B, SHA-256 `00421180…f87925`) — GitHub Releases `Latest`.
- 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5…6470`)·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로. 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.
- **실기기 미검증**: OPD2515에서의 금액 칸 인라인 오류 표시·키보드 동작, 초안 복원(테마 전환·재생성), 360dp 달력 칸 금액·태그 표시, 드래그 경계 햅틱 체감, 업데이트 카드 정보 표시는 이 빌드 환경(KVM·에뮬레이터 없음)에서 실행 검증하지 못했습니다.

### v0.4.7 개선 후보
1. **실기기 금액 칸 감각 다듬기**: 금액 스텝 버튼 `[−][+]`(1만 원/10만 원)과 단축 금액 칩(＋5만·＋10만)을 `MoneyCheck` 위에 얹어 원탭 보정.
2. **업데이트 카드 릴리스 링크·설치 요약**: `UpdateCenter.latestUrl`을 카드에 열린 링크로 보여 주고, 대기 APK 설치 요약(짧은 SHA + 서명 일치)과 릴리스 페이지 열기 버튼 추가.
3. **홈 「지난주 복사」·D-day 탭 이동**: 같은 요일 연속 반복을 한 번에 채우는 칩과 급여일 D-day 탭 시 급여 탭 이동(v0.4.4 후보 ③ 계속).

## v0.4.5 — 2026-12-29

`versionCode 45`. **날짜·시간 직접 입력(휠 + 숫자 탭 키패드) + 범위 밖 값 오류 차단 + 홈 월 요약 1줄** — 성욱님 지시("paycal은 날짜랑 시간 눌릴때 선택 가능하셔나 한칸씩 위아래로 선택 가능한 섹션 추가했지? 전부다 그 기능이 들어가야한다? 눌려서 숫자편집도 가능하게해야해. 예를들면 13월이나 32일 이상눌리면 잘못됬다고 알려줘야하고.")를 모든 날짜·시간·숫자 칸에 반영하고, PadCTS v1.2.8·PadGuard v0.2.5 교차 패치와 홈 월 띠 1줄 요약을 더했습니다. 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 캔버스·선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 모든 날짜·시간 선택 — 달력/휠 + 한 칸씩 위아래 + 숫자 탭 키패드
- **날짜 피커(`openDatePicker`)**: 기존 달력 위에 **연(1900~2999)·월(1~12)·일(1~31) NumberPicker 휠 3개**를 추가했다. 휠을 위아래로 밀어 한 칸씩 고르기 · 숫자를 눌러 키패드로 직접 입력 · 달력 날짜 탭이 서로 맞춰지고 [오늘]·「선택한 날짜」 줄이 즉시 갱신된다.
- **시간 피커(`openTimePicker`)**: 시 00~23·분 00~59 휠 + `[00][15][30][45]` 분 칩. 내부 EditText에 24시·25시·60분·비숫자를 직접 입력하면 인라인 오류 + 토스트로 알리고 [확인]을 막는다.
- **연·월 피커(`openMonthPicker`)**: 연·월 휠의 13월·0월·비숫자 직접 입력도 같은 규칙으로 막는다.
- **조용한 보정 제거**: 새 순수 Java `NumberInput`(엄격 정수 판정·EMPTY/VALID/INVALID/RANGE·명시적 오류 문장)과 `DateTimeInput.dateError/dateTextError/timeError/timeTextError`가 `13월`·`0월`·`32일`·`0일`·`2025-02-29`(평년)·`2026-02-30`·`2026-04-31`·`24시`·`25시`·`60분`·비숫자를 거부하고 `2024-02-29`(윤년)·`2026-01-31`·`00:00`·`23:59`는 허용한다.
- **NumberPicker 내부 EditText 검증(`WheelField`·`bindWheel`·`setWheelValue`)**: 기본 포커스 리스너가 포커스 아웃 때 범위 밖 글자를 이전 값으로 되돌리던 동작을 대체해 실제 입력 글자를 읽어 검증한다. `pickerShell`은 `PickerConfirm`(boolean)으로 바뀌어 [확인]이 false면 다이얼로그를 닫지 않는다.

### 2. 나머지 숫자 칸 전수 점검 — `NumberCheck`/`DecimalCheck`
- `attachNumberCheck`/`attachDecimalCheck`로 인라인 오류 줄을 붙이고 저장을 막는다: 근무 편집·반복 패턴·템플릿의 휴게시간(분) 0~1440, 스캔 확인의 휴게시간 0~600·정산 시작일 1~28·급여 지급일 0~31, 근무지 편집의 고정 휴무일 0~31·연간 유급휴가 0~365(소수)·기본 휴게시간 0~600·정산 시작일 1~28·급여 지급일 0~31, 퇴직금 간편 계산의 재직 개월 수 0~1200.
- 금액 칸은 기존 `MoneyInput`·`PayStore.MAX_*` 상한을 유지하고, 귀속 월(yyyy-MM)은 `PayAdjustment.normalizeMonth`가 형식을 검증한다.

### 3. 홈 월 요약 띠 — 1줄 컴팩트 요약
- `HomeCalendar.monthStrip`이 기존 계산을 재사용해 띠 아래에 **전월 대비**(`MonthCompare`) · **목표 달성률**(`GoalProgress`) · **급여일 D-day**(`PaydayCountdown`)를 ` · `로 이어 한 줄로 보여 준다(예: `전월 +124,500원 (+6.4%) · 목표 72% · 급여일 D-5`). 항목이 없으면 그 항목만 빠지고 모두 없으면 줄을 그리지 않으며, 띠 높이 예산 48dp는 유지한다.

### 4. PadCTS v1.2.8·PadGuard v0.2.5 교차 패치
- **크리스탈 유리 `setAlpha` 알파 배수**: `LiquidGlassDrawable.setAlpha()`가 Paint.setAlpha로 반투명 유리 알파를 덮어쓰던 버그를 `UiTokens.scaleAlpha` 배수 곱으로 고쳤다. 테두리·스펙큘러 림·상단 렌즈 그라데이션도 배수로 다시 계산하고 `setAlpha(255)`면 원래 색 그대로다.
- **AppUpdater 릴리스 노트 정제·`html_url` 검증**: `summarizeBody`가 ANSI/VT 이스케이프·C0/C1 제어 문자·양방향/제로폭 FORMAT 문자·U+2028/U+2029를 걷어 낸 뒤 마크다운을 정리한다. `html_url`은 https의 `github.com`·`api.github.com`만 남기고 아니면 버리며, `isSafeWebUrl`·`hasUnsafeUrlChars`가 URL 백슬래시·공백·제어·FORMAT·user-info를 거절한다. `UpdateCenter.latestUrl`도 읽을 때 다시 검증한다.
- **가로모드 상단 바 960dp 정렬**: `Views.clamped`/`clampedFrame`, 달력 페이지도 960dp 폭 상자(가운데 정렬)로 묶고 상단 바 좌우 여백을 페이지와 같은 왼쪽 시작선(16/24dp)으로 맞췄다. `NarrowLayout.contentLeftDp(1280)=184`·`800=24`·`360=16`.

### 5. 저장·검증
- JVM 단위 테스트 **2,841/2,841 PASS**(기존 2,800개 유지 + v0.4.5 회귀 41개, `v045InputAudit`). 검사: `v045InputAudit` — NumberInput·DateTimeInput 날짜/시간 경계(`13월`·`0월`·`32일`·`0일`·`2025-02-29` 거부·`2024-02-29` 허용·`2026-04-31` 거부·`24시`·`25시`·`60분` 거부), `monthStrip`, `UiTokens.scaleAlpha`, `AppUpdater` 릴리스 노트 정제·`html_url`·백슬래시 URL 거절, `contentLeftDp`, 피커·숫자 칸 소스 계약.
- 매니페스트 `versionCode 45` / `versionName 0.4.5`, `AppUpdater.USER_AGENT` `PayCal/0.4.5`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.5.md`, `docs/SOURCES.md` 42절, 6개 언어 README v0.4.5·`PayCal-0.4.5.apk`.
- 릴리스 자산 `PayCal-0.4.5.apk`(9,933,593 bytes = 9.93 MB, 1 MB = 1,000,000 B, SHA-256 `075ef30d…c9ef`) — GitHub Releases `Latest`.
- 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5…6470`)·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로. 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.
- **실기기 미검증**: OPD2515에서의 연·월·일 휠 높이·키패드 포커스 이동, 13월·32일 인라인 오류 표시, 홈 월 띠 1줄 요약 줄바꿈, 가로모드 상단 바 정렬은 이 빌드 환경(KVM·에뮬레이터 없음)에서 실행 검증하지 못했습니다.

### v0.4.6 개선 후보
1. **실기기 날짜·시간 입력 감각 미세 조정**: 연·월·일 휠 높이(112dp)·키패드 전환, 잘못된 값 진동 강조, `[연장 +]` 한 번에 더하는 시간 선택(1시간/30분).
2. **금액 입력칸 상한 초과 안내**: `MoneyInput`이 상한 초과 시 조용히 상한값으로 저장하는 것을 "최대 100,000,000원까지 입력할 수 있습니다" 인라인 오류로 차단.
3. **홈 위젯·연속 기록**: 이번 달 예상 실수령액·오늘 원탭 기록 위젯, 같은 요일 연속 반복 「지난주 복사」 칩, 급여일 D-day 탭 시 급여 탭 이동.

## v0.4.4 — 2026-12-29

`versionCode 44`. **원탭 기록 되돌리기(Undo) + 월 이동 뒤 선택일 유지 + reference-skills 심층 감사 수정** — v0.4.3 홈(달력)의 원탭 기록 바를 더 쓸 수 있게 다듬고, 금액·날짜·분할 입금·OCR 마스킹·업데이트 리다이렉트 호스트·크리스탈 유리 탭바 경계를 다시 감사해 실제 결함을 고쳤습니다. 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)·순수 `#FFFFFF`/`#000000` 캔버스·서리 블러 0%의 선명한 크리스탈 유리 하단바는 그대로입니다.

### 1. 원탭 기록 되돌리기(Undo) — `HomeCalendar.Undo`

- v0.4.3의 선택한 날 원탭 기록 바(`[정상]` `[연장 +]` `[휴무]` `[상세]`)로 기록한 직후, 하단 탭바 바로 위에 **`[되돌리기]` 막대**가 5초 동안 나타납니다(`UNDO_SHOW_MS = 5000`). 막대의 **[되돌리기]** 버튼(48dp)을 누르면 방금 바꾼 것만 정확히 이전 상태로 돌립니다 — 추가한 정상 근무·특근은 지우고, `[연장 +]`로 종료 시각을 늘린 근무는 **이전 종료 시각·휴게·특근 표시**로 되살리고, `[휴무]`는 추가한 휴무를 지우고 그때 특근으로 바꿔 표시한 근무만 되돌립니다(원래 특근이던 근무는 그대로).
- 다른 조작으로 화면을 다시 그리거나(date 탭·탭 이동·편집 등) 5초가 지나면 막대가 사라지고 되돌리기 기회가 끝납니다. 실패한 원탭 기록은 되돌리기 정보가 없습니다.
- `HomeCalendar.Undo`(순수 Java): `addedShiftId`·`addedLeaveId`·`changedShiftId`·`prevEndMin`·`prevBreakMinutes`·`prevSpecialWork`·`markedShiftIds`와 `HomeCalendar.undo(PayData, Undo)`. 새 파일·새 의존성·새 권한 없음.
- 벤치마크: Shifty(«Change a day in two taps … with Undo right there», «one Undo puts them all back»), CareShiftER(«Undo appears after supported schedule changes … before another change replaces the action», «Undo is not retained after closing and reopening the app»), ShiftPay(«Tap a day again to clear it, and undo up to 20 steps»), Turnly(«undo your last stroke»), 123Shift(«undo or redo») — `docs/SOURCES.md` 41절.

### 2. 달력·접근성 다듬기

- **월 이동 뒤 선택일 「일」 유지** (`HomeCalendar.monthDayAfterSwipe`): 달력을 좌우로 밀거나 `<` `>`로 달을 옮겨도 보던 날의 「일」을 유지합니다. 새 달에 그 날이 없으면 말일로 맞춥니다(예: 1/31 → 2/28, 윤년 2028-02-29). 예전에는 달을 옮길 때마다 1일(이번 달이 아니면)로 선택이 풀렸습니다.
- **달력 칸 TalkBack 정리**: 근무가 있는 날에만 `, 길게 누르면 그날 근무를 다른 날로 복사` 안내를 붙입니다(근무가 없는 날은 길게 눌러도 복사할 것이 없는데 안내가 붙어 있었습니다).
- 하단 크리스탈 유리 탭바(서리 블러 0%·스펙큘러 림·상단 렌즈·1.07배·스프링·햅틱)와 여백 5대 공식은 그대로입니다.

### 3. reference-skills 5종 심층 감사 — 찾은 실제 결함과 수정

- **GeminiOcr 마스킹 누락 (`PREFIX_SECRET_VALUE`)** — `{"password": hunter2}`, `{'token': abcdef}`, `"x-api-key": sk-…`, `"Authorization": Bearer …`, `"session_id": 123456789`처럼 **따옴표로 감싼 키 뒤에 따옴표 없는 값**이 오면 키 바로 뒤에 `=`/`:`가 와야 하는 예전 패턴이 맞지 않아 값이 그대로 노출됐습니다. 키 뒤의 닫는 따옴표를 선택으로 두어 가립니다. 따옴표 없는 값의 문자 집합에서 중괄호 `{` `}`도 빼 JSON 구두점을 삼키지 않게 했고, `password_reset`·`mytoken=`·`token-ish` 같은 거짓 양성은 그대로 두지 않습니다.
- **AppUpdater 리다이렉트 호스트 검증** — `safeRedirectUrl`이 http/https이기만 하면 **임의의 호스트**로의 리다이렉트를 그대로 따라갔고, API 확인은 `setInstanceFollowRedirects(true)`로 자동 리다이렉트를 허용했습니다. 이제 업데이트 확인·다운로드는 **`https`의 GitHub 호스트(`github.com`·`api.github.com`·`codeload.github.com`·`*.githubusercontent.com`)와 로컬 테스트 서버(loopback)**만 허용합니다(`isAllowedUpdateUrl`·`isTrustedUpdateHost`·`isLoopbackHost`). 공개 http 다운그레이드·닮은 꼴 도메인(`github.com.evil.example`, `evilgithubusercontent.com`)은 거절하고, API 확인은 호스트를 검증한 최대 5홉 수동 리다이렉트로 바꿨으며, `fetchLatestTag`도 Location 호스트를 검증합니다. `downloadBytes`는 첫 주소부터 검사합니다.
- **LiquidGlassTabBar 경계 안전성** — ① 단순 탭(비드래그)이 `ACTION_UP`의 x 좌표만 보고 탭을 골라, 바 위를 누른 뒤 아래로 끌어 바 밖에서 떼면 다른 탭이 눌렸습니다 → `TabBarMath.isTapWithin`(바 안·터치 슬롭 안)일 때만 `indexAtX`로 탭을 고르고 아니면 취소합니다. ② 두 번째 손가락이 떨어질 때(`ACTION_POINTER_UP`) 남은 손가락 좌표로 탭이 바뀌지 않게 제스처를 취소합니다. ③ 넓은 화면(탭 바 520dp)에서 무게 1.07배로 커진 선택 알약이 캡슐 유리 밖으로 약 0.48dp 넘어가 잘리던 것을 `TabBarMath.scaleRectInside`로 캡슐 경계 안에 자릅니다(onDraw 할당 없음). ④ `elasticScale`은 NaN 위치에서 1.0을 돌려줍니다.
- **HomeCalendar.defaultShift 0분 근무 버그** — 시작=종료인 손상된 최근 근무(0분)를 기본 시간 틀로 삼으면 `end <= start → +1440`이 적용되어 `[정상]`·`[연장 +]`가 09:00~익일 09:00(24시간)을 만들었습니다. 0분 근무는 건너뛰고, 24시간을 넘긴 손상된 종료 시각은 24시간 상한으로 맞춥니다.
- **확인 결과 이상 없음(회귀 테스트로 고정)**: `DepositLedger` 분할 입금 선택·합계·차액(`safeDiff`)·손상 입금일 라벨, `Severance` 재직일수·3개월 평균임금·3/12 가산·퇴직소득세 구간·시점 비교, `PayRules.won`/`manwon`/`hoursShort` 경계, `DateTimeInput` 날짜·시각 경계, `Payslip.cleanDate`.

### 4. 저장·검증

- JVM 단위 테스트 **2,800/2,800 PASS**(기존 2,763개 유지 + v0.4.4 회귀 37개). 검사: `v044Audit` — Undo(추가·연장 수정·휴무 특근 표시·이미 특근이던 근무 유지·null/실패), `monthDayAfterSwipe`(월 이동·말일·윤년), 달력 칸 TalkBack 문구, GeminiOcr 6종 가림 + 거짓 양성 3종, AppUpdater 호스트 규칙·`safeRedirectUrl`·`downloadBytes`·`fetchLatestApi` 수동 리다이렉트·`fetchLatestTag` 거부(로컬 HTTP 서버), `isTapWithin`·`scaleRectInside`·NaN 방어·탭 바 소스 계약, `defaultShift` 0분·24시간 초과 방어.
- 매니페스트 `versionCode 44` / `versionName 0.4.4`, `AppUpdater.USER_AGENT` `PayCal/0.4.4`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.4.md`, `docs/SOURCES.md` 41절, 6개 언어 README v0.4.4·`PayCal-0.4.4.apk`.
- 릴리스 자산 `PayCal-0.4.4.apk` · `PayCal-0.4.4.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 서명키 재사용(SHA-256 `ace365e5…6470`)·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로. 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.
- **실기기 미검증**: 이 빌드 환경(KVM·에뮬레이터 없음)에는 Android 기기가 없어 OPD2515에서의 [되돌리기] 막대 위치·5초 자동 숨김·터치 감각, 월 스와이프 뒤 선택일 유지 화면, 탭 바 탭 경계/다중 손가락/1.07배 알약 자름, 달력 칸 TalkBack 낭독은 직접 실행 검증하지 못했습니다. 순수 Java 테스트·소스 계약·로컬 HTTP 서버 검증만 확인했습니다.

### v0.4.5 개선 후보

1. **실기기 감각·문구 미세 조정**: OPD2515에서 [되돌리기] 막대 높이·글자 줄임, 원탭 기록 바 `[연장 +]`의 한 번에 더하는 시간(2시간 고정 vs 1시간/30분 선택 — 길게 누르기 메뉴), `[정상]` 기본 시간을 근무지별 템플릿과 연결.
2. **월 급여 목표·전월 대비 1줄 요약을 홈 띠에**: 월 예상 실수령액 띠에 목표 달성률과 지난달 대비 증감(`MonthCompare` 재사용)을 짧게 붙이고, 길게 누르면 급여일 D-day를 보여 주기.
3. **위젯·연속 기록**: 홈 화면 위젯에 이번 달 예상 실수령액과 오늘 원탭 기록 버튼, 같은 요일 연속 반복 근무를 한 번에 채우는 「지난주 복사」 칩.

## v0.4.3 — 2026-12-28

`versionCode 43`. **홈(달력) 탭 = 꽉 찬 메인 캘린더 + 선택한 날 원탭 기록 바** — 실기기 피드백("음 조금 더 다듬어야 할 것 같은데 뭔가 빠진 느낌이야. 달력 느낌은 좋은데 … 이건 달력인 캘린더(홈)이 메인이니까 여기를 좀 더 강조해서 변경해야 할 것 같고 더 변경해야 할 점을 찾아야 할 것 같아")를 반영해 홈을 다시 짰습니다. 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. 홈 = 꽉 찬 살아 있는 메인 캘린더
- **상단 컴팩트 헤더**: `< 2026년 12월 ▾ >` 아래에 근무지 1줄 + `+` 근무 추가·테마 전환(48dp)을 한 줄로 모았습니다.
- **컴팩트 월 예상 실수령액 요약 띠**(예: `2,619,527원 · 근무 18일 · 연장 50h`): 18sp 볼드 금액(tabular-nums) + 12sp 보조 문구, 48dp 터치 영역 · 누르면 급여·통계 탭으로 이동. 기존 38sp 히어로 + `오늘 근무 기록` 큰 CTA를 대체합니다.
- **풀-폭 메인 클린 달력**: 격자선·카드 박스 0% 유지, 각 날짜 칸에 — 은은한 상태 점(4dp, 근무지 색·휴가·공휴일·결근) + 짧은 태그 `16-22`/`연차`/`반차`/`휴무`/`휴무+`/공휴일 이름 + 연장·특근 태그 `연+2`/`연+1.5`/`특근` + 예상 일당·수당 숫자(`12.5만`, tabular-nums, 가산 0원 정직원 기본 시간 안은 생략). 오늘은 2dp 원형 링, 선택한 날은 반전 원 + 은은한 표면(`op_choice_fill`) 하이라이트.
- **달력 바로 아래 「선택한 날 요약 + 원탭 빠른 기록 바」**: 선택한 날(예: `12월 28일 (월)`)의 시간·예상 금액(예: `16:00~22:00 · 6시간` · `61,920원` / 정직원 `기본급` / 연장 `+36,364원`)을 보여 주고, **`[정상]` · `[연장 +]` · `[휴무]` · `[상세]`** 버튼(높이 48dp·간격 8dp·13sp medium·접근성 설명)으로 탭을 옮기지 않고 기록·편집합니다.
  - `[정상]`은 정직원 기본 출퇴근 시간(예: 16:00~22:00) → 그 근무지 최근 근무 시간 → 09:00~15:00 순으로 정상 근무를 추가하고, `[연장 +]`는 종료 시각을 +2시간(24시간 상한), `[휴무]`는 정기 휴무를 기록하며 근무가 있으면 특근으로 표시합니다. 이미 근무·휴가·휴무가 있으면 덮어쓰지 않고 안내합니다.
  - 날짜를 누르면 **선택만** 하고 바로 아래 바가 즉시 바뀝니다. 전체 편집 창은 `[상세]`로 열고, 길게 누르기 빠른 복사·스와이프 월 이동은 유지합니다.
- 고정 휴무·연차·다가오는 공휴일 안내는 달력 아래로 내려 달력을 주인공으로 만들었습니다. 출근 중 LivePay 배지는 그대로 달력 위에 붙습니다.
- `NarrowLayout.CALENDAR_CHROME_DP = 410`(시스템 48 + 상단바 48 + 페이지 위 8 + 헤더 48+8 + 요약 띠 48+8 + 원탭 바 106+8 + 독 80) · 최소 주 행 44dp 바닥(`calendarMinGridHeightDp`) · `CalendarCellFit`을 `showTag/showOvertime/showPay` 줄 예산으로 재설계.

### 2. 문구·원탭 로직 순수 Java `HomeCalendar` + reference-skills 점검
- 새 `HomeCalendar.java`(순수 Java): `payBand`, `timeTag`/`overtimeTag`/`leaveTag`/`cellTag`/`extraTag`, `dayView`, `addNormal`/`addOvertime`/`addOff`, `quickWorkplaceId`, `defaultShift`. 원탭 기록도 기존 편집 창 규칙(보관 근무지 거부·휴가/결근/휴무 덮어쓰기 방지·24시간 상한)을 그대로 따릅니다.
- **reference-skills(`/workspace/reference-skills/README.md`) 점검**: `ponytail` 단일 진실 공급원 — `NarrowLayout`의 독 상수(`DOCK_HEIGHT_DP` 64→`UiTokens.TAB_HEIGHT_DP` 56, `DOCK_MARGIN_DP` 14→`UiTokens.TAB_MARGIN_BOTTOM_DP` 16, `PAGE_BOTTOM_DP`→`UiTokens.PAGE_BOTTOM_DP`)을 실제 `Views` 값과 일치시켰습니다(`footerToDockGapDp()` 64). `security-audit-skill` 진입점 변형 점검, `impeccable`/`taste-skill` 결과 옆 단위·버튼 가까이에 값, `ECC` 기록 순환을 반영했습니다.
- 하단 플로팅 탭바는 v0.4.2의 **선명한 크리스탈 유리**(서리 블러 0%·스펙큘러 림·상단 렌즈·1.07배·스프링·햅틱) 그대로입니다.
- JVM 단위 테스트 **2,763/2,763 PASS**(기존 2,724개 유지 + v0.4.3 회귀 39개). 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.

## v0.4.2 — 2026-12-28

`versionCode 42`. **화면 구조 전면 리디자인 + 선명한 크리스탈 유리 탭바 + 여백 5대 공식** — 실기기 피드백("눌리면 흐려지는데… 블러 빼고 선명한 반투명 유리, 아이폰 유리 특유의 반짝이는 테두리/렌즈 느낌", 이어 "전체 다 반투명으로 가자")과 "화면 구조 자체를 다 바꿔 달라"는 요청을 반영했습니다. 기능·데이터·권한 2개·불투명 다이얼로그·아이콘 5종·서명키(v3 전용)는 그대로입니다.

### 1. 첫 화면 · 목록 · 달력 전면 리디자인
- 카드 박스·장황한 설명문을 걷어 내고, 첫 화면은 순수 배경 위 **작은 라벨 + 38sp 초대형 볼드 히어로 실수령액(tabular-nums·−0.02em) + 1줄 요약(`근무 N일 · 연장 N · 입금 대조 전`) + 핵심 CTA 1개(`오늘 근무 기록`, 56dp 둥근 단색 캡슐)** 구성으로 다시 짰습니다.
- 1줄 헤더: 근무지 이름(여러 곳이면 `○○ 외 N곳`) + 테마 전환 아이콘. `+` 근무 추가는 가벼운 48dp 아이콘 링크로 CTA 옆에 둡니다.
- 섹션의 영문 오버라인(`SUMMARY`·`BREAKDOWN` …)과 긴 설명문을 화면에서 제거하고, 굵은 한글 제목 옆 **`?` 도움말**을 누르면 펼쳐지는 접이식 안내로 옮겼습니다(기존 `Views.disclosure` 아코디언은 그대로).
- **클린 달력**: 달력 칸의 카드 박스·격자선을 완전히 제거. 날짜 숫자·작은 근무 점·아주 작은 예상 금액(`12.5만`)만 남기고, 오늘은 2dp 원형 링, 선택일은 반전 원 하나. 공휴일·휴무/휴가·근무 시간 칩의 자세한 내용은 날짜 상세 창에 유지합니다.
- 출근 중(LivePay)·다가오는 휴무/공휴일 안내에서도 테두리 카드 박스를 없앴습니다.

### 2. 선명한 크리스탈 유리 탭바 — 서리 블러 0% · 불투명 반전 알약 0%
- `GlassDock`의 12dp `RenderEffect` 서리 블러와 캐시 스냅샷을 **완전히 제거**하고 스크롤 자동 숨김만 남겼습니다.
- `LiquidGlassDrawable`의 `STYLE_CAPSULE`에 아이폰 `UIGlassEffect` 감각의 **1.5dp 흰빛 스펙큘러 림 + 상단 렌즈 반사광**을 추가했습니다. 알파 `LinearGradient`는 탭바 유리 하이라이트 페인트에만 한정하며 앱 배경·카드·다이얼로그는 0% 그라데이션 그대로입니다.
- 선택 알약은 불투명 반전 알약이 아니라 **반투명 유리 알약**입니다 — 라이트 `rgba(0,0,0,0.09~0.14)`, 다크 `rgba(255,255,255,0.18~0.26)` + 1.25dp 스펙큘러 림 + 상단 렌즈. 바깥 캡슐은 라이트 흰빛 0.22~0.35 / 다크 흰빛 0.08~0.14.
- 선택 아이콘·글자 잉크는 라이트 `#111111` / 다크 `#FFFFFF`, 비선택은 muted 톤. 합성 유리 배경 대비를 테스트로 검증합니다(선택 ≥ 7:1, 비선택 ≥ 4.5:1).
- 드래그·터치 시 **1.07배(1.06~1.08)** 확대 + 감쇠 스프링 스냅 + `performHapticFeedback`(잡기 틱·탭/스냅 클릭). 소프트웨어 렌더링은 불투명 표면색 폴백.

### 3. 여백 5대 공식 · 접근성 · 버그 수정
- `@leem0gi` 두 번째 릴스 여백 5대 공식: ① 8·16·24dp만 ② 같은 묶음 8dp · 묶음 사이 24dp ③ 왼쪽 시작선 하나(16dp, 넓은 화면 24dp) ④ 버튼 터치 영역 최소 48×48dp ⑤ 인접 버튼 사이 최소 8dp.
- `UiTokens` 여백 토큰을 8·16·24dp 스케일로 정리(화면 좌우 16/24, 카드 안쪽 16/16, 섹션 24, 항목 8, 탭바 좌우·아래 16), `DialogLayout` 여백 24dp·버튼 48dp·목록 버튼 48dp·칩 48dp, 세그먼트·달력 상단 아이콘·「오늘」 알약·색상 선택 점·히스토리 행을 48dp 터치 영역으로 통일했습니다.
- **수정(단일 진실 공급원)**: `NarrowLayout.cardContentWidthDp`·`dialogInnerWidthDp`·`cardButtonTextWidthDp`·`pageSideDp`가 실제 `UiTokens`/`DialogLayout` 패딩과 어긋나던 예산 오류를 상수 직접 참조로 고쳤습니다. `Views.PageScrollView`의 블러용 draw 훅도 삭제했습니다.
- `UpdatePopup` 요약 글자 수 예산을 48dp 버튼·24dp 여백 기준으로 다시 계산했습니다.
- JVM 단위 테스트 전부 통과(기존 2,707개 유지 + v0.4.2 회귀 검사 추가). 용량 표기는 `KB`/`MB`/`GB`만 사용합니다.

## v0.4.1 — 2026-12-28

`versionCode 41`. **UI/UX 전면 개편 + 네이티브 리퀴드 글래스 플로팅 하단 탭 바** — 성욱님 피드백("uiux가 전체적으로 너무 후져보여 특히 paycal")과 `@leem0gi` 릴스 레퍼런스, `Kashifstar151/rn-liquid-glass-bottom-tabs`의 드래그·물방울 알약 원리를 순수 Android Java로 옮겨 "기능은 하나도 잃지 않으면서 눈으로 볼 때 확 세련되고 비싸 보이는 모노크롬 순수 화이트/블랙 앱"으로 탈바꿈했습니다. 새 권한·외부 의존성·서비스는 없고, 기존 기능·데이터·백업·서명키(v3 전용)·불투명 다이얼로그·아이콘 5종은 그대로입니다.

### 1. 네이티브 리퀴드 글래스 플로팅 탭 바 — `LiquidGlassTabBar` (신규, 순수 Android Java)
- **플로팅 캡슐 바**: 화면 아래에서 14dp(+시스템 내비게이션 인셋) 띄운 56dp 높이 pill 바, 좌우 18dp 여백, 바깥 반지름 **28dp**, 내부 패딩 **4dp**, 선택 알약 반지름 **24dp = 28 − 4 동심원 공식**(`UiTokens.tabPillRadiusDp()`).
- **드래그해서 탭 이동(`onTouchEvent`)**: 탭 바를 누르면 알약이 **1.05배**(1.04~1.06) 커지고, 좌우로 끌면 알약이 손가락을 따라 연속 이동(`TabBarMath.dragPosition`)하며 지나가는 탭 아이콘·라벨이 탄성 있게 커집니다(`TabBarMath.elasticScale`, 최대 +8%). 손을 떼면 가장 가까운 탭으로 **스프링 스냅**(`TabBarMath.springFraction`·`snapValue`, 260ms)과 함께 탭이 전환되고, 일반 탭 클릭은 즉시 전환(`indexAtX`)됩니다.
- **유리 질감 + 3단계 폴백(그라데이션 0%)**: API 31+ 하드웨어 가속에서는 `GlassDock`의 `RenderEffect.createBlurEffect` 배경 블러 + 낮은 알파 **단색** 레이어, 블러를 못 쓰면 반투명 단색 레이어, 소프트웨어 렌더링에서는 불투명 표면색 폴백(`UiTokens.glassTier`) — 어느 경로도 크래시 없이 같은 1dp 유리 헤어라인(`#E8EAED` / `#262626`)을 그립니다. 알약은 반전 솔리드 잉크(op_primary: 라이트 `#111418` / 다크 `#F5F6F8`)로 앱의 유일한 강조색.
- **하단 가림 방지**: 페이지 아래 여백 136dp 유지(`clipToPadding=false`), 달력 페이지는 탭 바 56 + 아래 여백 14 + 8dp.
- **동심원 세그먼트 컨트롤**: `[최근 6개월 | 연간]` 전환을 바깥 20dp − 패딩 4dp = 안쪽 알약 **16dp** 세그먼트(`Views.segmentedTrack`·`segmentedSegment`·`styleSegment`)로 통일했습니다.

### 2. UI/UX 전면 개편 — 모노크롬 핀테크 디테일 (`UiTokens`, 신규 순수 Java 토큰)
- **순수 화이트/블랙 캔버스 + 0% 그라데이션**: 라이트 캔버스 `#FFFFFF` · 표면 단차 `#F5F6F8` · 헤어라인 `#E8EAED` / 다크 캔버스 `#000000` · 표면 `#141414` · 헤어라인 `#262626`. `LiquidGlassDrawable`에서 모든 그라데이션 셰이더를 제거해 카드·다이얼로그·캡슐을 **단색 채움 + 1dp 헤어라인**으로 다시 썼습니다(투명도 슬라이더는 그대로: 0% 불투명, 100% 테두리만 남는 클리어).
- **동심원 모서리 공식**: `UiTokens.concentric(바깥, 패딩) = max(0, 바깥 − 패딩)` — 탭 알약 28−4=24dp, 세그먼트 20−4=16dp, 카드 24−12=12dp(안쪽 요소), 버튼 16−4=12dp(리플 안쪽). 안팎에 같은 반지름을 쓰지 않습니다.
- **타이포 위계 & 히어로 숫자**: 급여·통계 정산 요약 카드 최상단 예상 실수령액을 **32sp Bold + 자간 −0.02em + `fontFeatureSettings="tnum"`(고정폭 숫자)**(`Views.heroNumber`)로 키우고, 보조 라벨은 12~13sp 차분한 회색으로 낮췄습니다.
- **숨통 트이는 여백 & 중첩 박스 제거**: 4dp 그리드 — 화면 좌우 20dp, 카드 내부 20/20dp, 섹션 간격 20dp. 카드 그림자 0dp(플랫+헤어라인), 플로팅 탭 바만 4dp 엘리베이션(2단계 통일).
- **단일 강조색 & 아이콘 통일**: `op_primary`를 파란색에서 반전 잉크(라이트 `#111418` / 다크 `#F5F6F8`)로 바꿔 핵심 CTA·선택 상태·알약만 강조하고, 카드·칩·입력칸은 무채색 표면/헤어라인으로 정리했습니다. 탭 아이콘은 22dp 동일 톤. 의미색(성공·주의·위험)은 작은 배지·콜아웃에만 유지.
- **클린 달력**: 칸 배경을 투명으로 걷어 내고 **오늘은 2dp 원형 링**, **선택일만 반전 솔리드 원**, **근무일은 날짜 아래 4dp 미니 점**(세로 예산이 빠듯한 6주 달·짧은 가로 화면에서는 접음)으로 정돈했습니다.
- **리스트 리듬**: 급여/공제 `detailRow`는 좌측 항목 라벨 + 우측 정렬 `tabular-nums` 금액 + 1dp 얇은 구분선만. `statCell` 숫자에도 tabular-nums.

### 3. 보존·검증
- 기존 기능(`WeeklyPay`, `DepositLedger`, `DepositInquiry`, `Severance`, `YearSummary`, `PayslipImage`, 접이식 아코디언 설정, 글꼴 배율 상한·실시간 리핏, `AppUpdater`, `GeminiOcr` 등)은 그대로이며 v0.4.0까지의 회귀 검사를 유지했습니다.
- JVM 단위 테스트 **2707/2707 통과**(`sh tests/run-tests.sh`), v0.4.1 신규 `v041UiOverhaul`: UiTokens(캔버스·표면·헤어라인·4dp 그리드·동심원 공식·히어로 32sp tnum·그림자 2단계·유리 3단계 폴백), TabBarMath(슬롯·알약 위치·드래그·가장 가까운 탭·잡기 1.05배·탄성 반응·스프링 스냅·터치 슬롭·360dp 슬롯 79dp), LiquidGlassTabBar 소스(순수 Android Java·onTouchEvent 드래그·그라데이션 없음), 클린 달력·tabular 금액 줄·세그먼트·README 6개 언어·버전·문서.
- 매니페스트 `versionCode 41` / `versionName 0.4.1`, `AppUpdater.USER_AGENT` `PayCal/0.4.1`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.1.md`, `docs/SOURCES.md` 38절, 6개 언어 README v0.4.1·`PayCal-0.4.1.apk`.
- 릴리스 자산 `PayCal-0.4.1.apk` (9,917,209 bytes, SHA-256 `0a4a6545e7dfcf4273be0819b9ad542246fdc655b1d6926fd516cd5dc722b605`) · `PayCal-0.4.1.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 서명키 재사용·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로.
- **실기기 미검증**: 이 빌드 환경(KVM 없음)에는 Android 에뮬레이터·실기기가 없어 OPD2515에서의 탭 바 드래그 감각·1.05배 확대·스프링 스냅·API 31+ 배경 블러·클린 달력 링/반전 원/미니 점·히어로 숫자 360dp 표시·다크/라이트 전환 화면은 직접 실행 검증하지 못했습니다. APK 빌드·서명 검증·순수 Java 수학/토큰/소스 회귀만 확인했습니다.

## v0.4.0 — 2026-12-28

`versionCode 40`. v0.3.9 분할 입금·0원 구분과 v0.3.8 퇴직금을 중심으로 전체 코드를 심층 감사해 찾은 실제 결함을 고치고, 자체 벤치마크 발굴로 **주차별 예상 급여(주급) — `WeeklyPay`**를 더했습니다. 새 권한·서비스 없이 권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종·접이식 설정·기존 서명키(v3 전용)는 그대로입니다.

### 심층 감사 수정 — 찾은 실제 결함
- **입금 이력 1900년 경계 (`DepositHistory.of`)**: 1900-01보다 앞선 달을 건너뛰지 않고 `PayPeriod.rangeFor`가 연도를 1900으로 보정한 결과를 써서, `1900년 2월` 기준 최근 12개월 이력에 `1899-12` 행이 **1900-12의 근무·예상 급여(61,920원)**를 그대로 보여 주었습니다(PeriodTotals·RecentMonths의 v0.3.6 수정과 같은 규칙으로 1900년 이전 달은 빼도록 수정).
- **손상 백업 입금 형식 판정 (`PayStore.decode` ↔ `BackupValidator`)**: 옛 형식(month·amount만) 판정을 값(`date` 정리 결과·`noDeposit` 불리언)으로 하던 탓에, `"date":"bad"`처럼 잘못된 날짜가 있는 기록 2건이 같은 달 옛 기록으로 합쳐져 1건만 남았습니다. 반면 `BackupValidator`는 `date`·`noDeposit` 키가 있으면 새 형식으로 보고 날짜 경고만 냈습니다. 이제 복원도 **키가 있는지**로 판단해 검증기와 같은 기준으로 읽습니다(날짜 없는 새 형식 기록 유지, `"noDeposit":false` 키 기록도 새 형식).
- **비밀 값 마스킹 누락 (`GeminiOcr.redact`)**: ① `password="hunter two"`·`token='abc def'`·`Authorization: Bearer "my token value"`처럼 따옴표로 감싼 값은 첫 공백에서 끊겨 뒷부분(` two"`)이 그대로 노출됐습니다. 이제 닫는 따옴표(이스케이프 `\"` 포함, 닫는 따옴표가 없으면 줄 끝)까지 통째로 가립니다. ② `'password': 'ab cd'`, `"password": 'abcd'`처럼 작은따옴표·서로 다른 따옴표 JSON/JS 키-값은 큰따옴표 패턴에 걸리지 않아 그대로 남았습니다. 새 `ALT_QUOTED_SECRET_KEY_VALUE` 패턴으로 값만 가립니다.
- **연간 요약 입금 없음 확인 분류·CSV (`YearSummary`)**: ① 예상 실수령액이 0원인 달의 `입금 없음 확인(0원)`을 무조건 `덜 들어옴`으로 세어 `일치 0 · 덜 들어옴 1`로 적었습니다 — 차이 부호로 분류해 `일치 1`로 셉니다(DepositHistory와 같은 규칙). ② 월별 CSV에서 입금 없음 확인(0원) 달은 실제 입금·차이 칸이 비어, 위 요약의 입금 개월·차이 합계와 월별 줄이 서로 맞지 않았습니다. `입금 상태` 칸을 더하고 입금 없음 확인 달도 `0`·`-예상`을 적습니다(분할 입금은 `입금 기록 (2건)`).
- **연간 요약 해 범위 입금 필터 (`YearSummary.availableYears`)**: 입금 기록에 근무지 필터를 적용하지 않아, 다른 근무지 범위의 입금이 현재 필터의 연도 선택 범위를 늘렸습니다(기록 없는 해로 넘어감). 이제 새 형식 입금은 현재 필터의 범위에 드는 기록만 해 범위에 넣습니다(옛 기록은 그 달에 새 기록이 없으면 어느 범위에나 보이므로 포함).
- **명세서 이미지 손상 입금일 예외 (`DepositLedger.recordRowLabel`·`PayslipImage.actualRows`)**: `date`가 10자 ISO가 아니면(예: `2026`) `substring(5)`가 `StringIndexOutOfBoundsException`을 내 명세서 PNG 전체가 실패했습니다. 정상 ISO 날짜만 `(MM-DD)`로 붙이고 아니면 이름만 돌려줍니다. `actualRows`도 null 기록에서 멈추지 않게 했습니다.
- **분할 입금 차이 계산 방어 (`DepositLedger.safeDiff`)**: `actual > Long.MAX_VALUE − expected`일 때 `Long.MAX_VALUE`로 자르는 틀린 넘침 검사를 제거했습니다(0 이상 두 값의 차이는 long 범위를 넘지 않음).
- **확인 결과 이상 없음(회귀 테스트로 고정)**: 같은 날짜 여러 건 정렬 안정성(`Collections.sort` 안정 정렬 — 넣은 순서 유지, 날짜 없음 마지막), 음수(`Long.MIN_VALUE`)·초대형(`Long.MAX_VALUE` → 상한 100,000,000) 입금, 윤년 입금일(2024-02-29)·잘못된 날짜(`2026-1-5`), `BackupValidator` 같은 달 옛 기록 중복, `Severance` 재직일수·3개월 일수 89~92·퇴직소득세 경계·비교표, CSV 수식 주입(근무지 이름 `=SUM(A1)` → `'` 접두), 360dp 줄바꿈.

### 자체 벤치마크 발굴 — 주차별 예상 급여(주급) — `WeeklyPay` (신규 순수 Java)
- 2026-12-28 `web_search`로 본 하우머치 앱 업데이트 안내의 「**주급 정산에서 주휴수당이 빠지던 문제**를 수정했어요」·「시급, 일급, 아르바이트, 프리랜서를 위한 건 별 근무까지 모두 지원해요」와 Supershift의 「하루에 여러 교대 근무」·「리포트 & 기록: 수입, 근무 수당, 근무 유형별 시간, 초과 근무…」를 참고했습니다(`docs/SOURCES.md` 37절). PayCal은 월간 정산과 주별 주휴 판정은 있었지만 「이 주에 얼마 벌었나(주급)」를 주휴수당까지 더해 보여 주지 않았습니다.
- 정산 요약 카드 안 접이식 `주차별 예상 급여 (주급) 보기` — `PayCalculator.Result`가 이미 가진 주차(`weeks.start~end`, `allowance`)와 날짜별(`days.pay`·시간)을 그대로 모아 새 계산 규칙 없이 만듭니다.
  - 예: `1주차 · 11/30 ~ 12/6 · 3일 18시간 · 주휴 37,152원 · 합계 222,912원` / `2주차 · 12/7 ~ 12/13 · 1일 9시간 · 연장 1시간 · 합계 98,040원` / `이어지는 부분 주 · 12/28 ~ 12/31 · 1일 6시간 · 합계 61,920원 (주휴수당은 다음 정산 기간에 반영)` → `주급 합계 382,872원 · 근무 3주 · 주휴수당 37,152원 포함 · 기간 끝 4일은 다음 주로 이어짐`.
  - 정산 기간이 주 중간에 끝나면 그 뒤 날짜는 **이어지는 부분 주** 한 줄로 묶고 주휴수당은 다음 정산 기간에 반영됨을 적습니다. 근무·급여·주휴가 없는 주는 줄을 만들지 않습니다.
  - 포함: 날짜별 예상 급여(기본급·연장·야간·휴일·특근·유급휴가) + 주휴수당. 제외: 식대·월 고정 수당·추가 지급·차감·결근 차감·공제(캡션에 명시). 월급제 월 기본급은 날짜별로 나누지 않아 가산수당만 포함됩니다.
  - 회귀: 2026-12(기간 끝 4일 이월)·전월 16일~당월 15일 프리셋(해 넘김, 12/14~12/15 이월)·짧은 기간 전체 이월·null/기록 없는 달/연도·월 보정, `dailyPayTotal == Result.days.pay 합`·`allowanceTotal == Result.weeklyAllowance` 1원 일치.

### 저장·검증
- JVM 단위 테스트 **2,665/2,665 통과**(`sh tests/run-tests.sh`), v0.4.0 신규 `v040Audit`: 따옴표·작은따옴표 비밀 값 마스킹과 거짓 양성, 손상 백업 입금 형식 판정·validator 일치, 같은 날짜 정렬 안정성·음수/초대형 금액·손상 날짜 라벨, `DepositHistory` 1900년 경계, `YearSummary` availableYears 입금 범위·입금 없음 확인 분류·CSV 입금 상태, CSV 수식 주입, `WeeklyPay` 기본·프리셋 이월·빈 입력, UI 연결·360dp 줄바꿈·버전·문서·6개 언어 README.
- 매니페스트 `versionCode 40` / `versionName 0.4.0`, `AppUpdater.USER_AGENT` `PayCal/0.4.0`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.4.0.md`, `docs/SOURCES.md` 37절, 6개 언어 README v0.4.0·`PayCal-0.4.0.apk`.
- 릴리스 자산 `PayCal-0.4.0.apk` (9,909,017 bytes, SHA-256 `ce5106fd133dbcc1a2cdfac07a63b540ddbfdfda8e0d758f25bb9664994c1880`) · `PayCal-0.4.0.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 서명키 재사용·APK Signature Scheme v3 전용·권한 2개(`INTERNET`, `REQUEST_INSTALL_PACKAGES`) 그대로.
- 실기기 미검증: 주차별 예상 급여 접이식(펼침·글꼴 배율·360dp 줄바꿈), 입금 없음 확인·손상 날짜·1900년 경계·연간 CSV 입금 상태의 실제 화면 표시는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.3.9 — 2026-12-28

`versionCode 39`. 이슈 #1 「입금액 미입력과 실제 0원 구분 및 분할 입금 대조」 반영 — 실제 입금 대조를 **미입력 · 입금 없음 확인(0원) · 입금 기록** 3상태로 구분하고, **근무지·정산 기간별 분할 입금(`DepositLedger`)**(입금일 + 금액 여러 건 합계·차이)을 화면·문의 초안·명세서 이미지·명세서 텍스트·CSV/텍스트 내보내기·월별 입금 이력·연간 요약에 똑같이 반영했습니다. 기존 저장된 0원 값은 사용자가 `[입금 없음 확인 (0원)]`으로 확인하기 전까지 미입력으로 두며, 예상 차이를 미지급 확정으로 표현하지 않습니다. 권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종·기존 서명키(v3 전용)는 그대로입니다.

### 실제 입금 3상태 — `Payslip` · `DepositLedger` (신규 순수 Java)
- **미입력**: `미입력 · 실제 입금액을 입력하면 차이를 보여 줍니다` — 안내만, tone 0, 문의 초안·이미지 입금 절 없음.
- **입금 없음 확인(0원)**: 사용자가 `[입금 없음 확인 (0원)]`을 눌러 명시적으로 확인한 상태만 `입금 없음 확인(0원) · 덜 들어옴 (-1,000,000원)`처럼 예상액 전액 차이(tone 2)로 표시합니다. 문의 초안은 "입금 내역이 확인되지 않아(입금 없음 확인(0원)) … 차이가 있습니다. 혹시 입금 일정이나 명세서를 확인해 주실 수 있을까요?"라는 확인 요청으로 적습니다.
- **입금 기록**: 합계 − 예상액. 완료 기준 예시(예상 100만 원) — 미입력 안내만 / 입금 없음 확인 100만 원 차이 / `60만+40만` → `입금 2건 합계 1,000,000원 · 일치 (0원)` / `110만` → `더 들어옴 (+100,000원)`.
- **옛 0원 값**: v0.2.6~v0.3.8에서 저장된 `amount == 0`(`noDeposit == false`) 기록은 확인 전까지 미입력으로 보고 화면에 안내를 보여 줍니다. `Payslip.deltaLabel(expected, actual, confirmedNoDeposit)`·`deltaTone(…, confirmedNoDeposit)`·`diffText(…)` 추가(기존 2인자 API는 그대로).

### 근무지·정산 기간별 분할 입금 대조 — `DepositLedger`
- `실제 입금액 비교` 카드: 입금일(기존 `datePickerField` 달력 피커) + 입금 금액 + `[입금 기록 추가]`, 저장된 기록 목록(입금일 순)·건별 `[삭제]`, `[입금 없음 확인 (0원)]`/`[입금 없음 확인 취소]`.
- 기록마다 `(month, workplaceId, periodStartDay, periodMode)` 범위를 저장해 다른 근무지·다른 정산 시작일/프리셋 기록과 합치지 않습니다. 옛 월별 기록(범위 없음)은 그 달에 새 형식 기록이 없을 때만 보여 주고, 새 기록을 저장하면 그 달 옛 기록은 옮겨집니다.
- 반영: 화면·접근성 라벨 / `DepositInquiry.needed(Summary)`·`draft(…, Summary, …)`(분할 합계·`입금 내역:` 줄·0원 확인 초안) / `PayslipRenderer`·`PayslipImage.actualRows(Summary)`(건별 `입금 1 (12-10)` + 합계 + 차이) / `Payslip.text(…, Summary)` / `PayStore.exportSummaryText`·`exportCsv` 4인자(`[실제 입금 비교]` 절) / `DepositHistory`·`YearSummary`(분할 합계·입금 없음 확인(0원) 행·`입금 없음 확인 N개월`).
- 저장: JSON `deposits`에 `id`·`date`·`workplaceId`·`periodStartDay`·`periodMode`·`noDeposit`(옛 형식은 예전 모양 유지), `PayData.newDepositId`, `PayData.copy` 필드 복사. 복원·`BackupValidator`가 같은 달 분할 유지·같은 id 새 id·잘못된 입금일/시작일/프리셋·없는 근무지·중복 id를 점검합니다.

### 저장·검증
- JVM 단위 테스트 **2,643/2,643 통과**(`sh tests/run-tests.sh`), v0.3.9 신규 `v039Audit`: 3상태·완료 기준 예시·옛 0원 미입력, 범위 분리·옛 기록 하위 호환·이동, 확인/취소/건별 삭제, 저장·복원 멱등·백업 검증·내용 지문, `DepositInquiry`·`PayslipImage`·`PayslipRenderer`·`Payslip.text`·CSV/텍스트·`DepositHistory`·`YearSummary`·UI 연결, 버전·문서·6개 언어 README.
- 매니페스트 `versionCode 39` / `versionName 0.3.9`, `AppUpdater.USER_AGENT` `PayCal/0.3.9`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.9.md`, `docs/SOURCES.md` 36절, 6개 언어 README v0.3.9·`PayCal-0.3.9.apk`.
- 릴리스 자산 `PayCal-0.3.9.apk` (9,909,017 bytes, SHA-256 `8b49f8ac8e1a4545b5de18a71d3a042d986bbb61d1454c1d35813066208cac6b`) · `PayCal-0.3.9.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 서명키 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 입금일 달력 피커·`[입금 기록 추가]`·건별 `[삭제]`·`[입금 없음 확인 (0원)]`/취소 터치, 360dp 줄바꿈, 문의 미리보기·복사·공유, 분할 입금 명세서 이미지 5줄과 CSV/텍스트 내보내기 화면 표시는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.3.8 — 2026-12-28

`versionCode 38`. **퇴직금 계산기 풀 업그레이드(`Severance`)** — 입사일·예상 퇴직일 재직일수와 1년 미만 D-day, 최근 3개월 실제 근무 기록 불러오기, 연간 상여금·연차수당 3/12 가산, 예상 퇴직소득세·세후 실수령, 퇴직 시점 비교표(+3개월·다음 근속연수 올림 경계·절세 팁)와 월급 인상 시뮬레이터(연장수당 시급 연동), 급여소급분·일회성 정산금 제외, `[퇴직금 계산 결과 복사]`를 추가했습니다. 권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종·기존 데이터 호환은 그대로이며, 간결하게 개편된 6개 언어 README에 맞춰 README 절 검사를 현재 README 기준(CHANGELOG·docs/releases/ 이력 참조)으로 정리했습니다.

### 퇴직금 계산기 풀 업그레이드 — `Severance` (신규 순수 Java)
- **입사일 ↔ 예상 퇴직일 재직일수 + 1년 미만 D-day**: `EXTRAS` 연봉·퇴직금 간편 계산 카드에 기존 커스텀 달력 피커를 재사용한 `입사일`·`예상 퇴직일` 선택을 더했습니다. 재직일수는 `ChronoUnit.DAYS.between(입사일, 퇴직일) + 1`로 **입사일·퇴직일을 모두 1일로 세는 양 끝 포함** 기준이며(2025-01-01~2025-12-31 = 365일, 2024 윤년 = 366일), 근로자퇴직급여 보장법 기준 **계속근로기간 365일 이상**이면 `법정 퇴직금 대상(계속근로 365일 이상)`으로 표시합니다. 1년 미만이면 `퇴직금 지급까지 D-213일 남음 (2026-12-31)`처럼 D-day와 365일째 되는 날짜(입사일+364일)를 보여 줍니다.
- **최근 3개월 실제 근무 기록 불러오기 — `[내 최근 3개월 불러오기]`**: 퇴직일이 속한 달의 직전 3개월(예: 4월 퇴직 → 1·2·3월, 총 **89~92일**)을 달마다 `PayCalculator.calculate`로 계산해 세전 합계를 자동 집계하고 평균 월급·1일 평균임금 칸을 채웁니다. 기록 없는 달이 있으면 `기록이 있는 2개월치만 집계했습니다(2026-02 기록 없음)`처럼 정직하게 안내하고, 기록이 없으면 불러오지 않습니다. 지금 보고 있는 근무지 필터를 따르고, 추가 지급·차감은 제외합니다. 수동 입력도 계속 가능합니다.
- **급여소급분·일회성 정산금 제외**: 선택 입력 `제외할 소급·일회성 금액 (원, 선택)`을 3개월 세전 합계에서 빼도록 했습니다. `과거 근무 소급 정산금·일회성 정산금은 평균임금 산정 기간의 임금이 아니므로 원칙적으로 평균임금(3개월 임금 총액)에서 제외합니다` 한 줄 주의 안내를 함께 보여 줍니다.
- **연간 상여금·연차수당 3/12 가산**: 선택 입력 `연간 상여금`·`연간 연차수당`을 각각 `× 3/12`(원 단위 반올림)만큼 3개월 임금 총액에 더해 `1일 평균임금 = (3개월 임금 총액 + 상여 3/12 + 연차 3/12) ÷ 3개월 총일수`로 계산합니다(고용노동부 표준 공식 — 예제 7,080,000 + 1,000,000 + 75,000 ÷ 92 = 88,641원). `더 정확한 계산을 원하시면 연간 상여금·연차수당·월별 연장 패턴 등 최근 1년치 급여 기록이 필요해요.` 안내를 함께 표시합니다.
- **예상 퇴직금 · 평균임금 vs 통상임금**: 예상 퇴직금 = 1일 평균임금 × 30일 × (재직일수 ÷ 365). `평균임금이 통상임금보다 적으면 통상임금을 적용합니다(근로기준법 제2조 제2항)` 안내와 함께, 월급 ÷ 209시간 × 8시간으로 어림한 1일 통상임금이 더 크면 통상임금 적용 참고 퇴직금도 보여 줍니다.
- **예상 퇴직소득세(세후 실수령) + `[퇴직금 계산 결과 복사]`**: 2026년 시행 소득세법 제48조·제55조 제2항·지방세법 제103조의13 기준 간편 추정식(근속연수공제 — 1년 미만 올림 → 환산급여 → 환산급여공제 → 과세표준 → 기본세율 6~45% → 환산산출세액 ÷ 12 × 근속연수 → 지방소득세 10%, 단계별 원 미만 버림)으로 `예상 퇴직소득세·지방소득세·세후 실수령`과 단계별 계산 근거 줄을 보여 줍니다(참고용 고지·연도별 세법 개정 가능성 명시). `[퇴직금 계산 결과 복사]` 원탭 버튼은 재직일수·평균임금 계산식·퇴직금·세금·단계별 근거·비교표를 포함하고, 모든 곱셈·나눗셈은 `BigInteger`로 계산해 `Long` 넘침을 방어합니다.
- **퇴직 시점 비교표 & 월급 인상 시뮬레이터**: 입력한 입사일·예상 퇴직일·평균 월급 기준으로 ① 입력 퇴직일 ② +3개월 뒤 ③ 다음 근속연수 올림 경계일(예: 근속 3년 → 3년+1일, 4년)의 세전·예상 퇴직소득세(지방세 포함)·실수령을 한눈에 비교합니다. 선택 입력 `월급 인상 예정액 (+원)`과 `연장수당 시급 연동` 토글(끄면 기본급만 +인상액, 켜면 최근 3개월의 연장·야간·휴일·특근 가산 + 주휴수당 비중만큼 연동해 `평균 월급 × (기본급 + 인상액) ÷ 기본급`)을 반영합니다. 경계일까지 31일 이내면 `절세 팁: 딱 하루 더 채우면 (2026-01-02 퇴직) 근속연수 3년 → 4년, 근속연수공제가 1,000,000원 늘어 예상 퇴직소득세가 43,824원 줄어듭니다.`처럼 한 줄 팁을 보여 줍니다.

### README 개편 정리
- README 6개 언어를 간결한 개요 형식에 맞춰 v0.3.8 버전 줄(`versionCode 38`)·다운로드 링크·빌드 명령·v0.3.8 새 기능 소개로 최신화했습니다.
- 간결 개편으로 사라진 버전별 README 절을 검사하던 기존 테스트는 CHANGELOG·docs/releases/ 이력과 현재 README 공통(버전·APK·릴리스 노트·릴리스 링크·상호 전환 링크·## 절) 검사로 정리했습니다.

### 저장·검증
- JVM 단위 테스트 2,614/2,614 통과(`sh tests/run-tests.sh`), v0.3.8 신규 검사 `v038Audit`: `Severance` 재직일수(딱 365일·364일 D-1·윤년 366일·잘못된 날짜), 1년 미만 D-day, 3개월 일수 89~92 전수, 상여·연차 3/12(고용노동부 예제 88,641원), 정밀 Quote(세금 22,901+2,290·통상임금 참고), 퇴직소득세 경계값(1,400만 원 세율 경계·환산급여 800만 공제 경계·근속연수공제 5/6/10/11/20/21년·45% 구간·국세청 예시 4종), `Long` 오버플로, 최근 3개월 집계(3개월·2개월 부족 안내)·급여소급분 제외, 비교표 3행·경계일·절세 팁·먼 경계 팁 없음, 월급 인상(기본급만/연장수당 시급 연동), UI·버전·문서·6개 언어 README.
- 매니페스트 `versionCode 38` / `versionName 0.3.8`, `AppUpdater.USER_AGENT` `PayCal/0.3.8`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.8.md`, `docs/SOURCES.md` 35절, 6개 언어 README v0.3.8.
- 릴리스 자산 `PayCal-0.3.8.apk` (9,900,825 bytes, SHA-256 `911ac696cde9f0452c02b81b621b5ccebfb87d10d8758ab6c4d86fda00b88ef7`) · `PayCal-0.3.8.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 퇴직금 카드의 입사일·예상 퇴직일 달력 피커(콜백 재계산), [내 최근 3개월 불러오기]·제외 금액 재계산, [퇴직금 계산 결과 복사], 연장수당 시급 연동 토글 칩, 비교표 3행·절세 팁의 360dp 줄바꿈은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.3.7 — 2026-12-27

`versionCode 37`. **전월 대비 증감 한 줄 요약(`MonthCompare`)** · **입금 차액 문의 초안의 선택형 날짜별 근거(`DepositInquiry`)** · **시급·일급·주급·월급 환산(`PayRate`, 자체 벤치마크 발굴)**을 추가하고, 교차 보안·파서 정밀 감사로 찾은 **`GeminiOcr.redact` 이스케이프된 따옴표 값 노출** · **`YearSummary.availableYears` 정산 월의 해 불일치** · **`PayCalculator.DaySummary` 시급제 그날 연장·야간 0** 버그를 고쳤습니다.

### 전월 대비 증감 한 줄 요약 — `MonthCompare` (신규 순수 Java)
- 급여·통계 `정산 요약` 카드의 지난달 대비 배지 아래에 `지난달 대비 +124,500원 (+6.4%) · 연장 +2시간 · 특근 +1시간 · 근무 +1일`을 한 줄로 보여 줍니다(실수령 금액·증감률, 연장·특근 시간, 근무일 증감).
- 0이 아닌 항목만 덧붙이고, 모든 증감이 0이면 `지난달과 같음`. 직전 달에 근무·지급·차감 기록이 없으면 `지난달 기록 없음`.
- 전월 실수령이 0원 이하면 증감률(%)은 적지 않습니다. v0.0.7 `MonthComparison`은 근무 건수만 봤는데, 추가 지급·차감만 있는 달도 기록으로 봅니다(`PeriodTotals`·`YearSummary`와 같은 판정). 줄 long·int 증감은 포화 합산, 360dp 줄바꿈 허용.

### 선택형 날짜별 문의 근거 — `DepositInquiry` 확장
- 입금 차액 문의 카드 안에 컴팩트 토글 칩 `[날짜 근거 포함]`(기본 OFF)을 더했습니다. 기록에 연장·야간·특근·공휴일이 있는 날이 하나도 없으면 칩을 보여 주지 않습니다.
- 켜면 날짜 순 최대 5건(`12/19 연장 1시간 30분, 12/25 공휴일 특근 7시간`)을 `날짜별 근거: …` 줄로 문의 문구에 덧붙입니다(남은 날이 있으면 ` 외 N일`). 끄면 v0.3.5·v0.3.6과 같은 문구 그대로입니다.
- 근거는 `PayCalculator.DaySummary`의 그날 연장(`overtimeMinutes`)·야간(`nightMinutes`, v0.3.7 추가)·특근(`specialWorkMinutes`)·공휴일(`holidayWorkMinutes`)에서 만들고, 공휴일에 특근을 표시한 날은 `공휴일 특근 N시간` 하나로 적습니다. 미리보기·[문의 문구 복사]·[문의 문구 공유]가 같은 포함 값을 씁니다.

### 자체 벤치마크 발굴 — 시급·일급·주급·월급 환산 — `PayRate` (신규 순수 Java)
- 2026-12-27 `web_search`로 본 리뷰에서 「한 달을 무조건 4주(28일)로 계산하니 실제 월급과 오차가 큽니다 — 4.34주·4.5주 옵션」, 「시급·주휴수당 계산이 헷갈린다」는 불편과 「일급 × 근무한 날 수, 주 15시간 이상은 주휴수당을 따로 적는다」는 앱 업데이트 안내를 참고했습니다(`docs/SOURCES.md` 34절).
- `EXTRAS` 연봉·퇴직금 카드에 `시급·일급·주급·월급 환산 (원/시간)` 입력칸을 더했습니다(지금 보고 있는 범위의 첫 근무지 시급을 미리 채움).
  - `주휴 포함 시급 12,384원 · 일급(8시간) 82,560원 · 주급(40시간) 412,800원 + 주휴 82,560원 = 495,360원 · 월 환산(209시간) 2,156,880원` (2026 최저시급 10,320원 기준).
  - 주휴 포함 시급 = 시급 × 1.2(주 40시간 기준 주휴수당 = 시급 × 8시간), 월 환산 209시간 = (주 40시간 + 주휴 8시간) × 4.345주 — 고용노동부 최저임금 월 환산 기준과 같은 209시간.
- 같은 카드의 월급 입력에서는 `월급 2,200,000원 → 통상시급 10,526원 (209시간 기준) · 주휴 포함 시급 12,631원 · 일급(8시간) 84,208원 · 주급(48시간) 505,248원` 줄을 함께 보여 줍니다(`PayRules.salaryHourlyRate`와 같은 반올림 식).

### 교차 보안·파서 정밀 감사
- **`GeminiOcr.redact` 값 안의 이스케이프된 따옴표 노출 수정**: `{"password":"abc\"def"}`가 `"password":"••••\"def"`로 가려져 이스케이프 뒤쪽 `def`가 그대로 남았습니다. 정규식의 두 번째 갈래가 의도(`\\.` = 역슬래시 + 아무 글자)와 달리 `\.`(글자 점)로 컴파일돼 값이 `abc`에서 끊긴 탓입니다. 일반 JSON은 값 안의 `"`를 값의 일부로 읽고(`"password":"abc\"def"` → `"password":"••••"`, 다음 필드 유지), 이스케이프된 JSON(`\"password\":\"p@ssw0rd\"`)은 별도 패턴 `ESCAPED_SECRET_KEY_VALUE`로 나눠 닫는 `"` 앞에서 멈추게 했습니다.
- **`YearSummary.availableYears` 정산 월의 해**: 근무 날짜의 달력 연도만 봐서, 전월 16일~당월 15일 프리셋에서 2026-12-20 근무(2027-01 정산 월)가 2027년 연간 보기에 있는데도 범위가 `[2026, 2026]`이라 2027년으로 넘어갈 수 없고 2026년 보기는 `기록 없음`이었습니다. `payMonthYear`로 정산 월의 해를 계산해 `[2026, 2027]`로 고치고 화면(`fillYearSummaryCard`)이 정산 시작일·프리셋을 넘기게 했습니다(시작일 25일 2026-01-10 근무는 2025-12 정산 월 → `[2025, 2026]`).
- **`PayCalculator.DaySummary` 시급제 그날 연장·야간**: `overtimeMinutes`에 정직원 기본 시간 밖 연장만 쌓여 시급제 10시간 근무도 `r.day(d).overtimeMinutes`가 0이었습니다. 시급제 1일 8시간 초과 연장(`dayOT`)도 더하고, `nightMinutes`를 추가해 `t.nightMinutes`와 같은 규칙(시급제 5인 이상·야간 가산, 정직원 기본 시간 창 밖 야간)으로 그날에 쌓습니다.
- **확인 결과 이상 없음(회귀 테스트로 고정)**: `YearSummary.csv` 수식 주입 방어가 `=`, `+`, `-`, `@`, 탭, CR, 앞 공백+ 7종 모두에 `'` 접두(따옴표로 감싸진 경우 포함)로 일관 적용되고, `SplitPeriodTotals`는 보관 근무지·근무지별 추가 지급·공통 추가 지급·차감을 한 번씩만 집계합니다(행 합 + 공통 = 합계 1원 일치).

### 저장·검증
- JVM 단위 테스트 **2,595/2,595 통과**(`sh tests/run-tests.sh`), v0.3.7 신규 검사 `v037Audit`: `MonthCompare`(증감·문장·기록 판정·0원 기준·넘침·UI), `DepositInquiry` 날짜별 근거(4건·공휴일 특근 아님·최대 5건+`외 N일`·문의 문구·UI), `PayRate`(시급 환산·월급→통상시급·경계·UI), `GeminiOcr.redact` 이스케이프된 따옴표·패턴 분리, `YearSummary.availableYears` 정산 월의 해, CSV 수식 주입 7종, `SplitPeriodTotals` 보관 근무지·공통 이중 집계 없음, `DaySummary` 시급제 연장·야간, 버전·문서·6개 언어 README.
- 매니페스트 `versionCode 37` / `versionName 0.3.7`, `AppUpdater.USER_AGENT` `PayCal/0.3.7`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.7.md`, `docs/SOURCES.md` 34절, 6개 언어 README v0.3.7 절.
- 릴리스 자산 `PayCal-0.3.7.apk` (9,888,537 bytes, SHA-256 `8eaf614ddc097038072e5da1cac6b54c28e85920a0c93c6f8c04f37785d6ed78`) · `PayCal-0.3.7.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 전월 대비 한 줄의 360dp 줄바꿈, `[날짜 근거 포함]` 칩 토글·문의 미리보기·복사·공유, 시급 환산 입력칸·출력 줄은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.3.6 — 2026-12-27

`versionCode 36`. **연간 급여·세금 누적 리포트(`YearSummary`)** · **근무지별 정산 기간 합계(`SplitPeriodTotals`, 자체 벤치마크 발굴)**를 추가하고, 교차 보안·파서 정밀 감사(`GeminiOcr.redact` 언더스코어·하이픈 접두 비밀 키·줄바꿈 구분자, `AppUpdater.parseReleaseJson` 빈 정규화 버전 거부)와 v0.3.5 새 코드 버그(`Payslip` 결근 차감 지급분 한도를 근무지별로, `PeriodTotals`/`RecentMonths` 1900년 경계 달 중복 계산)를 고쳤습니다.

### 연간 급여·세금 누적 리포트 — `YearSummary` (신규 순수 Java)
- 급여·통계 `PERIOD TOTALS` 카드에 **[최근 6개월 | 연간] 전환 칩**을 두고, 연간을 고르면 선택한 해의 1월~12월 정산 월을 합산해 보여 줍니다. 해는 `‹ 2026년 ›` 화살표로 자료가 있는 해 범위 안에서 바꾸고 선택은 회전·재생성에도 유지됩니다.
- 보여 주는 항목: 총 근무시간 · 연장/야간/특근/공휴일 시간(`총 근무 38시간 · 연장 2시간 · 야간 1시간 · 특근 4시간 (1일) · 공휴일 5시간`) · 세전 합계·실수령 합계·월평균 실수령 · **세금·4대보험·추가 차감** · 공제 항목별(소득세·지방소득세·국민연금·건강보험·장기요양·고용보험) · **실제 입금 기록 합계**.
- 접이식 `연간 상세 보기 (공제 항목별 · 월별 내역)`에 12개월 줄(`2026년 12월: 총 근무 19시간 · 세전 288,000원 · 세금 660원 · 4대보험 0원 · 실수령 287,340원 · 실제 입금 450,000원`, 기록 없는 달은 `기록 없음`).
- `[연간 요약 텍스트 복사]`·`[연간 요약 CSV 복사]` — 요약 항목 + 월별 12행. 셀은 `PayStore.csv`로 이스케이프하고 `=` 접두 수식 주입을 막습니다.
- 계산은 정산 카드·명세서와 같은 `PayCalculator.calculate` + `PayPeriod.rangeFor`(정산 시작일·프리셋) + 같은 근무지 필터·추가 지급·차감을 그대로 씁니다. 실제 입금은 그 해 정산 월 키에 저장된 첫 유효 기록(`DepositHistory` 규칙), `PayStore.MAX_ADJUSTMENT_AMOUNT` 상한. 기록 없는 해/달·null 목록·1900~2999 밖 연도 안전.

### 자체 벤치마크 발굴 — 근무지별 정산 기간 합계 — `SplitPeriodTotals` (신규 순수 Java)
- 근무지마다 정산 시작일·프리셋이 다를 때(예: 카페 매월 1일~말일, 편의점 전월 16일~당월 15일) 각 근무지의 기간으로 따로 계산해 합친 이번 정산 월 합계를 `PERIOD TOTALS` 카드 안 접이식 `근무지별 정산 기간으로 나눠 본 합계 (기간이 서로 다름)`에 보여 줍니다 — 기간이 다를 때만 나타납니다.
- 근무지별 한 줄(`편의점 · 11/16 ~ 12/15 · 6시간 · 세전 60,000원 · 공제 1,980원 · 실수령 58,020원`), 공통 추가 지급·차감은 `공통` 줄, 합계 줄. 공통의 공제 방식은 기존 `PayCalculator`와 같이 첫 근무지(필터가 있으면 그 근무지) 기준.
- 기간이 모두 같으면 전체 보기 정산 요약과 세전·공제·추가 차감·실수령·분이 1원·1분까지 같습니다(테스트로 고정).
- 발굴 근거: Tica(알바 급여 계산·시간 기록) 리뷰의 「여러 일을 하다 보면 급여 계산 기간이 조금씩 다른 경우가 있는데 총 급여는 단일 기간으로만 알 수 없어서」(`docs/SOURCES.md` 33절).

### 교차 보안·파서 정밀 감사
- **`GeminiOcr.redact` 언더스코어·하이픈 접두 비밀 키**: 경계를 `\b` 대신 영숫자만 막는 lookbehind(`(?<![A-Za-z0-9])`)로 바꿔 `my_password=`, `user_password =`, `self_token=`, `prefix_access_token=`, `my_api_key=`, `access-token=`, `x-session-id:`, `X-Session-Id=`, `x-auth-token:`, `x-access-token=`도 값(`••••`)을 가립니다. 영문·숫자가 바로 붙은 다른 낱말(`mytoken=`)과 `token-ish=`는 그대로 둡니다. 따옴표 JSON 키도 `"my_password"`, `"x-session-id"`처럼 접두가 붙은 이름을 가립니다.
- **구분자 공백이 줄바꿈을 넘지 않음**: 두 패턴의 `\s*`(그리고 `Bearer\s+`)를 가로 공백 `[ \t]`로 바꿔 `token\n= 값`, `password\n: retry …`, `"password"\n: "…"`, `Authorization: Bearer\n값`처럼 줄바꿈을 넘어 다음 줄을 삼키지 않습니다(같은 줄은 그대로 가림).
- **`AppUpdater.parseReleaseJson` 빈 정규화 버전 거부**: `tag_name`이 `"v"`·`"V"`·`" v "`처럼 `normalizeVersion` 뒤 빈 문자열이면 `null`로 거부합니다(`"v0.3.6"`·`"0.3.6"`은 그대로).

### v0.3.5 새 코드 버그 수정
- **결근 차감 지급분 한도를 근무지별로**: v0.3.5의 `Payslip.effectiveAbsenceDeduct(Result)`는 전체 합(지급 합 vs 결근 차감 합)끼리 비교해, A 근무지 지급 82,560·B 근무지 지급 0·결근 50,000일 때 B의 결근 차감이 A의 지급으로 되살아나 명세서가 `기본급 82,560원 · 결근 차감 -50,000원 · 세전 합계 82,560원`으로 어긋났습니다. 이제 `PayCalculator`가 근무지별로 세전을 0에서 자르는 것과 같이 **근무지마다** 그 근무지 지급분까지만 차감합니다(합계 0·capped). 결과: 세전 82,560·차감 0·표시 없음. 두 근무지 모두 결근이면 되는 만큼(예: 10,000)만 `결근 차감(지급분까지)`로 보여 `지급 합 − 결근 차감 = 세전 합계`가 1원까지 맞습니다. `Payslip`에 `WorkplaceTotal` 오버로드 추가.
- **`PeriodTotals`(및 `RecentMonths`) 1900년 경계 달 중복 계산**: 기준 연도가 1900년 가까우면 거슬러 간 달이 1899년이 되는데 `PayPeriod.rangeFor`가 연도를 1900으로 잘라, 1900-02 기준 12개월(표시 1899년 3월~1900년 2월)에 1900년 12월 근무까지 잡혔습니다. 1900년 이전 달은 빈 달로 봅니다.

### 저장·검증
- JVM 단위 테스트 **2,576/2,576 통과**(`sh tests/run-tests.sh`), v0.3.6 신규 검사 `v036Audit`: `YearSummary`(합계·실제 입금·문장·text/CSV·12개월 엔진 대조·프리셋·근무지 필터·빈 해·null·입금만 있는 해·상한·CSV 수식 주입·availableYears·UI), `SplitPeriodTotals`(기간이 다를 때·같을 때 정산 요약과 1원 일치·필터·빈 입력·UI), `GeminiOcr.redact` 접두 키·줄바꿈·따옴표 키·패턴 소스, `parseReleaseJson` 빈 버전, 결근 차감 근무지별 한도 2건, 1900년 경계, 버전·문서·6개 언어 README.
- 매니페스트 `versionCode 36` / `versionName 0.3.6`, `AppUpdater.USER_AGENT` `PayCal/0.3.6`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.6.md`, `docs/SOURCES.md` 33절, 6개 언어 README v0.3.6 절.
- 릴리스 자산 `PayCal-0.3.6.apk` (9,880,345 bytes, SHA-256 `0dcb3d22626568264bc48f0d952f5f544404137b1a2f0ea37c141572d24e79ee`) · `PayCal-0.3.6.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: [최근 6개월 | 연간] 전환 칩·해 선택 화살표 터치, 연간 누적 카드·상세 접이식·근무지별 정산 기간 접이식의 360dp 줄바꿈, 연간 요약 텍스트/CSV 클립보드 복사는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.3.5 — 2026-12-27

`versionCode 35`. **입금 차액 확인용 정중한 문의 초안(`DepositInquiry`)** · **최근 6개월 전체·근무지별 누적 요약(`PeriodTotals`)** · **공제 방식별 실수령 비교(`TaxCompare`, 자체 벤치마크 발굴)**를 추가하고, 교차 보안·파서 감사(`AppUpdater` JSON 엄격 타입·유한 숫자, `Json`/`PayStore` 객체·배열 쉼표 문법 확인·고정)와 v0.3.4 새 코드 버그(`NetTarget` 10원 절사 계단 비단조 최소성·상한 안내, 결근 차감 지급분 한도)를 고쳤습니다.

### 입금 차액 확인용 정중한 문의 초안 — `DepositInquiry` (신규 순수 Java)
- 「내 예상 급여명세서」의 실제 입금액 비교에서 **차액이 있을 때만**(0원 차이·미입력·음수는 숨김) 문의 문구 미리보기와 컴팩트 버튼 `[문의 문구 복사]`·`[문의 문구 공유]`를 보여 줍니다. 공유 제목은 `PayCal 급여 확인 문의 YYYY년 M월`.
- 문구: `안녕하세요, 2027년 1월 급여 입금 내역 확인 부탁드립니다. 기록 기준 예상 금액은 2,320,374원, 실제 입금액은 2,100,000원으로 220,374원 차이가 있어 명세서 확인 가능할까요?` + 선택 시간 요약 `참고로 기록상 연장 1시간 30분, 야간 1시간 30분, 특근 7시간 (1일), 공휴일 5시간 30분입니다.` + `확인 후 회신 부탁드립니다. 감사합니다.`
- 시간 요약은 연장·야간·특근·공휴일(공휴일 수당이 붙는 시간, 특근 제외) 중 0이 아닌 항목만. 더 들어온 경우(+차액)도 같은 문장으로 확인합니다.

### 최근 6개월 전체·근무지별 누적 요약 — `PeriodTotals` (신규 순수 Java)
- 급여·통계 `SUMMARY` 구역에 `PERIOD TOTALS` 합계 전용 섹션: `총 근무 32시간 30분 · 연장 2시간 · 야간 1시간 · 특근 4시간 (1일) · 공휴일 5시간` / `세전 430,360원 · 실수령 426,890원 · 월평균 실수령 142,297원`.
- 접이식 `근무지별 누적 보기`: 근무지별 총 근무시간·연장/야간/특근/공휴일·세전/실수령·월평균(기록 N개월) + 공통 추가 지급·차감은 `공통` 줄 → 근무지별 합 + 공통 = 전체 합이 1원까지 일치.
- `PayCalculator.calculate`·`PayPeriod.rangeFor`를 그대로 써서 정산 카드·명세서와 같은 기간·필터·프리셋·추가 지급·차감을 반영하고, 월평균은 기록이 있는 달만 나눕니다. 6개월 밖 기록 제외, 1~12개월 범위, 빈 값·null 안전, 360dp 줄바꿈.

### 자체 벤치마크 발굴 — 공제 방식별 실수령 비교 — `TaxCompare` (신규 순수 Java)
- 「내 예상 급여명세서」 카드 안 접이식 `공제 방식별 실수령 비교 (3.3% · 4대보험 · 공제 없음)`. 같은 과세 대상 금액에 공제 방식만 바꾼 실수령과 차이(`4대보험 실수령이 3.3% 공제보다 64,170원 적습니다 · 공제 없음이 가장 많습니다`)를 보여 줍니다.
- 공제는 `PayCalculator.deductionsFor` 그대로, 과세 대상은 비과세(출근일 식대·월 고정 식대 비과세 몫·비과세 추가 지급)를 뺀 `r.taxable`, 추가 차감(가불 등)도 반영. 세전 100만 4대보험 기준 3.3% 공제 33,000·실수령 967,000 / 4대보험 공제 97,170·실수령 902,830 / 없음 1,000,000.
- 발굴 근거: 하우머치 리뷰·비교 글의 「4대보험 또는 3.3%를 고를 수 있지만 어느 쪽이 얼마 남는지 한눈에 안 보인다」(`docs/SOURCES.md` 32절).

### 교차 보안·파서 감사
- **`AppUpdater.parseReleaseJson` 엄격 타입**: 비문자열 `tag_name`(숫자·불리언·배열·객체·null·빈 값) → `null`; `name`·`body`·`html_url`은 문자열/없음/null만; `prerelease`·`draft`는 불리언만(`"true"`·`1`·`0`·`null`·객체 거부, 없으면 false); 자산 `name`·`browser_download_url`·`digest`는 문자열만, `size`는 숫자/ASCII 정수 문자열만(틀린 자산은 버림); `assets`가 배열이 아니면 거부.
- **유한 숫자 엄격**: `1e999`·`-1e999`·`1e309` 같은 Infinity를 `Json.parse`·`AppUpdater`·`PayStore.decode` 모두에서 거부(`1e308`과 `1e-999`는 통과). 자산 `size: 1e999`가 `Long.MAX_VALUE`로 둔갑하던 문제도 차단.
- **객체·배열 쉼표 문법 확인·고정**: `{"a":1 "b":2}`, `{"a":1,}`, `{,}`, `[1,]`, `[,]`, `[1 2]`, `{"a":,}`, `{…}{…}`를 `Json`·`PayStore.decode`·`BackupValidator`·`AppUpdater` 네 곳에서 거부하는지 회귀 테스트로 고정.

### v0.3.4 새 코드 버그 수정
- **`NetTarget` 최소 세전 최소성**: 보험별 10원 미만 절사 계단으로 `netOf(gross)`가 단조 비감소가 아니어서(세전 210→실수령 210, 211→201) 목표 204원에서 세전 214원을 돌려주던 문제 → 이분 탐색 뒤 128원(`LOOKBACK_STEP`)까지 되짚어 가장 작은 세전(204원)을 찾습니다. 3방식×비과세 2종×목표 1~500 전수 3,000조합 + 목표 204·211 회귀 테스트.
- **`NetTarget` 상한 안내**: 더 작은 상한(100만 원 등)으로 풀어도 "세전 10억 원에서도 닿지 않는다"고 적던 문구를 실제 탐색 상한(`Quote.limitGross`)으로.
- **결근 차감 지급분 한도**: 결근만 있고 지급이 없거나 지급 < 차감인 달(세전 0 클램프)에 명세서가 `-50,000원`을 그대로 보여 `지급 합 − 결근 차감 = 세전 합계`가 깨지던 문제 → `Payslip.effectiveAbsenceDeduct`로 지급분까지만 차감(라벨 `결근 차감(지급분까지)`·`무급휴가·결근 차감(지급분까지)`). 화면 명세서 카드·항목별 상세·텍스트·PNG 모두 같은 값, 정상 달은 그대로.
- **목표 실수령액 입력칸 접근성**: 입력을 지우면 이전 결과의 화면 읽기 설명을 지웁니다.

### 저장·검증
- JVM 단위 테스트 **2,548/2,548 통과**(`sh tests/run-tests.sh`), v0.3.5 신규 검사 `v035Audit`: `DepositInquiry`·`PeriodTotals`·`TaxCompare` 계산/문장/UI, JSON 쉼표·비문자열·비불리언·유한 숫자, `NetTarget` 전수 최소성·계단·상한 안내, 결근 차감 지급분 한도, 버전·문서.
- 매니페스트 `versionCode 35` / `versionName 0.3.5`, `AppUpdater.USER_AGENT` `PayCal/0.3.5`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.5.md`, `docs/SOURCES.md` 32절, 6개 언어 README v0.3.5 절.
- 릴리스 자산 `PayCal-0.3.5.apk` (9,872,153 bytes, SHA-256 `008f285dec764752506edcfef1b9026c1b837cc2eab95a8bd8539ca10fc8ed51`) · `PayCal-0.3.5.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 입금 차액 문의 미리보기·복사·공유 버튼/공유 시트, 최근 6개월 누적 요약 카드·근무지별 접이식의 360dp 줄바꿈, 공제 방식별 비교 접이식, 지급분 한도 결근 차감 줄의 화면·PNG 렌더링.

## v0.3.4 — 2026-12-27

`versionCode 34`. **다가오는 공휴일 미리보기 & 고정 휴무·연차 잔여 한 줄 요약(`HolidayPreview`)** · **4대 출력물 교차 일치(Golden) 감사로 찾은 결근 차감 명세서 불일치 수정** · **목표 실수령액 역산(`NetTarget`)**을 추가하고, 교차 보안·파서 감사(`AppUpdater.parseReleaseJson` 뒤따르는 쓰레기 거부·SemVer 프리릴리스 숫자 비교 확인·`GeminiOcr` 접두사 비밀 키 값 가림)와 v0.3.3 새 코드의 버그를 고쳤습니다.

### 다가오는 공휴일 미리보기 · 고정 휴무/연차 잔여 — `HolidayPreview` (신규 순수 Java)
- 달력 탭 위 컴팩트 카드: 첫 줄 `고정 휴무 6일 중 4일 사용 (잔여 2일) · 연차 14일 남음 (연 15일)`(넘기면 `2일 초과`·`연차 1.5일 초과 사용 (연 15일)`), 둘째 줄 `다가오는 공휴일 · 1/1 신정 · D-5, 2/6 설날 · D-41, 2/7 설날 · D-42`.
- 다가오는 공휴일: 오늘부터 **60일(`WINDOW_DAYS`) 안**, 날짜 순 **최대 3건(`MAX_ITEMS`)** — `Holiday` 표(2026·2027)의 짧은 이름, 당일은 `오늘`. 12월→1월 해 넘김·2026→2027 표 이어 찾기, 2028년(표 밖) 없음, 60일 창은 `LocalDate.plusDays`로 세어 윤년 2/29(2028-02-01 + 60일 = 2028-04-01) 정확.
- 고정 휴무는 달력에서 보고 있는 연·월의 정기 휴무 기록(`LeaveEntry.KIND_REGULAR`) 합계(월 고정 휴무일 기준), 연차는 그 해 유급휴가 잔여(연차·반차 기록 + 연차·반차 표시 근무) 합계. 화면의 근무지·모드 필터와 보고 있는 연·월을 그대로 따릅니다.
- `LeaveBalance.regularOffSummary`·`paidLeaveSummary` 추가. 글은 줄바꿈 허용(360dp에서 잘리지 않음), 카드·줄마다 접근성 설명.

### 4대 출력물 교차 일치(Golden) — 찾은 불일치 수정
- Golden 시나리오(정직원 190만·16:00~22:00·월 6회 고정 휴무 + 2026-12-25 공휴일 특근 + 연장·야간 + 반차 + 추가 지급/차감 + 식대 + 전월 16일~당월 15일 프리셋(정산 월 2027-01 = 2026-12-16 ~ 2027-01-15) + 보관 근무지(시급제 3.3%) + 실제 입금액)로 ① `Payslip.text` ② `PayslipImage.rows`·`actualRows` ③ `ScheduleShare` ④ `PayStore.exportCsv`·`DepositHistory`를 1원·1분까지 대조하는 `v034Audit` Golden 테스트를 추가했습니다.
- **불일치 수정 — 결근 차감**: `PayCalculator`는 결근 차감을 세전(gross) 안에서 이미 빼는데, 명세서 텍스트·PNG·화면 카드는 `결근 차감` 줄을 공제 구역에 두고 공제 합계에는 넣지 않아 지급 합 ≠ 세전 합계·공제 합 ≠ 공제 합계가 됐습니다. 세 출력 모두 `무급휴가·결근 차감`을 세전 합계 앞 음수 지급 줄로 옮겨 `지급 합 − 결근 차감 = 세전 합계`, `공제 항목 합 = 공제 합계`, `세전 − 공제 = 실수령`이 1원까지 맞습니다(CSV는 원래 순서가 맞아 그대로).
- 확인한 1원·1분 일치: 기본급 2,023,840 · 월 고정 수당 50,000 · 월 비과세 식대 200,000 · 연장 20,993 · 야간 6,998 · 휴일 25,658 · 특근 97,965 · 식대 60,000 · 추가 지급 150,000 · 결근 차감 −50,000 · 세전 2,585,454 · 세금 4,080 · 4대보험 211,000 · 추가 차감 50,000 · 공제 합계 265,080 · 실수령 2,320,374 · 근무 8일·48시간(2,880분) · 특근 1일 · 결근 1건, 입금 이력 2027-01 예상 2,320,374·실제 2,330,374·차이 +10,000(더 들어옴)·기간 12/16 ~ 1/15.

### 자체 벤치마크 발굴 — 목표 실수령액 역산 — `NetTarget` (신규 순수 Java)
- 급여·통계 탭 `연봉·퇴직금 간편 계산` 카드 안 `목표 실수령액 역산 (원/월)` 입력: `목표 실수령 2,500,000원 → 세전 2,747,530원 · 공제 247,530원 (4대보험, 비과세 200,000원 반영)` + `통상시급 약 13,146원 (209시간 기준) · 공제 9.01%`.
- 공제는 `PayCalculator.deductionsFor`(3.3%·4대보험·없음)를 그대로 써서 세전 → 실수령 계산과 1원도 다르지 않고, 목표 이상을 주는 가장 작은 세전을 이분 탐색으로 찾습니다(항등식·최소성 45조합 테스트). 비과세 합은 `NetTarget.nonTaxableOf(r)`(출근일 식대 + 월 고정 식대 비과세 몫 + 비과세 추가 지급). 상한 10억 원에서도 닿지 않으면 `reachable=false` 안내.
- 발굴 근거: 알바 급여 앱 리뷰의 「계산 옵션이 명세서와 안 맞아 대조가 어렵다」·「세금이 얼마 빠지는지 한눈에 안 보인다」 불편(`docs/SOURCES.md` 31절).

### 교차 보안·파서 감사
- **`AppUpdater.parseReleaseJson` 뒤따르는 쓰레기 거부**: 루트 값 뒤에 공백 외 글이 붙은 응답(`{…} x`, `{…}{…}`, `{…}<!DOCTYPE html>`, `{…}null`, NUL)을 거부(`JsonParser.atEnd`), 뒤쪽 공백·줄바꿈·BOM만 있으면 정상.
- **SemVer 프리릴리스 숫자 비교 확인**: `1.0.0-beta.2 < 1.0.0-beta.10`, `rc.2 < rc.10`, `alpha < alpha.1`, 프리릴리스 < 정식, 빌드 메타 무시, `beta.02 = beta.2` 회귀 테스트.
- **`GeminiOcr.redact` 접두사 비밀 키 값 가림(`PREFIX_SECRET_VALUE`)**: `access_token=…`, `refresh_token=…`, `client_secret=…`, `password: …`, `session_id=…`, `Authorization: Bearer …`, `x-goog-api-key: …` 같은 따옴표 없는 키-값의 값도 `••••`로 가림(키 이름·`Bearer`·구분자 유지, `mytoken=`·`client_id`는 건드리지 않음).

### v0.3.3 새 코드 버그 수정
- **`ShiftSearch.isOvertime`**: 월급제 특근(`specialWork`) 표시 근무는 PayCalculator가 기본 시간 창 대신 특근 1.5배로 따로 세는데 연장 필터·근무표에 `연장`으로 붙던 문제 → 연장 아님.
- **`ScheduleShare` 메모 줄바꿈**: 메모·사유의 줄바꿈(CR·LF·탭·U+2028/U+2029)이 한 건을 여러 줄로 찢고 줄바꿈 300개 메모가 200줄 상한을 우회하던 문제 → `ScheduleShare.oneLine`으로 한 줄로 펼침.
- **`ScheduleShare.preview`**: 카드 미리보기 `substring(0, 400)`이 이모지(서로게이트 쌍)를 반으로 가르던 문제 → 코드 포인트 경계에서 자름.
- **결근 차감 명세서 정합성**(위 Golden 절) — `Payslip.text`·`PayslipImage.rows`·화면 명세서 카드.

### 저장·검증
- JVM 단위 테스트 **2,508/2,508 통과**(`sh tests/run-tests.sh`), v0.3.4 신규 검사 `v034Audit`: `HolidayPreview`(기본 60일·3건, 해 넘김, 당일 `오늘`, 최대 건수, 2027→2028, 윤년 60일 창, 빈 결과·잘못된 입력), `LeaveBalance` 한 줄 요약(잔여·0·초과·0일), `strip`(전체·근무지 하나·2027-01·초과·빈 값·360dp 줄바꿈 어림), Golden 4대 출력물 1원·1분 대조, `NetTarget`(4대보험·3.3%·없음·45조합 최소성·상한·안전·이번 정산 역산·UI), `parseReleaseJson` 쓰레기 거부, SemVer 프리릴리스, `GeminiOcr` 접두사 가림·거짓 양성 방지, v0.3.3 수정 4건, 버전·문서.
- 매니페스트 `versionCode 34` / `versionName 0.3.4`, `AppUpdater.USER_AGENT` `PayCal/0.3.4`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.4.md`, `docs/SOURCES.md` 31절, 6개 언어 README v0.3.4 절.
- 릴리스 자산 `PayCal-0.3.4.apk` (9,863,961 bytes, SHA-256 `5648ea177e61199120b107f0df93779333dbfaee00486c46726051b93c52e17a`) · `PayCal-0.3.4.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 달력 탭 공휴일 미리보기·고정 휴무/연차 요약 카드의 360dp 줄바꿈·터치, 연봉·퇴직금 카드 안 목표 실수령액 역산 입력, 수정된 결근 차감 줄의 화면·PNG 렌더링, 월간 근무표 미리보기의 이모지 메모 절단.

## v0.3.3 — 2026-12-27

`versionCode 33`. **출근 중 실시간 수당 카운터(`LivePay`)** · **근무 기록 빠른 필터 칩(`ShiftSearch`: 전체·연장·특근·야간·휴무·휴가·메모)** · **월간 근무표 텍스트 공유(`ScheduleShare`)**를 추가하고, 교차 보안·파서 감사(`AppUpdater.compareNumeric`·RFC 8259 숫자 문법·`GeminiOcr` 비밀 키-값 가림·`SettingsGroups.updateSubtitle`)와 v0.3.2 새 코드에서 찾은 버그(`PatternFill`·`ScheduleCheck`·`WeeklyLimit`·`archived`)를 고쳤습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종·아코디언 5묶음 설정은 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다. 새 권한·백그라운드 서비스는 없습니다.

### 오늘 실시간 수당 카운터 — `LivePay` (Overtime Live)
- **`LivePay` (신규 순수 Java)**: 「지금 출근」 기록이 있을 때 경과 분·휴게 제외 근무 분·예상 수당을 계산합니다. 화면에는 한 줄 컴팩트 배지 `근무 중 · 2시간 15분 · 예상 약 24,500원`(달력 탭 위, 누르면 오늘 날짜 상세)을 보여 줍니다.
- **시급제**: (경과 − 휴게) × 시급(60분당 반올림). **월급제**: 월 기본급은 고정이라 **기본 출퇴근 시간(regularStartMin~regularEndMin) 밖 연장 시간**만 골라 연장수당 1.5배(+야간 가산이 켜져 있으면 야간 연장 0.5배)를 `연장수당 약 N원`으로 별도 표시하고, 기본 시간 안이면 `기본 시간 내`, 기본 시간 미설정이면 `월급제 (기본급 포함)`으로 표시합니다.
- **안전 계산**: 자정 넘김(22:00 출근 → 익일 00:30), 휴게 차감, 24시간 상한(1440분에서 자르기), `Long` 뺄셈 넘침 포화, 시급 포화를 단위 테스트로 고정했습니다.
- **갱신**: 앱이 포그라운드에 있을 때만 `Handler` 30초 주기(`LivePay.TICK_MS`)로 갱신하고 `onPause`에서 `removeCallbacks(timerTick)`으로 반드시 멈춥니다(1초 타이머였던 기존 출퇴근 타이머도 30초 주기로 정리, 표시는 분 단위). 설정 → 빠른 출퇴근 기록의 타이머도 같은 계산을 씁니다.

### 근무 기록 빠른 필터 & 요약 — `ShiftSearch` 강화
- **빠른 필터 칩 6개**: `전체 / 연장 / 특근 / 야간 / 휴무·휴가 / 메모`. 급여·통계 탭 검색 카드에 360dp 가로 스크롤(`scrollRow`) 칩으로 두고, 검색어 없이도 그 정산 기간 내역을 즉시 거릅니다.
- **한 줄 합계**: `전체 9건 · 32시간 · 세전 추정 206,400원 · 5일 · 결근 1건 · 휴무·휴가 2건` / `연장 2건 · 17시간 · 세전 추정 103,200원 · 2일`처럼 건수·시간·예상액을 보여 줍니다. 검색어와 빠른 필터는 AND로 함께 걸립니다.
- **휴무·휴가**: 휴가·결근 표시 근무(`Shift.leaveType`·`absent`)와 휴무·휴가 기록(`LeaveEntry`)을 함께 담고 `[수정]`으로 바로 고칩니다. `전체` 필터에도 휴무·휴가 기록이 함께 보입니다. 칩 선택은 회전·재생성에도 유지(`shiftFilter`)되고, 입력할 때처럼 카드 안 결과만 다시 그립니다(전체 화면 `render()` 없음).

### 자체 벤치마크 발굴 — 월간 근무표 텍스트 공유 — `ScheduleShare`
- **`ScheduleShare` (신규 순수 Java)**: 정산 기간의 근무·휴무·휴가를 `[PayCal 근무표] 2026-12-01 ~ 2026-12-31` 한 장 텍스트로 만듭니다. 줄마다 `12/1 (화) 09:00~15:00 카페 · 6시간 · 메모: 오픈`, `12/25 (금) 22:00~익일 02:00 편의점 · 4시간 · 야간 · 공휴일(성탄절)`처럼 날짜·요일·시각·근무지·시간·연장·야간·특근·공휴일·결근·연차·메모를 담고, `— 휴무·휴가 —` 구역과 `합계: 근무 3일 · 20시간 · 연장 1일 · 야간 1일 · 특근 1일 · 결근 1건 · 휴무·휴가 3일`을 붙입니다. 최대 200줄(`MAX_LINES`), 근무지 필터 지원.
- **UI**: 급여·통계 탭 `SCHEDULE SHARE` 카드 — 미리보기와 `[근무표 복사]`·`[근무표 공유]` 버튼. 발굴 근거는 `docs/SOURCES.md` 30절(시프티 등 근태 앱의 근무표 다운로드 참고).

### 교차 보안·파서 감사
- **`AppUpdater.compareNumeric`**: `Integer.parseInt` 넘침 시 0을 돌려주던 `leadingInt`를 없애고 ASCII 숫자 문자열을 앞 0 제거·자릿수·사전순으로 비교합니다(`99999999999999999999.0` > `0.3.3`). 전각(０)·아랍어-인도(٠) 숫자는 0으로 차단합니다.
- **RFC 8259 숫자 문법 (`Json`·`AppUpdater.JsonParser`)**: `01`, `-01`, `1.`, `.5`, `1e`, `1e+`, `+1`, `1..2` 같은 숫자를 거부하고 `0`, `-0`, `10`, `0.5`, `1e3`, `1E+3`, `1.5e-2`만 받습니다. `PayStore.decode`·`BackupValidator`도 앞 0 숫자가 든 백업 JSON을 거부합니다.
- **`GeminiOcr.redact` 비밀 키-값 가림**: `"password":"…"`, `"token":"…"`, `"cookie":"…"`, `"session_id":"…"` 등 따옴표 키-값의 값을 `••••`로 가립니다(이스케이프된 `"password":"…"`, 닫히지 않은 값, 대소문자 변형 포함). OpenPGP 개인키 블록(`-----BEGIN PGP PRIVATE KEY BLOCK-----`)이 완전한 블록·잘린 블록 모두 통째로 가려지는 것도 회귀 테스트로 고정했습니다.
- **`SettingsGroups.updateSubtitle`**: 캐시된 최신 버전이 현재 설치 버전보다 오래돼도(`0.3.3` vs cached `0.3.2`) "새 버전"으로 안내하지 않고 "최신"으로 표시합니다(`AppUpdater.isNewer` 조건 회귀 테스트).

### v0.3.2 새 코드 감사 수정
- **`PatternFill` 덮어쓰기**: 연차·반차·무급·결근 표시 근무를 지우던 문제 — 휴가 기록은 보호해 건너뜁니다.
- **`PatternFill` 종료 시각**: `Plan.endMin` 1..1439 밖 값(예: 1500 = 25:00)을 받아 24시간을 넘는 근무를 만들 수 있던 문제 — invalid로 거절합니다(22:00~02:00 자정 넘김은 그대로 정상).
- **`ScheduleCheck` 기간 경계**: 기간 끝 뒤 lookahead(2일) 안의 두 근무끼리 겹쳐도 기간 보고에 들어오던 문제를 막고(`prevInPeriod`만 보고), 기간 마지막 날 → 다음 날 첫 근무의 11시간 미만 짧은 휴식은 보고합니다.
- **`WeeklyLimit`**: 1970년 이전(음수 epochDay) 근무 날짜 귀속을 `Math.floorDiv`로 바로잡고(일 귀속 0일 버그), 정확히 52시간일 때 `52시간 도달  (주 …` 공백 두 번을 고쳤습니다.
- **`archived` 엄격 규칙**: `Json.archivedFlag`로 불리언·숫자 1·문자열 "true"/"1"만 보관으로 읽습니다(숫자 2·-1·"TRUE"는 보관 아님 + `BackupValidator` 경고 — 안내 문구와 복원 결과 일치). 보관 근무지가 출퇴근 타이머 선택 칩에 남던 문제도 고쳤습니다.

### 저장·검증
- JVM 단위 테스트 **2,465/2,465 통과**(`sh tests/run-tests.sh`), v0.3.3 신규 검사 `v033Audit`: `LivePay`(시급제·월급제 연장/야간/조기 출근/기본 시간 내/미설정·자정 넘김·휴게·24시간 상한·Long 포화), `ShiftSearch` 빠른 필터(6종·휴무·휴가 기록·AND·근무지 필터·빈 결과), `ScheduleShare`(합계·텍스트·필터·전월 16일 기간·200줄 상한), `compareNumeric`·RFC 8259 숫자·비밀 키-값/OpenPGP 가림·`updateSubtitle`, v0.3.2 버그 수정 5건 회귀, 버전·문서·6개 언어 README.
- 매니페스트 `versionCode 33` / `versionName 0.3.3`, `AppUpdater.USER_AGENT` `PayCal/0.3.3`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.3.md`, `docs/SOURCES.md` 30절, 6개 언어 README v0.3.3 절.
- 릴리스 자산 `PayCal-0.3.3.apk` (9,863,961 bytes, SHA-256 `5648ea177e61199120b107f0df93779333dbfaee00486c46726051b93c52e17a`) · `PayCal-0.3.3.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 달력 위 실시간 수당 배지와 30초 갱신, 빠른 필터 칩 가로 스크롤·휴무·휴가 기록 [수정], 월간 근무표 복사·공유의 360dp 휴대폰·태블릿 가로 렌더링과 터치.

## v0.3.2 — 2026-12-27

`versionCode 32`. **주 40시간 / 52시간 누적 진행 바(`WeeklyLimit`)** · **그만둔 근무지 보관(`Workplace.archived`)** · **정산 기간(Pay Period) 프리셋(`PayPeriod`)** · **반복 근무 패턴 한 번에 채우기(`PatternFill`)**를 추가하고, 자체 벤치마크 발굴로 **근무 겹침 · 짧은 휴식 점검(`ScheduleCheck`)**을 넣었습니다. 잔여 버그 감사에서 찾은 24시간 넘는 출근 기록·명세서 PNG 실수령 줄 금액 겹침/최대 높이 초과·파일 이름 연도 범위·식대·결근 차감 넘침·총공제 부호 넘침·입금 이력 연도 표기 폭을 고쳤습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종·아코디언 5묶음 설정은 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다.

### 주 40시간 / 52시간 누적 진행 바 — `WeeklyLimit`
- **`WeeklyLimit` (순수 Java)**: 이번 주(월~일) 누적 근무시간을 계산합니다. 자정을 넘긴 근무(일 22:00~월 02:00)는 날짜별로 나눠 이번 주에 들어가는 시간만 세고(휴게는 근무가 시작된 쪽에서 먼저 뺌), 주 경계·해 넘김·윤년이 정확합니다. 결근·휴가·삭제된 근무지는 빼고, 보관(archive)한 근무지의 실제 근무는 그대로 셉니다.
- **단계·배지**: 40시간 이하 OK · 40시간 초과 `연장 주의` · 48시간(52시간 4시간 이내)부터 `52시간 근접` · 52시간 이상 `52시간 초과`(정확히 52시간이면 `도달`). 「급여·통계」 정산 요약 아래 `이번 주 근무시간 · 52시간 진행` 카드에 52시간을 100%로 본 단색 막대를 40시간 지점(77%)에서 두 칸으로 나눠 눈금(`40시간` | `52시간`)과 함께 보여 줍니다.

### 그만둔 근무지 보관(아카이브) — `Workplace.archived`
- **`archived` 필드(기본 `false`)**: 과거 근무·명세서·입금 이력·정산 계산은 그대로 보존하고, 새 근무 편집 근무지 칩·새 휴무·휴가 기록·반복 패턴 채우기·지금 출근의 선택 목록에서만 숨깁니다(기존 근무를 편집할 때는 그 보관 근무지가 남음).
- **`[보관]`/`[복구]` 버튼**: 설정 → 근무지 관리. 보관 근무지는 이름 옆 `보관됨`, 급여 필터 칩 `(보관)`으로 표시하고, 기본 근무지였으면 보관하지 않은 첫 근무지로 기본을 옮깁니다.
- **백업·지문·검증**: `PayStore.encode`는 기본값이면 `archived` 키를 생략해 예전 백업·`backupSignature`가 그대로이고, `true`면 `"archived":true`로 저장합니다. `PayStore.decode`·`BackupValidator`(`archivedWorkplaces`·요약 `보관 근무지 N곳`·비불리언 `archived` 경고)·CSV/JSON 왕복을 테스트로 고정했습니다.

### 급여 정산 기간(Pay Period) — `PayPeriod`
- **프리셋 3종**: `매월 1일~말일` / `전월 16일~당월 15일`(12월 정산 = 11/16~12/15, 정산 월 = 기간이 끝나는 달) / `사용자 지정 시작일(1~28일)`(기존 규칙 그대로 — 25일이면 12/25~1/24). `Workplace.payPeriodMode`(`""` / `"prev16"`)로 저장·백업·검증(`periodModeBad`).
- **근무지 편집**: 「급여 정산 기간」 칩과 즉시 미리보기(`이번 정산(12월) → 11/16 ~ 12/15`).
- **현재 기간 표시**: 「급여·통계」 제목 아래, 「내 예상 급여명세서」 카드 맨 위, 「월별 예상 vs 실제 입금 이력」 카드 맨 위(`DepositHistory.periodLine()`), `Payslip.text`, 명세서 PNG 부제에 `11/16 ~ 12/15 · 전월 16일~당월 15일`을 보여 줍니다. `DepositHistory`·`RecentMonths`·PNG·CSV·복사·공유·검색 모두 `PayPeriod.rangeFor`를 씁니다.

### 반복 근무 패턴 한 번에 채우기 — `PatternFill`
- **`PatternFill` (순수 Java)**: 기간(시작일~종료일 포함, 최대 366일)·요일(월~일)·근무지·출근/퇴근·휴게 또는 **정기 휴무**를 골라 한 번에 채웁니다. 이미 그 근무지 근무가 있는 날은 기본으로 건너뛰고, `기존 기록 덮어쓰기`를 켜면 그날 그 근무지의 기존 근무만 지우고 패턴 근무 하나로 바꿉니다(다른 근무지·휴가는 그대로). 휴무일 출근은 특근(`specialWork`)으로 표시합니다. 결과는 `근무 12건 추가 · 덮어씀 2건 · 건너뜀 5건`처럼 요약합니다.
- **다이얼로그**: 날짜 상세의 `반복 패턴 채우기 (요일·기간·휴무)` — 템플릿 칩으로 시각을 채우고, 요일·기간(`+2주`·`+4주`·`+8주`·`이번 달 말일`)·덮어쓰기를 고릅니다.

### 자체 벤치마크 발굴 — 근무 겹침 · 짧은 휴식 점검 — `ScheduleCheck`
- **`ScheduleCheck` (순수 Java)**: 정산 기간의 근무를 절대 시각으로 펼쳐 겹침(분)과 11시간 미만 휴식(분)을 찾습니다(자정 넘김 정확, 결근·휴가·삭제된 근무지 제외, 보관 근무지 포함). 「급여·통계」 이번 주 카드 아래 `근무 겹침 · 짧은 휴식 점검`으로 최대 3건 예시와 함께 요약합니다.

### 감사 수정
- **`Shift.endMinForElapsed` · `MainActivity.clockOut`**: 출근 뒤 24시간을 넘겨 퇴근을 누르면 시각만 비교해 1분·5분짜리 근무로 둔갑하던 버그 — 경과 분을 그대로 더해 1분~24시간으로 자르고 제한하면 토스트로 알립니다.
- **`PayslipImage.netLabelMaxWidthDp` · `PayslipRenderer`**: 실수령액 글자가 넓을 때 "예상 실수령액" 라벨과 겹치던 것을 금액 폭만큼 라벨을 줄여 말줄임하고, 최대 높이(1200dp)를 넘는 줄은 꼬리말·비트맵 밖으로 그리지 않습니다.
- **`PayslipImage.isSafeFileName`**: `PayCal-payslip-0000-12.png`·`9999-12.png`처럼 `fileName`이 만들 수 없는 연도를 거부(1900~2999년만).
- **`PayCalculator`**: 메모리 안 식대·결근 차감이 저장 한도(1억 원)를 넘으면 곱셈이 총액을 음수로 돌리던 문제 — 저장 한도로 자릅니다.
- **`PayslipImage.totalDeduction`**: 공제+추가 차감 합이 long을 넘으면 `총공제`가 지급(+)처럼 보이던 것을 `-Long.MAX_VALUE`로 포화.
- **`DepositHistory.Row.shortLabel`**: `26.1` → `26.01` 두 자리 달 표기.

### 저장·검증
- JVM 단위 테스트 **2,422/2,422 통과**(`sh tests/run-tests.sh`), v0.3.2 신규 검사 `v032Audit`: `WeeklyLimit`·`PayPeriod`·`PatternFill`·`ScheduleCheck`·`Workplace.archived`·백업 왕복/지문/검증·감사 수정 6건·버전·문서·6개 언어 README.
- 매니페스트 `versionCode 32` / `versionName 0.3.2`, `AppUpdater.USER_AGENT` `PayCal/0.3.2`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.2.md`, `docs/SOURCES.md` 29절, 6개 언어 README v0.3.2 절.
- 릴리스 자산 `PayCal-0.3.2.apk` (**9,851,673 bytes**, SHA-256 `655363ce7056feb55a651369ff276bbdb29792f2c98e19bab597a559c811c757`) · `PayCal-0.3.2.apk.sha256` (GitHub Releases `Latest`), 기존 `/workspace/paycal-keystore/` 재사용·APK Signature Scheme v3 전용.
- 실기기 미검증: 주 52시간 막대·보관/복구·정산 기간 프리셋·반복 패턴 다이얼로그·근무 점검 안내의 360dp 휴대폰·태블릿 가로 렌더링과 터치, 전월 16일~당월 15일 프리셋의 명세서 PNG 공유·SAF 저장.

## v0.3.1 — 2026-12-27

`versionCode 31`. **예상 급여명세서 PNG 이미지 공유·저장**과 **월별 예상 vs 실제 입금 이력** 카드를 추가하고, 잔여 버그 감사에서 찾은 `DateTimeInput` 24:xx·`MoneyInput` 넘침 포화·`ShiftSearch` 특근 추정·`PayStore` CSV의 삭제된 근무지·빈 기간 문제를 고쳤습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그·아이콘 5종·아코디언 5묶음 설정은 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다.

### 예상 급여명세서 이미지(PNG) — `PayslipImage`·`PayslipRenderer`·`PayslipProvider`
- **`PayslipImage` (순수 Java)**: 「내 예상 급여명세서」 이미지의 행 목록(지급 내역 → 총지급(세전) → 공제 내역(음수 −) → 예상 실수령액 → 실제 입금액 비교), 부호(`charge`), 0원 항목 생략, 빈 달 안내, 머리글·정산 기간 부제·꼬리말, 높이 예산(최소 300dp·최대 1200dp·비트맵 1080px 폭), 코드 포인트 경계 말줄임(`ellipsize` — 이모지 쌍을 가르지 않음), 흰 종이 단색 색, 안전한 파일 이름(`PayCal-payslip-YYYY-MM.png`·`isSafeFileName`)을 정하고 JVM 테스트로 고정했습니다.
- **`PayslipRenderer` (Canvas/Bitmap)**: 1080px 폭(360dp × 3) 흰 바탕에 제목·정산 기간·범위·항목·금액(오른쪽 정렬)·합계 구분선·연회색 실수령 줄·꼬리말을 그려 PNG 바이트로 만듭니다. `PayslipImage.ellipsize`를 실제 `Paint.measureText`로 그대로 써서 긴 이름·금액이 칸을 넘지 않게 하고, 앱 전용 `cache/payslips/`에 `.part` 임시 파일 → rename으로 쓰며 지난 공유 이미지는 정리합니다. 그라데이션·장식 없음.
- **`PayslipProvider` (읽기 전용 ContentProvider, 비공개)**: `content://dev.warage.paycal.payslips/PayCal-payslip-YYYY-MM.png` 하나만 `PayslipImage.isSafeFileName`으로 검증해 제공합니다. 심볼릭 링크·canonical 부모 검사, `O_RDONLY|O_NOFOLLOW|O_CLOEXEC` + `fstat(S_ISREG)` + `dup`(TOCTOU 방어), 쓰기 거절, `getType` `image/png`. manifest에 `exported=false`·`grantUriPermissions=true`로 등록하며 **권한은 늘리지 않습니다**(저장소 권한 없음).
- **버튼 2개**: 「내 예상 급여명세서」 카드에 `명세서 이미지 공유`(ACTION_SEND + `FLAG_GRANT_READ_URI_PERMISSION` + `ClipData`)와 `이미지로 저장`(SAF `ACTION_CREATE_DOCUMENT`, `image/png`, 제안 이름 `PayCal-payslip-YYYY-MM.png`). SAF 대기 중에는 `cache/pending_payslip.png`에 바이트를 임시 보관(심볼릭 링크 거부·32MB 상한·`pendingExportKind="png"` 정리 규칙)하고, 저장이 끝나면 `예상 급여명세서 이미지를 저장했습니다 · N바이트`를 남깁니다. 이미지는 공유·저장을 누를 때만 만듭니다.

### 월별 예상 vs 실제 입금 이력 — `DepositHistory`
- **`DepositHistory` (순수 Java)**: 최근 12개월(1~24 조정)의 월별 예상 실수령액과 저장된 실제 입금액(`data.deposits`)을 비교합니다. 예상 금액은 「급여·통계」 정산 카드와 같은 식(`PayCycle.rangeFor` 기간 + 같은 근무지 필터 + 그 정산 월에 귀속된 추가 지급·차감)으로 계산합니다. 입금 기록이 있거나 근무·지급 기록이 있는 달만 최신 순으로 담고, 합계(`일치/덜 들어옴/더 들어옴` 횟수·차액 총합·예상/실제 합계)는 입금 기록이 있는 달만 더합니다. 범위 밖 입금 기록 수 안내, `shortLabel`("12월"/"26.12"), 칸 글자(`amountCell`·`signedCell`·`signedWon`), 360dp 휴대폰~태블릿 표 칸 폭 예산(`columnWidthDp`·`cellTextWidthDp`) 포함.
- **카드**: 「급여·통계」 `내 예상 급여명세서` 아래 `DEPOSIT HISTORY` 섹션. 요약 한 줄·기간 안내·예상/실제 합계 두 칸은 늘 보이고, `월 | 예상 | 실제 | 차이` 표는 `Views.disclosure` 접이식(기본 접힘)입니다. 줄을 누르면 그 정산 월로 이동(`payYear`/`payMonth`)하고, 입금 기록이 없으면 짧은 안내만 보여 줍니다. 입금 기록이 없으면 `입금 기록 없음` 안내.
- **백업 일관성**: 저장 구조를 바꾸지 않고 `deposits` 배열만 읽습니다 — `PayStore.encode`/`decode` 왕복, `backupSignature`(입금액 추가·변경 시 지문 변화), `BackupValidator` 검증과 같은 값을 봅니다(테스트로 확인).

### 감사 수정
- **`DateTimeInput.parseTime` 24:xx**: `24:30`·`2430`·`24:01`이 00:30·00:01로 둔갑하던 것을 거부합니다(24시는 정각 `24:00`·`2400`·`24시`만 — v0.2.9 `DocumentParser`와 같은 규칙).
- **`MoneyInput` (신규 순수 Java) · `MainActivity.parseMoney`**: 19자리 이상 금액이 `Long.parseLong` 예외로 0으로 읽혀 **실제 입금액을 한도 초과로 저장하면 저장된 입금액이 지워지던 문제**를 `Long.MAX_VALUE` 포화로 고쳤습니다(호출부의 `MAX_ADJUSTMENT_AMOUNT` 상한으로 잘려 한도값으로 저장). `clamp`·`parseClamped` 제공.
- **`ShiftSearch` 세전 추정 — 특근·공휴일**: 시급제 5인 이상 특근 수당 0.5배를 더하고, 공휴일에는 특근 시간을 공휴일 가산에서 뺍니다(평일 특근 6h 61,920 → 92,880원, 공휴일 특근 10h 165,120 → 154,800원 — `PayCalculator` 하루 급여와 같음). 5인 미만 특근은 0원 그대로.
- **`PayStore.exportCsv`**: 급여 계산에서 빠지는(삭제된 근무지를 가리키는) 근무가 근무기록 표에만 남던 문제를 고쳤습니다. 기간이 반쪽(`toExclusive` null)일 때의 `NullPointerException`도 막습니다.

### 저장·검증
- JVM 단위 테스트 **2,369/2,369 통과**(`sh tests/run-tests.sh`), v0.3.1 신규 검사 56개(`v031Audit`): `PayslipImage` 행·부호·빈 달·음수 차감·`Long.MIN_VALUE`·말줄임(이모지 경계)·높이·파일 이름, 렌더러·제공자·manifest·MainActivity 소스 계약, `DepositHistory`(최신 순·차이/tone·합계·필터·연말 시작일 25일·윤년 2/29·범위 보정·360dp/태블릿 칸 폭·백업 왕복·지문·검증), `DateTimeInput` 24:xx, `MoneyInput` 포화·클램프, `ShiftSearch` 특근/공휴일/5인 미만, CSV 삭제된 근무지·null 기간, 버전·문서·6개 언어 README.
- 매니페스트 `versionCode 31` / `versionName 0.3.1`, `AppUpdater.USER_AGENT` `PayCal/0.3.1`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.1.md`, `docs/SOURCES.md` 28절, 6개 언어 README v0.3.1 절.
- 릴리스 자산 `PayCal-0.3.1.apk` (**9,835,289 bytes**, SHA-256 `1a0db8e9ba1e30d969116d8d09d2d459980a759127cce65e4601152f88ba573f`) · `PayCal-0.3.1.apk.sha256` (GitHub Releases `Latest`).
- 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용. 실기기 미검증: 명세서 PNG 실제 렌더링·공유 시트 전달·SAF 저장, 입금 이력 표의 360dp 휴대폰·태블릿 가로 배치.

## v0.3.0 — 2026-12-27

`versionCode 30`. **NextStop v0.1.13 · PadGuard v0.1.12 · PadRemote v0.1.11의 교차 감사에서 나온 가장 강한 수정을 PayCal에 이식**하고, 그동안의 실사용 피드백(큰 버튼·열린 팝업 글꼴)에 맞춰 **태블릿 세로 버튼 알약 · 열린 다이얼로그 글꼴 배율 실시간 재계산 · 업데이트 다운로드 진행률**을 넣었습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그는 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다.

### 파서·보안·진단 강화
- **`AppUpdater` JSON 파서 (RFC 8259)**: 문자열 안의 **날것 제어 문자(U+0000..U+001F)** — 이스케이프 없는 LF·CR·TAB·NUL·U+001F — 를 이제 거절합니다(`control char in string`). 예전에는 JSON 문자열에 그대로 넣었습니다. `\uXXXX` 이스케이프는 `Json.isHex4`로 **영문·숫자 4자리 ASCII hex만** 허용(부호 `+/-`·전각 숫자·모자란 자리 거절)을 회귀 테스트로 고정했습니다. DEL(U+007F)은 C0 제어 문자가 아니라 허용됩니다.
- **`UpdateProvider`·`ScanProvider` 열 이름 정리 (`AppUpdater.isBlankColumn`)**: `String.trim()`이 지우지 못하는 보이지 않는 공백·문자만 있는 열 이름 — NBSP `U+00A0`, 전각 공백 `U+3000`, BOM `U+FEFF`, 너비 0 문자 `U+200B–U+200D`·`U+2060` — 도 빈 열 이름으로 보고 버립니다(남는 열이 없으면 `[_display_name, _size]`). MatrixCursor에 보이지 않는 이름의 열이 들어가 호출부가 깨지던 문제를 막습니다.
- **`GeminiOcr.redact` PEM 개인키 블록 가림 (`PRIVATE_KEY_BLOCK`)**: `-----BEGIN [RSA|EC|OPENSSH|ENCRYPTED] PRIVATE KEY-----` 와 `-----BEGIN PGP PRIVATE KEY BLOCK-----`부터 짝이 맞는 `-----END …-----`까지(끝 줄이 잘린 블록은 문자열 끝까지) 통째로 `••••` 하나로 가립니다. 키 치환·AIza 패턴보다 먼저 적용합니다.
- **짝 없는 서로게이트 정리 (`Json.stripLoneSurrogates`)**: `AppUpdater.summarizeBody`·`GeminiOcr.redact`·`GeminiOcr.snippet`이 잘라내기 전에 잘린 `\uD83D` 같은 반쪽 이모지를 먼저 버려 깨진 글자가 팝업·오류 문구에 남지 않습니다. 정상 이모지(서로게이트 쌍)는 그대로 둡니다.

### 업데이트 다운로드 진행률 (`UpdateProgress`·`AppUpdater.downloadBytes`)
- **`UpdateProgress` (순수 Java)**: `percent(done, total)`은 `done * 100`이 long을 넘지 않게 실수 비율로 계산(예: `Long.MAX_VALUE - 1 / Long.MAX_VALUE` = 99%)하고, 받은 양은 전체를 넘지 않게 잘라 보여 줍니다(`format(9,000,000, 5,000,000)` → `100% · 4.8 / 4.8 MB`). `format`·`unknown`·`busyLine`·`shouldEmit` 제공.
- **진행 콜백**: `AppUpdater.downloadBytes(url, ProgressListener)`가 `Content-Length` 기준으로 받은 양·전체 크기를 알립니다. `shouldEmit`이 퍼센트가 바뀔 때·최소 150ms 간격으로 제한하되, **마지막 100%(`done >= total`) 콜백은 제한 시간과 상관없이 절대 버리지 않습니다**. `UpdateCenter.downloadAndVerify`에 5번째 인자 오버로드를 추가하고, UPDATE 카드 진행 줄이 화면을 다시 그리지 않고 글자만 `업데이트 내려받는 중… 42% · 0.9 / 2.1 MB`로 바뀝니다(`updateBusyView`).

### UI 크기·실시간 설정
- **태블릿 세로 버튼 알약 (`DialogLayout.verticalButtonWidthSpec`·`Views.styledButton`)**: 넓은 화면(≥600dp)의 세로 카드·다이얼로그 버튼은 `WRAP_CONTENT` 알약으로 묶어 버튼 하나가 800dp+ 폭을 가로지르지 않습니다. 폰(360dp)의 전체 폭 버튼과 가로 줄의 균등 weight 버튼은 그대로입니다.
- **열려 있는 다이얼로그 글꼴 실시간 재계산 (`Views.refitTextSizes`·`MainActivity.refitActiveDialogText`)**: `fontScale`·`density`도 manifest `configChanges`라 Activity가 재생성되지 않습니다. `Views.textSize`가 TextView에 `(sp, 상한)`을 `R.id.tag_text_spec` 태그로 기억해 두고, `onConfigurationChanged`에서 글꼴 배율·밀도가 바뀐 것을 감지하면 열린 다이얼로그(activeDialog·pickerDialog)의 모든 글자(제목·본문·버튼·입력칸·캡션)를 **다시 1.25×/1.2× 상한 안에서** 다시 칠하고 창 폭과 `FormDialogBox` 높이 상한도 새 화면에 맞춥니다. v0.2.9까지는 팝업이 열린 채 글꼴을 바꾸면 페이지는 다시 그려지는데 팝업 글자만 옛 px 크기로 남았습니다.
- **앱 정보 요약 (`AppFacts.FEATURE_SUMMARY`)**: v0.3.0 항목(태블릿 세로 버튼 알약·열린 팝업 글꼴 실시간 재계산·다운로드 진행률)을 기존 요약에 이어 붙였습니다.

### 계산·저장 감사
- **월 고정 식대·고정수당 극단값 (`PayCalculator`)**: `fixedMealNonTax`·`fixedAllowance`를 `PayStore.MAX_FIXED_ALLOWANCE`(1억 원)로 바로 잘라 `Long.MAX_VALUE`가 `gross`·`taxable` 합계를 넘침으로 음수로 돌리지 않습니다(`PayStore.decode`·`BackupValidator`와 같은 한도 — 음수는 0원). 초과 식대는 20만 원까지 비과세·나머지 과세가 그대로입니다.
- **휴가와 근무가 겹친 날 (`restDays`)**: 반차(4h)와 같은 날 근무처럼 유급 휴가와 실제 근무가 한 날짜에 함께 있으면 그날을 근무일과 휴가일로 두 번 빼 `restDays`가 1일 적게 나오던 문제를 고쳤습니다. 이제 휴가만 있는 날(`leaveOnlyDays`)만 휴가일로 빼서 고정 휴무 참고치가 정확합니다.
- **공휴일 급여 방식 + 휴가 겹침 검증**: 공휴일(`legal`/`extra_15`)에 같은 날 유급 휴가와 근무가 함께 있을 때 공휴일 가산이 실제 근무 시간에만 붙고(휴가 시간 제외), 휴가만 있는 공휴일은 가산 0원임을 `extra_15`·`legal`·시급제 반차 조합으로 테스트에 고정했습니다.
- **`GeminiOcr.maskKey`**: 짧은 키·비ASCII(한글) 키는 아무 글자도 드러내지 않고 빈 문자열을 돌려줍니다(정상 키는 끝 4자리만).

### 저장·검증
- JVM 단위 테스트 **2,313/2,313 통과**(`sh tests/run-tests.sh`), v0.3.0 신규 검사 45개(`v030Audit`): RFC 8259 날것 제어 문자·`\uXXXX` 엄격 4자리 hex, `isBlankColumn`·보이지 않는 열 이름 13종, `GeminiOcr.redact` PEM 6종·잘린 블록·서로게이트·`snippet` 절단, `Json.stripLoneSurrogates`, `maskKey` 짧은/한글 키, `UpdateProgress` overflow·클램프·`shouldEmit` 마지막 100% 보장, `downloadBytes(url, listener)` 실제 HTTP 진행 콜백(단조 증가·마지막 100%), `verticalButtonWidthSpec`, `Views.refitTextSizes`·`onConfigurationChanged`·`refitActiveDialogText` 소스 계약, 식대·고정수당 `Long.MAX_VALUE`/음수, `BackupValidator` 같은 한도 경고, 공휴일+휴가+근무 4조합, `restDays` 30일.
- 매니페스트 `versionCode 30` / `versionName 0.3.0`, `AppUpdater.USER_AGENT` `PayCal/0.3.0`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.3.0.md`, `docs/SOURCES.md` 27절, 6개 언어 README v0.3.0 절.
- 릴리스 자산 `PayCal-0.3.0.apk` (**9,823,001 bytes**, SHA-256 `011a813683a3ae99abc0f503c7b1d9e23f839b82a118a65c83bd09ebaf65bb73`) · `PayCal-0.3.0.apk.sha256` (GitHub Releases `Latest`).
- 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용. 실기기 미검증: 태블릿 세로 버튼 알약, 팝업을 연 채 글꼴 크기를 바꿨을 때의 실시간 재계산, 업데이트 다운로드 진행률 표시.

## v0.2.9 — 2026-12-27

`versionCode 29`. **시스템 글꼴 배율 상한**과 **가로 태블릿 버튼 폭 420dp 상한**, **달력 칸 세로 예산(6 화면 × 4 글꼴 배율)**을 넣고, 업데이트 팝업 요약을 화면·글꼴에 맞춰 계산하며 마크다운 표 구분줄·수평선을 지웁니다. 그 밖에 심층 감사에서 찾은 로직·보안 문제를 고쳤습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그는 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다.

### 글꼴 배율 상한 (`FontScale`·`Views.textSize`)
- **시스템 fontScale을 상한 안으로**: Android의 `TextView.setTextSize(sp)`는 `scaledDensity = density × fontScale`을 곱해 기기 글꼴이 1.5×·2.0×이면 17sp 제목이 34sp가 되어 업데이트 팝업·폼·버튼·달력이 화면 밖으로 넘쳤습니다. 이제 `Views.textSize`가 `TypedValue.COMPLEX_UNIT_PX`로 픽셀을 직접 지정하며 시스템 배율을 **다이얼로그 1.25× · 버튼/칩/달력/입력칸/피커 1.2× · 페이지 1.25×**로 자릅니다(최소 1.0× — 글꼴을 줄여도 기본 크기 밑으로 내려가지 않음).
- **모든 `setTextSize` 한곳 경유**: `Views`·`MainActivity`의 60여 곳 `setTextSize`를 `Views.dialogText`·`controlText`·`pageText`로 바꿔 새 코드가 상한을 빠뜨릴 수 없게 했습니다. `MainActivity`에 직접 `setTextSize` 호출 0건.
- **플랫폼 `NumberPicker`**: 시간 피커 휠은 `Views.clampedContext(this, FontScale.CONTROL_MAX)`(`Context.createConfigurationContext`로 fontScale을 1.2× 안으로 자름)로 만들어 글꼴 2.0×에서도 숫자가 넘치지 않습니다.
- **가로 태블릿 동작 버튼 줄 420dp 상한 (`NarrowLayout.ACTION_ROW_MAX_DP`·`Views.actions`)**: 폭 600dp 이상 화면에서 버튼 줄을 최대 **420dp**로 자르고 오른쪽(`Gravity.END`)에 붙여, 한 줄·두 버튼이 800dp+로 늘어나지 않습니다. 좁은 화면은 카드 내용 폭 그대로입니다.
- **달력 칸 세로 예산 (`NarrowLayout.calendarCellFit`)**: 날짜 원 + 공휴일 이름 + 휴무·휴가 태그 + 근무 칩 + `+N` + 하루 급여 줄을 화면 6종(360×640·412×915·800×480·960×540·800×1280·1280×800dp) × 글꼴 배율 4종(1.0·1.3·1.5·2.0×)에서 검사합니다. 800×480 가로 6주 달(행 35dp)·960×540 6주 달(행 45dp)처럼 행이 짧으면 **날짜 원 20dp→18dp→14dp·칩 글자 7sp→6.5sp**로 단계적으로 줄이고(날짜 숫자도 함께), 자리가 모자라면 공휴일 이름 → 휴무·휴가 태그 순으로 접어 모든 조합이 잘리지 않게(`fits`) 합니다. 계산한 `dayCircleDp`·`dayTextSp`·`chipTextSp`·`compactChip`을 실제 뷰 그리기에 그대로 씁니다.

### 업데이트 팝업 요약 (`UpdatePopup.summaryChars`·`AppUpdater.summarizeBody`)
- **화면·높이·글꼴 맞춤 글자 수**: 560자 고정 → 화면 폭·높이·글꼴 배율(1.25× 상한)로 상자 85% 상한 · 스크롤 밖 높이(제목 줄·버튼 세로/가로) · 줄당 글자 수 · 보이는 줄 수를 계산해 **휴대폰 ≤320자 · 태블릿(폭 ≥600dp) ≤480자 · 최소 120자**로 정합니다(`UpdatePopup.SUMMARY_CHARS`=320, `PHONE_SUMMARY_CHARS` 320, `TABLET_SUMMARY_CHARS` 480). 360×640@1.0×=320 · @1.3×+=210 · 960×540@1.0×=480 · 800×480@1.0×=430.
- **마크다운 정리**: 표 구분줄(`|---|---|`, `| :--- | ---: |`)과 수평선(`---`, `***`, `___`, `- - -`)을 줄째 버리고, 인용(`>`) 기호를 덜고, 인라인 링크 `[글자](주소)`는 글자만 남깁니다.

### 로직·보안 감사 수정
- **`PayStore.decode`**: `regularStartMin`/`regularEndMin`을 `(int)`로 캐스팅하기 전에 범위를 잘라 `4294967296`(2^32)이 00:00으로 둔갑하던 넘침을 막았습니다(`clampClockLong`). 이제 범위 밖·음수는 미설정(-1)으로 읽혀 `BackupValidator`의 범위 경고와 일치합니다.
- **`PayRules.won(Long.MIN_VALUE)`**: `Math.abs`가 음수 그대로라 콤마가 어긋나던 표시를 고쳤습니다.
- **`ShiftSearch` 세전 추정**: 근무지의 `nightAllowance`가 꺼져 있어도 야간 0.5배를 더하던 문제를 고쳐 `PayCalculator`와 같은 규칙으로 맞췄습니다.
- **`RecentMonths.of`**: 잘못된 월(0·13)에 `LocalDate.of`가 예외를 던지지 않게 연도(1900~2999)·월(1~12)을 보정합니다.
- **`DocumentParser`**: `24:30`이 00:30으로, `9시 90분`이 10:30으로 둔갑하던 시각을 거부합니다(24시는 정각 `24:00`만 인정, 분은 0~59).
- **`AppUpdater.downloadBytes`**: 리다이렉트를 `safeRedirectUrl`로 풀어 http/https만 따릅니다(`file:`·`javascript:`·`data:`·빈 주소 거절).
- **회전·키보드(IME)·입금액**: 회전 시 열린 폼 다이얼로그의 높이 상한(`FormDialogBox.setMaxHeightPx`)을 새 화면 85%로 다시 맞추고, 다이얼로그 창에 `SOFT_INPUT_ADJUST_RESIZE`를 주고 화면 인셋에 `WindowInsets.Type.ime()` 바닥 패딩을 더해 입력칸이 키보드에 가리지 않게 했습니다. 실제 입금액 차이 표시·저장 두 곳 모두 `MAX_ADJUSTMENT_AMOUNT`(100,000,000원)로 미리 잘라 화면·토스트·저장값을 일치시켰습니다.

### 저장·검증
- JVM 단위 테스트 **2,268/2,268 통과**(`sh tests/run-tests.sh`), v0.2.9 신규 검사: `FontScale` 상한·px·effectiveSp, `Views.textSize` COMPLEX_UNIT_PX 소스 계약, `actionRowWidthDp` 420dp, 달력 6 화면 × 4 배율 × 5·6주 × 공휴일·태그 × 근무 0~5건 = 1,152조합 매트릭스, 800×480 3단계·960×540 1단계·360×640 공휴일+태그 접기, `UpdatePopup.summaryChars` 6×4 예산, `summarizeBody` 표·수평선·인용·링크, 캐스트 넘침·`Long.MIN_VALUE`·야간 가산 끄기·잘못된 월/시각·리다이렉트 스킴·IME/회전/입금액 소스 계약, 공휴일+야간+8시간 초과+특근 복합 계산.
- 매니페스트 `versionCode 29` / `versionName 0.2.9`, `AppUpdater.USER_AGENT` `PayCal/0.2.9`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.2.9.md`, `docs/SOURCES.md` 26절, 6개 언어 README v0.2.9 절.
- 릴리스 자산 `PayCal-0.2.9.apk` (**9,818,905 bytes**, SHA-256 `ffe20491c9a47330f78ff40b91e88b58892a075aa59144228ef35bebd87857d6`)·`PayCal-0.2.9.apk.sha256` (GitHub Releases `Latest`).
- 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용. 실기기 미검증: 360dp·가로 태블릿에서 글꼴 1.3~2.0×일 때 다이얼로그·달력·버튼 줄, 키보드가 올라온 폼, 회전 뒤 다이얼로그 높이, `NumberPicker` 휠 크기.

## v0.2.8 — 2026-12-27

`versionCode 28`. **버튼·업데이트 팝업 글자 크기 감사**(동작 버튼 14sp·40dp, 다이얼로그 제목 17sp·본문 14sp·여백 20dp, 업데이트 요약 560자)와 그동안 남아 있던 로직·보안 버그를 고쳤습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그는 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다.

### 버튼·다이얼로그 글자 크기
- **`DialogLayout` 타이포그래피 예산**: `TITLE_SP 17`, `BODY_SP 14`, `BUTTON_SP 14`, `PADDING_DP 20`, `BUTTON_HEIGHT_DP 40`, `BUTTON_PAD_H_DP 16`, `BUTTON_PAD_V_DP 8`, `BUTTON_GAP_DP 8`, `COMPACT_BUTTON_HEIGHT_DP 34`, `CHIP_HEIGHT_DP 38`과 판정 함수(`fitsButtonText`·`fitsDialogTitle`·`fitsDialogBody`·`fitsButtonHeight`).
- **`Views.styledButton`**: 동작 버튼 15sp·50dp·20/12dp → **14sp·40dp·16/8dp**, 버튼 사이 간격 8dp, `includeFontPadding=false`. `Views.BODY` 15 → 14sp. 목록 `[수정]`/`[삭제]` 캡슐(13sp·34dp)은 그대로.
- **입력칸·칩·설정**: `field`·`pickerField` 15 → 14sp(높이 48dp 유지), `choiceChip` 42 → **38dp**·여백 12/6dp, 설정 묶음 제목 15 → 14sp.
- **업데이트 팝업·모든 다이얼로그**: `showGlassDialog`·`showFormDialog`·`pickerShell`·`openMonthPicker`·`showDayDialog`·날짜 피커 제목 20 → **17sp**, 본문 15 → **14sp**, 여백 28/24/22 → **20dp**. 업데이트 팝업 요약 `700 → 560자`(`UpdatePopup.SUMMARY_CHARS`), 연속 공백 정리. 360×640dp 휴대폰 스크롤 영역 367dp, 960×540dp 가로 태블릿 330dp(계산 예산).
- **작은 UI 버그**: 날짜 피커 `[오늘]` 버튼을 꽉 찬 가로 → 가운데 작은 알약(WRAP_CONTENT). 근무지 편집에서 `기본 출퇴근 시간 사용` OFF 때 제목·시각 줄 전체를 숨김(빈 라벨 제거). 월급제 근무 편집 안내를 `시급 0원` 대신 `월급제 · 기본급 N원 · 통상시급 N원`으로.

### 보안·로직 수정
- **`GeminiOcr.recognizeAt`**: BOM·제로폭 문자가 섞인 키를 `normalizeKey`로 정리해 `x-goog-api-key` 헤더에 보냄(예전에는 `trim()` 원문 → 보이지 않는 문자 포함). `redact`도 정규화 키를 가림.
- **비절단**: `AppUpdater.summarizeBody`·`GeminiOcr.snippet`이 이모지(서로게이트 쌍) 반쪽에서 자르지 않음.
- **`SettingsGroups.updateSubtitle`**: 문자열 비교 대신 버전 비교(`AppUpdater.isNewer`) — 직접 설치한 새 버전·프리릴리스를 `최신`으로 표시.
- **`BackupValidator`**: `leaves`·`deposits` 배열 종류/항목/날짜/종류/근무지/귀속 월/중복 id·월/금액 상한 검사와 경고·요약(`droppedLeaves`·`droppedDeposits`·`duplicateDeposits`·`depositCount`), `PayStore.decode`와 같은 규칙.
- **`Payslip.ActualDeposit`**: 금액을 백업 상한(`MAX_ADJUSTMENT_AMOUNT` 100,000,000원)으로 즉시 클램프. **`LeaveEntry.isKnownKind`** 추가.
- **`ScanProvider.query`**: `AppUpdater.sanitizeProjection`으로 빈 열 이름·null 열 정리. **`UpdateCenter`**: 예기치 않은 `Throwable`도 마지막 확인 실패로 기록해 15분 뒤 재시도.

### 저장·검증
- JVM 단위 테스트 **2,235/2,235 통과**(`sh tests/run-tests.sh`), v0.2.8 신규 검사 21개 + 기존 v0.0.1~v0.2.7 회귀.
- 매니페스트 `versionCode 28` / `versionName 0.2.8`, `AppUpdater.USER_AGENT` `PayCal/0.2.8`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.2.8.md`, 6개 언어 README v0.2.8 절.
- 릴리스 자산 `PayCal-0.2.8.apk` (**9,814,809 bytes**, SHA-256 `60abeeee5613cf40d03dd32cdf777eab6eaf8b5726b4aa0331427244d648017a`)·`PayCal-0.2.8.apk.sha256` (GitHub Releases `Latest`).
- 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용. 실기기 미검증: 360dp·가로 태블릿에서의 버튼 높이·팝업 글자·스크롤 위치, 날짜 피커 `[오늘]` 알약, 기본 출퇴근 시간 토글 숨김.

## v0.2.7 — 2026-12-27

`versionCode 27`. 사용자가 직접 잡아 준 버그를 한 번에 고치고, **컴팩트 [수정]/[삭제] 캡슐 버튼 · 접이식 5묶음 설정 · 급여·통계 [기본급·기준 수정] · 정직원 공휴일 급여(법정/추가수당형) · 특근 수당**을 담았습니다. 하단 탭 4개·권한 2개·단색 배경·불투명 다이얼로그는 그대로이며 기존 데이터·백업은 100% 하위 호환됩니다.

### 버튼 겹침·설정 개편
- **`compactActionButton`·`actionPair`**: 목록 줄 동작 버튼을 13sp·높이 34dp·최소폭 48dp·좌우 12dp/위아래 6dp·캡슐(999)·1dp 테두리·한 줄 말줄임 하나로 통일. `[수정]`(채움)·`삭제`(위험 톤)·기본(연한 테두리). `actionPair`가 버튼 사이를 8dp 띄우고 WRAP_CONTENT라 둥근 끝이 겹치지 않는다.
- **휴무·유급휴가 현황·당월 추가 지급·차감·주별 상세·날짜 상세·검색·근무지·템플릿**: 글을 전체 폭으로 두고 `[수정]`/`[삭제]`는 아래 오른쪽 정렬 줄에 8dp 간격으로 둔다. 4dp/6dp 좁은 간격·음수 여백 제거.
- **접이식 5묶음 `설정` (`SettingsGroups`)**: `근무지 · 급여 기준` / `스캔 · OCR · AI` / `화면 · 테마 · 언어` / `백업 · 복원 · 내보내기` / `업데이트 · 앱 정보`. 처음에는 모두 접힘, 한 번에 하나만 펼침, 다시 그리기·테마 전환·회전에도 `expandedSettingsGroup` 유지. 오른쪽 요약(`2곳 · 정직원 포함`, `온디바이스 · Gemini OFF`, `자동 · 한국어`, `최근 백업 12/26`, `v0.2.7 · 최신`)은 현재 값에서 실시간 생성. 56dp 행·1dp 헤어라인·셰브론. 기존 설정 기능 100% 보존.
- **급여·통계 [기본급·기준 수정]**: 정산 요약 카드와 `내 예상 급여명세서` 카드에 compact 버튼. `openBasePayEditor()`가 필터 근무지 → 근무지 1곳 → 여럿이면 선택 창 순으로 `openWorkplaceEditor()`를 바로 연다. `설정 → 근무지 · 급여 기준`에서 근무지 행 자체를 눌러도 편집 창이 열린다.

### 공휴일 급여·특근 수당
- **정직원(기본 시간 설정) 공휴일 0원 버그 수정**: `regMode`에서 `Holiday.isHoliday(d)` 분기를 건너뛰던 문제. 이제 공휴일에도 `holidayExtra`를 계산한다.
  - `holidayPayMode = "legal"`(기본): 월 기본급에 공휴일 유급이 포함된 것으로 보고 기본 시간 안 8h 이내 `0.5배`·초과 `1.0배` 가산. 기본 시간 밖은 연장 1.5배로 이미 세므로 같은 시간을 두 번 넣지 않는다. 12/25 16:00~22:00(6h) = `27,273원`(세전 1,927,273), 14:00~22:00 = 연장 27,273 + 휴일 27,273 = 54,546원.
  - `holidayPayMode = "extra_15"`(추가수당형 · 빨간날 별도 1.5배): 공휴일 근무 시간 전부에 1.5배를 따로 더하며 기본 시간 밖 연장 1.5배와 각각 더한다. 16:00~22:00 6h = `81,819원`, 14:00~22:00 = 연장 27,273 + 공휴일 109,092 = 136,365원. 5인 미만이어도 사용자가 고른 방식은 적용.
  - 5인 미만 + 법정 기준이면 0원이지만 `ds.holiday = true`, 날짜 상세 `공휴일 (성탄절) — 공휴일 가산 꺼짐 · 5인 이상 사업장 켜면 반영` 안내와 셀 공휴일 표시 유지.
  - 근무지 편집 `월급제 (정직원)`에 `공휴일 급여 방식 (빨간날)` 칩(`법정 기준 · 0.5배 가산` / `추가수당형 · 별도 1.5배`) 추가. 근무지 요약 줄에 `공휴일 법정 기준/별도 1.5배` 표시.
- **특근(휴무일 근무) 수당 (`specialWorkExtra`·`specialWorkFormula`)**: `특근`을 켜면 월급제는 `특근 시간 × 통상시급 × 1.5`(6h = 81,819원)를 `특근수당`으로 더하고, 그 시간은 기본 시간 창 분할에서 제외해 이중 계산을 막는다. 시급제 5인 이상은 0.5배 가산, 5인 미만은 표시만. 공휴일과 겹치면 법정 기준은 특근만, `extra_15`는 공휴일 1.5배+특근 1.5배를 각각 더한다. 날짜 상세·`BREAKDOWN`·`내 예상 급여명세서`·CSV·텍스트에 `특근수당`과 `휴일수당`을 따로 보여 주고 `gross`·`taxable`·`net`에 반영.
- **야간 가산 끄기**: 시급제 야간 가산도 `nightAllowance`를 따르고, 끄면 `nightExtra = 0`.

### 저장·검증
- `Workplace.holidayPayMode` JSON 저장·복원·내용 지문·`BackupValidator`(알 수 없는 값 보정 경고) 반영. 예전 백업·모르는 값은 `legal`.
- `tests/run-tests.sh`에 `SettingsGroups` 추가. JVM 단위 테스트 **2,212/2,212 통과**(특근·공휴일 4조합, 성탄절·설날·추석·대체공휴일, 토글 truth-table 12종, 접이식 설정 5묶음, compact 버튼 계약, 버전·6개 언어 README·절대 규칙).
- 릴리스 자산 `PayCal-0.2.7.apk` (**9,814,809 bytes**, SHA-256 `9e0b33c3146d9c3d1d5681d8da27e64eb245a1394d97d88b7411905faac79a02`)·`PayCal-0.2.7.apk.sha256` (GitHub Releases `Latest`).
- 매니페스트 `versionCode 27` / `versionName 0.2.7`, `AppUpdater.USER_AGENT` `PayCal/0.2.7`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.2.7.md`, 6개 언어 README v0.2.7 절.
- 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용. 실기기 미검증: 360dp 캡슐 버튼 간격, 접이식 설정 펼침·스크롤 위치, 날짜 상세 공휴일·특근 줄, [기본급·기준 수정] 창 렌더링.

## v0.2.6 — 2026-12-27

`versionCode 26`. v0.2.5는 건너뛰고 **다이얼로그 글자 사라짐 수정 · 달력 스와이프·연월 선택·헤더 정렬·요약 정리 · 정직원 기본 시간과 자동 연장 1.5배 · 정기/추가 휴무·유급/무급 휴가 · 내 예상 급여명세서·실제 입금액 비교**를 한 번에 담았습니다.
하단 탭은 4개 그대로, 권한은 2개 그대로이며 기존 데이터·계산·백업은 100% 하위 호환됩니다.

### 다이얼로그·달력 UI 수정
- **`CappedScrollView`·`FormDialogBox`·`DialogLayout`**: 측정 중 `lp.weight`·`lp.height`를 바꾸던 v0.2.3 방식을 없앴다. 스크롤 영역은 항상 (MATCH_PARENT, WRAP_CONTENT, weight 0)이고, `onMeasure`에서 스크롤 밖 높이를 먼저 재어 `max(72dp, min(화면 85% 상한, 창 높이) − chrome)`을 최대 높이로 정한다. 업데이트 팝업(`showGlassDialog`)도 `FormDialogBox`+`CappedScrollView`로 감싸 가로의 짧은 창에서 긴 릴리스 노트가 사라지지 않는다. 본문 `op_text_secondary`·제목 `op_text`·`setMinHeight(20dp)`.
- **달력 좌우 스와이프 (`CalendarSwipe`·`SwipeFrameLayout`)**: 왼쪽 밀기=다음 달, 오른쪽=이전 달. |dx|>|dy|×1.3, 48dp 이상 또는 빠른 플링(120dp/s)·터치 슬롭 초과일 때만. 탭·길게 누르기·세로 스크롤은 그대로 전달, 밀기 확정 시 자식에 `ACTION_CANCEL` 후 햅틱+이동.
- **연도·월 선택 (`MonthPicker`·`openMonthPicker`)**: 「2026년 12월 ▾」 48dp 단추 → 연도 ±10년·월 1~12 `NumberPicker` 2개 + `오늘`/`취소`/`이동`.
- **헤더 가운데 정렬**: `calendarTopBar()`를 `FrameLayout`으로, 제목 단추 `Gravity.CENTER`+좌우 같은 여백(96dp), 왼쪽 `<`, 오른쪽 `>` `오늘`, 요약 줄 양끝 `+`·테마.
- **요약 줄 (`CalendarSummary.line`)**: 빈 달 `1월 · 등록된 근무 없음`, 근무 달 `12월 예상 1,240,000원 · 근무 12일`, `singleLine`·말줄임. `예상0원` 붙여쓰기·끝 `~` 제거.

### 정직원(월급제) 기본 출퇴근 시간·자동 연장 1.5배
- **`RegularHours`**: `regularStartMin`/`regularEndMin`(−1=미설정) 기준으로 근무를 기본 시간 안(기본급 포함·추가 0원)과 밖(자동 연장 1.5배)으로 나눈다. 자정 넘김·휴게(기본 안에서 먼저 차감)·야간 겹침(22:00~06:00, `nightAllowance` 기본 켜짐 → +0.5배) 처리.
- **예시**: `baseSalary 1,900,000`·`16:00~22:00` → 통상시급 9,091원 · `14:00~22:00` 연장 2h=27,273원 · `16:00~24:00` 연장 2h+야간 2h=36,364원 · `14:00~23:30` 연장 3.5h=47,728원. 월 기본급은 근무 건수와 무관하게 고정.
- **근무지 편집**: 맨 위 전체 폭 `시급제 (알바)`/`월급제 (정직원)` 토글, 안내 한 줄, 정직원 칸 맨 위에 `월 기본급 (원)` → `기본 출퇴근 시간 (예: 16:00~22:00)` → `한 달 고정 휴무일 (회)` → `연간 유급휴가` 순서. 미리보기 `기본 6시간 · 범위 밖 근무 자동 연장 1.5배 · 통상시급 9,091원 (기본급 ÷ 209)`. 날짜 상세 `기본 6시간 · 연장 2시간 (+27,273원)`. 계산식 `연장 4.0h × 9,091원 × 1.5`.
- **달력 모드 칩**: 알바·정직원이 둘 다 있으면 `전체 / 알바 / 정직원` 칩으로 달력·요약을 모드별로 본다.

### 정기 휴무·추가 휴무·유급/무급 휴가
- **`LeaveEntry`·`LeaveBalance`·`PayData.leaves`**: 정기 휴무(`regular`), 추가 휴무(`extra`), 연차(`annual` 1일), 반차(`half` 0.5일), 경조사·병가(`other`, 유급 1일 차감 선택), 무급 휴가(`unpaid`).
- **날짜 상세 4탭**: `근무` | `정기 휴무` | `추가 휴무` | `유급 휴가`. 정기 휴무 `X/월 N일 (남음 M일)`·`1일 초과` 경고, 추가 휴무 사유 프리셋(대체휴무·회사휴무·개인사정), 유급 휴가 `잔여 연차 Z일`(연 15일 − 연차 1.0 − 반차 0.5 …) 표시. 기록마다 `[수정]`·`[삭제]`.
- **달력 칸 태그**: `휴무`·`추가휴무`·`연차`·`반차`·`유급`·`무급`, 휴무일 출근은 `특근`(특, 자동 specialWork).
- **급여·통계 `휴무 · 유급휴가 현황` 카드**: 근무지별 사용/남음·추가 휴무·유급휴가 잔여, `[기준 수정]`, 이번 달 기록 `[수정]`/`[삭제]`, `[+ 휴무·휴가 추가]`.

### 내 예상 급여명세서·실제 입금액 비교
- **`Payslip`·`Payslip.ActualDeposit`·`PayData.deposits`**: 급여·통계 탭 `PAYSLIP` 카드 — 지급 내역(기본급·고정수당·비과세 식대·연장수당 1.5배·야간수당 0.5배·특근수당·주휴·식대·유급휴가·추가 지급), 공제 내역(세금·4대보험·결근 차감·추가 차감), `예상 실수령액 (총지급 − 총공제)`. `명세서 텍스트 복사`·`명세서 공유`.
- `실제 입금액 비교`: 입력 즉시 `일치 (0원)` / `덜 들어옴 (-XX,XXX원)` / `더 들어옴 (+XX,XXX원)`, `입금액 저장`으로 월별 저장(백업·지문 포함).

### 저장·백업·문서
- `PayStore` encode/decode: `regularStartMin`·`regularEndMin`·`nightAllowance`·`annualPaidLeaveDays`(소수 0.5 단위) · `leaves` · `deposits` 배열. 구버전 백업 하위 호환. `BackupValidator` 보정 카운트·`휴무·휴가 N건` 요약. `backupSignature` 자동 반영.
- 매니페스트 `versionCode 26` / `versionName 0.2.6`, `AppUpdater.USER_AGENT` `PayCal/0.2.6`, `AppFacts.FEATURE_SUMMARY`, `docs/releases/v0.2.6.md`, `docs/SOURCES.md` 23절, 6개 언어 README v0.2.6 절.
- `tests/run-tests.sh`에 `CalendarSwipe`·`MonthPicker`·`CalendarSummary`·`DialogLayout`·`RegularHours`·`LeaveEntry`·`LeaveBalance`·`Payslip` 추가.

### 검증
- JVM 단위 테스트 **2,167/2,167 통과** (`sh tests/run-tests.sh`).
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성). `zipalign -c 4`·`apksigner verify` OK, versionCode 26 / versionName 0.2.6 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.2.6.apk` (**9,810,713 bytes**, SHA-256 `5d7ae1871d82b07556b1e522236e6fe5236115138106e1bc805bf92e44cb230d`)·`PayCal-0.2.6.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 태블릿 가로 업데이트 팝업 글자 표시, 달력 스와이프 손맛, 연·월 피커, 360dp 헤더·요약·태그, 정직원 기본 시간 시간 피커 연동, 날짜 상세 4탭, 급여명세서 카드 렌더링은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.4 — 2026-12-26

`versionCode 24`. **시급제(알바) / 월급제(정규직) 모드 분리**와 국내 급여·근무 관리 앱 10종(하우머치·TICA·기그·시프티·카피오·스텝노트·위스토어·도토·PayTools·월급계산기끝판왕) 벤치마크 기능을 더했습니다.
기존 시급제·월급제 데이터·계산·백업은 그대로이며 권한은 2개 그대로입니다.

### 모드 분리
- **`Workplace.payType` (`HOURLY` / `SALARY`)**: 근무지 편집 맨 위 선택 칩 `시급제 (알바)` / `월급제 (정규직)`. 고른 모드의 입력칸만 표시한다(시급제: 시급·최저시급 안내·주휴수당·식대·수당 / 월급제: 월 기본급·한 달 고정 휴무일·월 고정 수당·월 비과세 식대·통상시급 자동 또는 직접). 구버전 백업은 `payType`이 없으면 `baseSalary > 0`이면 `SALARY`, 아니면 `HOURLY`.
- **월 고정 수당·월 비과세 식대 (`fixedAllowance`·`fixedMealNonTax`)**: 월 고정 과세 수당(통상임금 포함, 통상시급 = `(기본급+고정수당) ÷ 209`), 월 고정 식대(월 200,000원까지 비과세·초과분 과세 자동 안내). `PayStore`·`BackupValidator`·`backupSignature` 반영, 기본 0 하위 호환.
- **당월 추가 지급·차감 (`PayAdjustment`)**: 상여금·인센티브·교통비·가불·기타 차감 프리셋 + 직접 입력(항목명·금액·지급/차감·과세/비과세·귀속 월 `yyyy-MM`·근무지 공통/특정). 급여·통계 탭 `ADJUSTMENTS` 카드에서 1탭 추가·수정·삭제, 항목별 상세에 한 줄씩 표시. 과세 지급은 공제 대상 포함, 비과세 제외, 차감은 공제 뒤 실수령에서 차감.
- **연차·반차·무급휴가·특근 (`Shift.leaveType`·`specialWork`)**: 연차(유급 8h)·반차(유급 4h)·무급휴가 상태와 특근 표시. 시급제는 연차·반차 유급 시간 × 시급, 월급제는 기본급 포함, 무급휴가는 급여·결근 차감 없음. 월급제 고정 휴무 대비 `고정 휴무 N일 · 특근 M일` 한 줄 배지.
- **항목별 계산식 한 줄 (`PayFormula`)**: `연장 2.0h × 11,962원 × 0.5`처럼 항목별 상세·CSV·텍스트 내보내기에 계산 방법을 표시.
- **연봉·퇴직금 간편 계산 (`PayEstimate`)**: 급여·통계 탭 접을 수 있는 카드 — 월급 × 12 연봉, `1일 평균임금 × 30일 × 재직일수 ÷ 365` 예상 퇴직금(참고용 고지·1년 미만 안내).
- **문서**: `docs/BENCHMARK.md` 신규, `docs/releases/v0.2.4.md`, `docs/SOURCES.md` 22절, 6개 언어 README v0.2.4 절, `AppFacts.FEATURE_SUMMARY`.

### 변경
- 매니페스트 `versionCode 24` / `versionName 0.2.4`, `AppUpdater.USER_AGENT` `PayCal/0.2.4`.
- `tests/run-tests.sh`에 `PayAdjustment`·`PayFormula`·`PayEstimate` 추가.

### 검증
- JVM 단위 테스트 전체 통과 (`sh tests/run-tests.sh`) — v0.2.4 신규 검사: `payType`·`fixedAllowance`·`fixedMealNonTax` 왕복·클램프·200,000원 비과세, `PayAdjustment` 계산·범위·백업, 연차·반차·무급휴가·특근, 계산식, 연봉·퇴직금, 모드 분리 UI 계약, 버전·문서·6개 언어 README·절대 규칙.
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성).
- `zipalign -c 4`·`apksigner verify` OK(v1 false / v2 false / v3 true), versionCode 24 / versionName 0.2.4 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.2.4.apk` (**9,786,137 bytes**, SHA-256 `cc73006c5fdadefbff7a49574d29e97e032cdfc6df796c15fa10c9e0e96415e6`)·`PayCal-0.2.4.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 모드 칩 전환 시 입력칸 표시, 근무 상태 칩·특근 토글·달력 칩, 추가 지급·차감 편집 창, 연봉·퇴직금 접기 카드의 실제 렌더링은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.3 — 2026-12-26

`versionCode 23`. 실기기 피드백으로 **폼 하단 버튼 고정**·**커스텀 달력**·**숫자 전용 24시간 피커**를 고치고, **정규직(월급제)** 지원을 더했습니다.
시급제 데이터·계산·백업은 100% 그대로이며 권한은 2개 그대로입니다.

### 실기기 피드백 수정
- **폼 다이얼로그 버튼 고정 (`MainActivity.FormDialogBox`·`showFormDialog`)**: `ScrollView`를 `new LinearLayout.LayoutParams(-1, 0, 1f)`(weight=1)로 바꾸고,
  커스텀 `FormDialogBox extends LinearLayout`이 화면 높이의 85%(`NarrowLayout.DIALOG_MAX_HEIGHT_PERCENT = 85`·`dialogMaxHeightPx`)를 상한으로
  `AT_MOST` 측정합니다. 내용이 짧으면 스크롤 영역을 weight 0·`WRAP_CONTENT`로 다시 재 상자도 내용만큼만 커집니다.
  근무지 추가/수정·근무 추가/수정·템플릿 편집 등 모든 폼에서 하단 `취소` / `추가` / `수정 저장` 버튼이 항상 화면 안에 남습니다.
- **커스텀 월간 달력 (`openDatePicker`·`pickerShell`)**: `DatePickerDialog`·`TimePickerDialog`·`AppTheme.Picker`를 걷어내고(styles.xml 플랫폼 피커 스타일 삭제),
  앱이 직접 그린 불투명 달력으로 교체 — `<`/`>` 달 이동, `2026년 12월` 제목, `일~토` 요일 행, `CalendarGrid.build` 날짜 격자(오늘·선택·공휴일 표시),
  `오늘` 버튼, 하단 고정 `취소`/`확인`. 저장 형식은 기존 ISO(`yyyy-MM-dd`) 그대로.
- **숫자 전용 24시간 시간 피커 (`openTimePicker`·`timeNumberPicker`)**: `NumberPicker` 2개(시 00~23·분 00~59, `:` 구분자, `%02d` 포맷터, 순환 스크롤,
  `FOCUS_AFTER_DESCENDANTS` 키보드 직접 입력)와 분 빠른 칩 `00`/`15`/`30`/`45`, 하단 고정 `취소`/`확인`. `HH:MM` 저장·검증·`pickerDialog`/`dismissPicker` 생명주기 유지.

### 정규직(월급제) 지원
- **데이터 (`Workplace.baseSalary`·`Workplace.monthlyOffDays`·`PayStore`)**: 월 기본급(원/월, 기본 `0`)과 한 달 고정 휴무일(0~31, 기본 `0`).
  `encode`/`decode`에 `"baseSalary"`·`"monthlyOffDays"` 추가, 예전 백업은 0으로 읽음, `MAX_BASE_SALARY = 1,000,000,000원`·`MAX_MONTHLY_OFF_DAYS = 31` 클램프,
  `BackupValidator` 범위 경고 추가. `backupSignature`에 자동 반영.
- **폼 (`openWorkplaceEditor`)**: `월 기본급 (원/월, 정규직·선택)`·`한 달 고정 휴무일 (회, 선택)` 입력칸과 안내 캡션. 월급제면 시급이 비어도 저장 가능
  (시급이 없으면 가산수당 환산은 `PayRules.salaryHourlyRate(baseSalary)` = 월 기본급 ÷ 209시간, 반올림).
- **계산 (`PayCalculator`)**: `baseSalary > 0`이면 세전 = 월 기본급 + (5인 이상 연장/야간/휴일 가산수당) + 식대 - 결근 차감(주휴수당은 기본급에 포함으로 0),
  공제는 식대(비과세)를 뺀 과세 대상에 동일 요율. `baseSalary == 0` 시급제 계산식은 불변. `Result.salaryBasePay`·`WorkplaceTotal.salaryMode/baseSalary/monthlyOffDays` 추가.
- **표시·점검**: 근무지 목록·급여 요약·달력 한 줄 요약·근무지별 집계·항목별 상세에 `월급제 · 기본급 N원 · 월 고정 휴무 N일`(`PayRules.salaryLabel`·`salarySummary`, `Workplace.salaryBadge`).
  `WeeklyAudit.STATUS_SALARY`(`월급제 · 기본급에 주휴 포함`)로 월급제 행을 주휴 누수·기회 계산에서 제외.

### 변경
- 매니페스트 `versionCode 23` / `versionName 0.2.3`, `AppUpdater.USER_AGENT` `PayCal/0.2.3`, `AppFacts.FEATURE_SUMMARY`에 정규직 월급제.
- `docs/releases/v0.2.3.md`·`docs/SOURCES.md`(21절)·6개 언어 README(v0.2.3 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 전체 통과 (`sh tests/run-tests.sh`) — v0.2.3 신규 검사: `FormDialogBox` weight=1·85% 상한, 플랫폼 피커 0건, `NumberPicker` 포맷터·순환·키보드 입력,
  커스텀 달력 격자·달 이동·`오늘`, `baseSalary`·`monthlyOffDays` 왕복·구버전 기본값·클램프, 월급제 계산·공제·주휴 0, 시급제 하위 호환,
  `backupSignature` 변경 감지, `BackupValidator` 경고, `PayRules` 라벨·요약, `WeeklyAudit.STATUS_SALARY`, MainActivity 연결, 절대 규칙·6개 언어 README.
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성).
- `zipalign -c 4`·`apksigner verify` OK(v1 false / v2 false / v3 true), versionCode 23 / versionName 0.2.3 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.2.3.apk` (**9,765,657 bytes**, SHA-256 `6905ba60fbf96ebb4ef20c200b5f39fcb002a3084d2b3259eb9380f712058a33`)·`PayCal-0.2.3.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 640dp 세로폰·가로 회전·태블릿에서 폼 하단 버튼이 모두 보이는지, ColorOS에서 커스텀 달력·`NumberPicker` 휠/키보드 입력,
  월급제 근무지의 달력 요약 줄바꿈은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.2 — 2026-12-26

`versionCode 22`. `v0.2.1` 다음 심층 감사·안정화 릴리스입니다. 직전 감사에서 남긴 **잔여 TOCTOU 두 곳**
(`AppUpdater.apkFileIntact`·`ScanProvider.openFile`)을 `NOFOLLOW_LINKS`/`O_NOFOLLOW` 단일 열기 + `isRegularNoFollow`/`fstat S_ISREG` + 위치 지정 읽기로 마감했고,
업데이트 HTML 스캐너에 **HTML5 숫자 문자 참조**(`&#0;`·서로게이트·`&#x110000;` 이상 → `U+FFFD`, C1 → windows-1252)와
**ASCII 전용 대소문자 비교**(터키어 `ı`/`İ`·Kelvin `K` 우회 차단)를 넣었습니다. 실용 개선으로 **SHA-256 백업 내용 지문**
(`backupSignature`)을 더해 건수가 같아도 내용이 바뀌면 `이후 변경됨 — 다시 백업하세요`를 감지합니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **`AppUpdater.apkFileIntact` TOCTOU (`FileChannel` + `NOFOLLOW_LINKS` + 위치 지정 읽기)**: `isSymlink`/`isFile` 확인 뒤 `RandomAccessFile`로 경로를 다시 열던 틈을 없앴습니다.
  `isRegularNoFollow(file)`로 일반 파일인지 본 뒤 `FileChannel.open(file.toPath(), StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)`로 한 번만 열고,
  연 직후 다시 `isRegularNoFollow(file)` 확인·크기는 `ch.size()`, 머리 4바이트·EOCD 꼬리 창은 같은 채널에서 `ch.read(buf, position + total)` 위치 지정 읽기입니다.
  정상 ZIP true · 심링크·폴더 false · FIFO는 열지 않고 지연 없이 false.
- **`ScanProvider.openFile` TOCTOU**: `ParcelFileDescriptor.open(f, flags)`(경로 재열기) 대신 `Os.open(f.getPath(), flags, write ? 0600 : 0)` —
  읽기 `O_RDONLY | O_NOFOLLOW | O_CLOEXEC`, 쓰기 `O_WRONLY | O_CREAT | O_TRUNC | O_NOFOLLOW | O_CLOEXEC` — 후 `Os.fstat(fd).st_mode`의 `OsConstants.S_ISREG` 확인,
  `ParcelFileDescriptor.dup(fd)` 반환, `Os.close(fd)`.
- **`AppUpdater.decodeNumericCharRefs` HTML5 숫자 문자 참조**: `rel` 속성 값의 `&#…;`·`&#x…;`를 HTML5 규칙으로 해석합니다 — `canon&#105;cal`·`&#x63;anonical`도 canonical.
  `&#0;`·서로게이트(`&#xD800;`–`&#xDFFF;`)·`&#x110000;` 이상(자릿수가 아무리 길어도)은 `U+FFFD`, C1(`0x80`–`0x9F`)은 windows-1252(`&#x80;`→€, `&#x85;`→…, `&#x9F;`→Ÿ,
  표에 없는 0x81·0x8D·0x8F·0x90·0x9D는 그대로). 공백이 되는 참조는 `&#9;`·`&#10;`·`&#12;`·`&#13;`·`&#32;`뿐이며 세미콜론 없이 뒤가 ASCII 영숫자/`=`면 해석하지 않습니다.
  문자열·스트림 두 경로(1~64바이트 청크)가 24종 페이지에서 같은 답을 냅니다.
- **`AppUpdater.asciiEqualsIgnoreCase` ASCII 전용 대소문자**: `toLowerCase(Locale.ROOT)`·`String.equalsIgnoreCase`는 터키어 `ı`(U+0131)·`İ`(U+0130)·Kelvin `K`(U+212A)를 ASCII와 접습니다.
  `rel` 이름·`canonical` 토큰·hex 비교를 ASCII A–Z만 접도록 바꿨고 AppUpdater에서 `String.equalsIgnoreCase`를 없앴습니다(`rel="canonıcal"` 등 거부).

### 실용 개선
- **SHA-256 백업 내용 지문 (`PayStore.backupSignature`·`BackupStamp` 5칸·`changeHint`)**: 백업 스탬프를 `atMs|workplaces|shifts|templates|signature`(소문자 64자 hex)로 저장합니다.
  지문은 `exportedAt`만 고정한 `encode` 문자열의 SHA-256이라 백업 시각과 무관하고 메모·시급·시간·이름 등 내용이 바뀌면 달라집니다.
  건수가 같아도 지문이 다르면 `이후 변경됨 — 다시 백업하세요 · 기록 수는 같지만 내용이 달라졌습니다.`, 지문까지 같으면
  `지금과 같음 · 백업한 뒤 기록 수와 내용이 그대로입니다.`(예전 4칸 스탬프·지문 없음/형식 오류는 건수 비교로 폴백).
- **복원 요약 지문 (`RestoreDelta`)**: 복원 전·뒤와 마지막 JSON 백업의 지문을 견줘 건수가 같아도 `기록 수는 같지만 내용이 달라졌습니다.` /
  `없음 — … 내용이 같습니다.`로 알립니다. 안내창 안쪽 272dp(360dp)에서 가장 긴 토큰도 들어가고 공백에서 줄바꿈(싱글라인·말줄임 없음, 줄간격 1.18),
  본문 `op_text_secondary`·힌트 `op_warning` 대비 라이트·다크 모두 ≥ 4.5:1.

### 변경
- 매니페스트 `versionCode 22` / `versionName 0.2.2`, `AppUpdater.USER_AGENT` `PayCal/0.2.2`.
- `docs/releases/v0.2.2.md`·`docs/SOURCES.md`(20절)·6개 언어 README(v0.2.2 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **2,025/2,025 통과** (`sh tests/run-tests.sh`, v0.2.1 1,999 + v0.2.2 신규 26개 검사):
  `apkFileIntact` 소스 계약·동작(ZIP·심링크·폴더·FIFO), `ScanProvider.openFile` `Os.open`·`O_NOFOLLOW`·`fstat`·`S_ISREG`·`dup`,
  `decodeNumericCharRefs`(`&#0;`·서로게이트·범위 초과·windows-1252 C1·ASCII 공백·세미콜론 규칙), `asciiEqualsIgnoreCase`(ı/İ/K),
  HTML 숫자 참조 24종 × 두 경로 청크, `backupSignature`(결정성·내용 변화·cleanText), 5칸 `BackupStamp` encode/parse/경계, `changeHint`, MainActivity 연결,
  `RestoreDelta` 지문·360dp 토큰 폭·안내창 줄바꿈·대비, 절대 규칙·6개 언어 README.
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256 `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`(v0.2.1과 동일).
- `zipalign -c 4`·`apksigner verify` OK(v1 false / v2 false / v3 true), versionCode 22 / versionName 0.2.2 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.2.2.apk`(**9,761,561 bytes**, SHA-256 `c0ca0fc60450aec10842d45d5cb3c75e66a77f3dd8568e11c5ae34b462ca63f9`)·`PayCal-0.2.2.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: `FileChannel.open(…, NOFOLLOW_LINKS)`·`Os.open(O_NOFOLLOW)`·`Os.fstat`·`ParcelFileDescriptor.dup` 경로의 업데이트 설치·카메라 촬영 화면,
  복원 완료 다이얼로그의 새 지문 문단 줄바꿈·360dp 다크 대비 체감은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.1 — 2026-12-26

`versionCode 21`. `v0.2.0` 다음 심층 감사·안정화 릴리스입니다. 업데이트 HTML 스캐너의 canonical 요소 길이 예산을
**글자(코드 포인트) 4096**으로 고쳐 한글 제목이 든 canonical 링크를 놓치던 불일치를 없앴고, 백업·문서 분석 스탬프의
시각 상한 **`MAX_AT_MS`**, **C1 제어 문자(U+0080–U+009F)** 이스케이프·정리, 업데이트 APK 제공자의 **`O_NOFOLLOW`+`fstat` `S_ISREG`**
TOCTOU 방어, `onResume` 날짜 변경 재렌더를 넣었습니다. 실용 개선으로 **JSON 백업 복원 완료 요약**(`RestoreDelta`)을 더했습니다.
권한은 2개 그대로입니다.

### 심층 감사 수정
- **`AppUpdater` canonical 요소 예산을 글자(코드 포인트)로 (`CANONICAL_WINDOW`·`windowStartCodePoints`·`countCodePoints`)**: 문자열 경로는 400글자,
  스트림 경로(`readHtmlTag`)는 같은 창을 400바이트로 세어, `<link title="한글…130자" rel="canonical" href="…">`처럼 마커 앞에 한글 제목이 있으면
  스트림 경로만 400바이트에서 요소를 잘라 canonical 링크를 놓치고 앞의 옛 링크로 떨어졌습니다(한글 1400자=4200바이트는 두 경로 모두 놓침).
  이제 두 경로 모두 글자로 세고 예산을 4096글자로 넓혔습니다 — 스트림 경로는 UTF-8 연속 바이트(`10xxxxxx`)를 새 글자로 세지 않습니다.
  한글 제목 1400자 태그를 `tagFromHtml`·`readHtmlTag` 1~4096바이트 모든 청크에서 `v0.2.1`로 고정, 4200자는 버려 첫 링크로 떨어짐.
  경계 3900~4300자 401종 전수에서 두 경로 결과 일치·창 끝 조각 태그(`v0.2.`) 없음(`firstTagInCutElement`). `RING_SIZE = 65536`,
  2MB 마커 밀집·적대적 페이지 선형 시간(<2초/<5초) 유지.
- **`relHasCanonical` 재확인**: 수직 탭(U+000B)은 HTML5 ASCII 공백이 아니라 토큰 구분자가 아님(`rel="canonical\u000balternate"` 거부, 문자열·스트림 경로 같음).
  탭·FF 인정, NBSP·U+2028·U+3000·U+0085·U+009B 거부.
- **`UpdateProvider.openFile` TOCTOU 방어**: `ParcelFileDescriptor.open(f, …)` 대신 `Os.open(path, O_RDONLY | O_NOFOLLOW | O_CLOEXEC)`으로 한 번에 열고
  `Os.fstat(fd).st_mode`의 `S_ISREG` 확인 뒤에만 `ParcelFileDescriptor.dup(fd)`로 넘깁니다(fd는 `Os.close`).
- **`storeVerifiedApk` 하드 링크 `.part` 방어**: 남아 있던 일반 `.part`를 먼저 지우고 새 파일로 만들며, 연 직후에도 링크·비일반 파일이면
  쓰지 않고 거절합니다(`isRegularNoFollow`). 예전에는 하드 링크된 `.part`를 `O_TRUNC`로 열어 다른 파일 내용까지 잘렸습니다.
- **`BackupStamp`·`ScanStamp` 시각 상한 `MAX_AT_MS`**: `253402250399999`(UTC+14:00에서도 9999-12-31 23:59) — `parse`는 이보다 큰 시각·16~18자리 시각을
  깨진 값으로 거부하고, `encode`·`label`은 0~`MAX_AT_MS`로 보정합니다. UTC·KST(`9999-12-31 18:59`)·UTC+14(`9999-12-31 23:59`)·UTC−12·뉴욕 모두 16자 날짜.
- **C1 제어 문자(`U+0080`–`U+009F`, `U+0085` NEL·`U+009B` CSI)**: `Json.quote`가 C1도 `\uXXXX`로 이스케이프하고(`parse`는 원문 C1도 읽음),
  `PayStore.cleanText`·`unsafeCharCount`가 `Character.isISOControl`으로 C1을 제거·집계합니다. 스탬프 저장값 필드의 C1은 거부합니다.
- **`onResume` 재렌더 일관성 (`MainActivity.lastRenderedDay`)**: `render()`가 마지막으로 그린 날짜를 기록하고, `onResume`은 오늘과 다르면(자정) 다시 그립니다.
  같은 날에는 스캔 탭 클립보드 배너 갱신 때만 다시 그립니다.

### 실용 개선
- **JSON 백업 복원 완료 요약 (`RestoreDelta`, 설정 `백업 · 복원`)**: 복원 결과 카드에 `복원 전 이 기기: 근무지 1개 · 근무 5건 · 템플릿 2개`와
  `달라진 점: 근무지 1 → 2개 (+1개) · 근무 5 → 38건 (+33건) · 템플릿 2 → 3개 (+1개)`, 그리고 마지막 JSON 백업(`BackupStamp`)이 있으면
  `마지막 JSON 백업: … · 근무지 2개 · 근무 35건 · 템플릿 3개` / `이번에 복원한 백업과의 차이: 근무 35 → 38건 (+3건)`을 덧붙입니다.
  기록 수가 같으면 `없음 — … 기록 수와 같습니다.`, 백업 기록이 없으면 그 문단은 생략합니다.

### 변경
- 매니페스트 `versionCode 21` / `versionName 0.2.1`, `AppUpdater.USER_AGENT` `PayCal/0.2.1`.
- `docs/releases/v0.2.1.md`·`docs/SOURCES.md`(19절)·6개 언어 README(v0.2.1 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,999/1,999 통과** (`sh tests/run-tests.sh`, v0.2.0 1,955 + v0.2.1 신규 44개 검사):
  한글 제목 1400·4200·100·130·133자, 경계 4033·4090자·401종 전수, 잘못된 UTF-8, `rel` 토큰·U+000B·NBSP·U+2028·U+3000·U+0085·U+009B,
  `UpdateProvider.openFile` 계약, 하드 링크 `.part`·`storeVerifiedApk`, `MAX_AT_MS` 5개 시간대·보정·거부, C1(`cleanText`·`unsafeCharCount`·`Json`·`BackupValidator`·스탬프),
  `onResume` `lastRenderedDay`, `RestoreDelta` 문장·`summaryBlock`·`applyRestoredBackup` 연결, 대비·360dp 계약·절대 규칙, 버전·문서·6개 언어 README.
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256 `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`(v0.2.0과 동일).
- `zipalign -c 4`·`apksigner verify` OK(v1 false / v2 false / v3 true), versionCode 21 / versionName 0.2.1 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.2.1.apk`(**9,757,465 bytes**, SHA-256 `6552581f7ca8562920f47e1730335a86c1645f8b4f93fb7927569a7a6dcd5e60`)·`PayCal-0.2.1.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: `Os.open(O_NOFOLLOW)`·`Os.fstat`·`ParcelFileDescriptor.dup` 업데이트 설치 화면, `onResume` 자정 복귀 재렌더, 복원 완료 다이얼로그의 달라진 점 문단 줄바꿈·360dp 다크 대비 체감은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.2.0 — 2026-12-26

`versionCode 20`. `v0.1.9` 다음 마이너 도약입니다. 마이너 정돈 감사로 업데이트 스캐너의 **스트림 HTML 스킵이 태그 안 따옴표 속성 값의
`<!--`·`<![CDATA[`를 주석/CDATA로 오인해 canonical 링크를 삼키던 불일치**를 고치고, `ABOUT` 앱 정보 카드를
**현재 버전 줄·기능 요약**으로 정돈했으며, 달력 요약에 **근무일수**를 더해 **최대 두 줄**로 읽기 좋게 했습니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **스트림 HTML 스킵 — 태그 안 따옴표 속성 값의 주석/CDATA 오인 (`AppUpdater.htmlSkip`·`readHtmlTag`)**:
  예전에는 태그 안인지 따옴표 속성 값 안인지 보지 않아 `<a title="<!--">x</a><link rel="canonical" href="…v0.2.0">` 같은 정상 HTML에서
  `title` 값 안의 `<!--`가 스트림 경로만 주석을 열어 뒤의 canonical 링크를 문서 끝까지 삼켰습니다(앞의 옛 릴리스 링크로 떨어짐).
  `htmlState`에 `tagQuote` 칸을 더해(길이 6) `<` 뒤 첫 글자부터 태그 안(`sub = 5`)으로 보고, 문자열 경로와 같은 `attrStep`으로
  따옴표를 `=` 뒤에서만 열고 따옴표 밖 `>`에서 태그를 닫습니다. 빈 선언 `<!>`는 제 `>`에서 닫히고, bogus 선언 안의 `<`는
  선언을 다시 시작하지 않습니다(HTML5 bogus comment). 12종 페이지 × `tagFromHtml`·`readHtmlTag` 1~40·64바이트 청크로 고정했습니다.
- **AppUpdater 전수 회귀**: `rel` 토큰 목록(`relHasCanonical`)·비ASCII U+FFFD(`canonicalTagOf`)·`attrStep` 따옴표 짝·
  `readHtmlTag` 0바이트 64/65·`.part` 6시간 경계(`cleanupStaleApks`)·링크된 `updates` 디렉터리 0개 삭제·`storeVerifiedApk`의
  `unsafe cache dir` 거부를 다시 고정했습니다.
- **코어 경계 (`PayStore`·`BackupStamp`·`ScanStamp`·`DocumentParser`·`OcrMessages`)**: `cleanText`/`unsafeCharCount`의
  NUL·U+2028·짝 없는 서로게이트·U+FFFE/FFFF 처리, 스탬프 16/17자리 시각·상한 9,999,999·`ScanStamp` 항목 1~99·int 오버플로우·
  전각/아랍어 숫자 거부, 월급 209시간 역산(2,500,000 → 11,960원)·중간 BOM 제거·`truncate` 서로게이트 경계, `OcrMessages` 공통 문구를 재확인했습니다.
- **360dp·태블릿 배지/스탬프 정합성**: 주의 힌트·캡션·요약 배지 3색조 6쌍의 라이트·다크 대비 ≥ 4.5:1,
  요약 배지·ABOUT 배지 줄바꿈, `BackupStamp` 힌트·`ScanStamp` 캡션 `Views.caption`, 카드 내용폭 288dp(360dp)·704dp(800dp), 다이얼로그 272dp 계약.

### 정돈
- **ABOUT 앱 정보 카드 (`AppFacts.versionLine`·`featureSummary`)**: 설명 줄을 `현재 버전 v0.2.0 · 권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES`로
  바꾸고 기능 요약 캡션 `4탭(캘린더 · 급여·통계 · 스캔 · 설정) · 주휴수당·가산·공제 · 사진 OCR · JSON 백업 · GitHub 업데이트`를 더했습니다.
  버전을 못 읽으면 `버전 정보 없음`만 보여 줍니다. 기존 배지·권한 용도·저장 기록 줄은 그대로입니다.

### 실용 개선
- **달력 요약에 근무일수 + 최대 두 줄 (`MainActivity.monthSummaryLine`)**: `12월 예상 1,234,567원 · 근무 12일 · 96시간 30분 · 급여일 D-3 · 지난달 대비 +50,000원`처럼
  `workedDays`·`hoursLabel`을 앞에 두고, `setSingleLine(false)`·`setMaxLines(2)`·`setEllipsize(END)`·줄간격 1.15로
  360dp에서도 급여일 D-day·지난달 대비가 잘리지 않게 했습니다(한 줄에 들어가면 한 줄 그대로, 접근성 설명은 전체 문장).
  `NarrowLayout.CALENDAR_SUMMARY_DP = 40`으로 `CALENDAR_CHROME_DP` 224(48+48+40+2+86) — 360×640 주 행 6주 62.3dp·5주 75.0dp, 칸 예산은 그대로.

### 변경
- 매니페스트 `versionCode 20` / `versionName 0.2.0`, `AppUpdater.USER_AGENT` `PayCal/0.2.0`.
- `docs/releases/v0.2.0.md`·`docs/SOURCES.md`(18절)·6개 언어 README(v0.2.0 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,955/1,955 통과** (`sh tests/run-tests.sh`, v0.1.9 1,929 + v0.2.0 신규 26개 검사):
  따옴표 속성 값 주석/CDATA 12종 페이지 × 1~40·64청크, 빈 `<!>`·bogus 선언, `rel` 토큰·NBSP·`attrStep` 회귀, 0바이트 64/65, `.part` 6시간·심링크,
  코어 5종 경계, `AppFacts.versionLine`·`featureSummary`·ABOUT 연결, 달력 요약 근무일수·두 줄·`CALENDAR_SUMMARY_DP`·주 행 높이·칸 예산,
  대비 6쌍, 360dp/태블릿 계약, 버전·권한 2개·문서.
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256 `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`(v0.1.9과 동일).
- `zipalign -c 4`·`apksigner verify` OK(v1 false / v2 false / v3 true), versionCode 20 / versionName 0.2.0 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.2.0.apk`(**9,757,465 bytes**, SHA-256 `71ad7618ff675ba42d972a18a2fb84d1b4ad475b453830292dc5c22def099b2f`)·`PayCal-0.2.0.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 360dp 달력 요약 두 줄·ABOUT 기능 요약 줄바꿈·다크 대비 체감, 실제 GitHub 릴리스 페이지의 따옴표 속성 값 `<!--` 표기는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.9 — 2026-12-26

`versionCode 19`. `v0.1.x` 마감 품질 감사로 백업 스탬프·업데이트 HTML 스캐너·업데이트 폴더 방어를 다시 점검해
**HTML `rel` 토큰 목록**과 **스트림 스캐너의 비ASCII 바이트 처리 불일치**를 고치고, **링크된 `updates` 디렉터리 방어**를 보강했으며,
**백업 이후 변경 감지 힌트**(`BackupStamp.changeHint`)를 새로 넣었습니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **HTML `rel` 토큰 목록 (`AppUpdater.relHasCanonical`)**: HTML5처럼 `rel`을 ASCII 공백으로 나눈 토큰 목록으로 읽어 한 토큰이 정확히 `canonical`이면 인정합니다
  (`rel="canonical alternate"`·`rel="alternate canonical"`·탭/줄바꿈 구분 인정, `canonicalize`·`canonicalx`·`xcanonical`·`data-rel` 거부, U+00A0은 토큰 구분자 아님).
- **스트림 스캐너 비ASCII 바이트 처리 (`AppUpdater.canonicalTagOf`)**: 바이트 스캐너가 요소 문자열의 비ASCII 바이트를 ASCII 공백으로 바꿔
  `rel="canonical\u00a0alternate"`가 스트림 경로에서만 canonical로 읽히던 불일치를 U+FFFD 대체 문자로 고쳤습니다(문자 경로 `isCanonicalElement`와 같은 판정).
- **태그 안 `<`·닫힌 값 뒤 붙은 특성 재확인**: `rel="canonical"href="…"`·`href="…"rel="canonical"`·홑따옴표 변형·`rel="canonical"<href=…`·`<a <link rel="canonical" …>`·
  `<a x=<y rel="canonical" …>`·`title="<a>"`·`<a title="<">` 19종 페이지를 `tagFromHtml`·`readHtmlTag` 1~40·64바이트 모든 청크 경계에서 같은 결과로 고정했습니다.
- **링크된 `updates` 디렉터리 방어 (`AppUpdater.cleanupStaleApks`)**: 디렉터리 자체가 심볼릭 링크면 링크를 따라가지 않고 0을 돌려주도록 했습니다
  (예전에는 링크 너머 대상 폴더의 `PayCal-*` 파일을 지울 수 있었습니다). `storeVerifiedApk`의 `unsafe cache dir` 거부·`UpdateProvider`의 링크 거부 유지.
- **고아 `.part` 6시간 경계·0바이트 스트림 64회 경계 재확인**: 정확히 6시간 보존·6h+1ms 삭제·`keep` APK 보존,
  `readHtmlTag`는 일시적 0바이트 64번 뒤 정상 바이트를 읽고 65번째 0에서 `IOException`(잘린 태그 반환 없음).
- **`BackupStamp`·`ScanStamp` 경계 재확인**: 시각 16자리 유효·17자리 거부, 건수 0~9,999,999(`MAX_COUNT`)·int 오버플로우 거부,
  전각/아랍어 숫자·빈 칸·공백·구분자 과다·시각 0 이하 거부, `ScanStamp` 성공 항목 1~99·실패 0 고정.
- **코어 회귀 표본·4탭 레이아웃 계약**: `PayStore`·`DocumentParser`·`ShiftSearch`·`RecentMonths`·`WeeklyAudit` 회귀 표본과
  4탭(`TABS`)·`configChanges`·360dp 달력 칸 ≥ 44dp·800dp > 2배·카드 내용폭 288dp·태블릿 달력 최대 720dp 가운데·다이얼로그 폭 328dp(360dp) 계약을 재확인했습니다.

### 실용 개선
- **백업 이후 변경 감지 힌트 (`BackupStamp.changeHint`, 설정 `내보내기 · 백업` 카드)**: 마지막 JSON 백업 줄 아래에
  `지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.` 또는 `이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건`(바뀐 항목만, 근무지·근무·템플릿 순서)
  한 줄을 보여 줍니다. 달라졌으면 주의 색(`op_warning`, 라이트 5.93:1·다크 10.55:1)으로 강조하고, 저장값이 없거나 깨졌으면 힌트를 만들지 않습니다.
  현재 건수는 `encode`처럼 음수 0·상한 9,999,999로 자릅니다.

### 변경
- 매니페스트 `versionCode 19` / `versionName 0.1.9`, `AppUpdater.USER_AGENT` `PayCal/0.1.9`.
- `docs/releases/v0.1.9.md`·`docs/SOURCES.md`(17절)·6개 언어 README(v0.1.9 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,929/1,929 통과** (`sh tests/run-tests.sh`, v0.1.8 1,896 + v0.1.9 신규 33개 검사):
  `BackupStamp.changeHint`(같음·단일/복수 변경·천 단위 쉼표·자르기·null), 스탬프 경계, `relHasCanonical`·스트림 U+FFFD, HTML 19종 × 1~40·64바이트 청크,
  0바이트 64/65, `.part` 6시간·링크된 `updates` 디렉터리·`storeVerifiedApk` 거부, 코어 5종 회귀 표본, 4탭·360dp·태블릿 계약, 버전·권한 2개·문서.
- 서명: 기존 `/workspace/paycal-keystore/` 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256 `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`(v0.1.8과 동일).
- `zipalign -c 4`·`apksigner verify` OK(v1 false / v2 false / v3 true), versionCode 19 / versionName 0.1.9 / minSdk 28 / targetSdk 35 / 권한 2개.
- 릴리스 자산 `PayCal-0.1.9.apk`(**9,757,465 bytes**, SHA-256 `bfb8b3167f9353de23c2b33acf5721927dd20a546f2d14074d01b31846afc693`)·`PayCal-0.1.9.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 360dp 백업 변경 감지 힌트 두 줄·주의 색 체감, 실제 GitHub 릴리스 페이지의 다중 토큰 `rel`·NBSP 표기는 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.8 — 2026-12-26

`versionCode 18`. v0.1.7의 백업 스탬프·업데이트 HTML 스캐너·백업 검증·4탭 UI를 **추가 심층 감사**해
**다른 속성 값 안의 가짜 `rel='canonical'` 거부**(따옴표 인식 속성 파서), **백업 검증·복원의 날짜·id 규칙 일치**(`Shift.isIsoDate`),
**멈춘 0바이트 스트림 문구 통일**(`STALLED_MESSAGE`), **검색어 80자 경계 서로게이트 자르기**를 고쳤고,
**마지막 문서 분석 결과 한 줄**(`ScanStamp`)을 새로 넣었습니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **HTML canonical `rel` 따옴표 인식 (`AppUpdater.isCanonicalElement`, `isHtmlSpace`)**: 예전에는 요소 글자 전체에서 ` rel=`을 찾아,
  다른 속성 값 안에 글자로 들어 있는 `rel='canonical'`도 canonical로 인정했습니다. `<link title=" rel='canonical'" href="/x/releases/tag/v9.9.9">`가
  진짜 canonical(`v0.1.8`)을 이겼습니다. 이제 HTML5처럼 태그 이름 → 속성 이름 → (선택) `=` → 속성 값 순서로 읽어 따옴표 안의 값은 속성 이름으로 보지 않습니다.
  `data-rel`·`canonicalize`·`href="…?rel=canonical"` 거부, 쌍따옴표·홑따옴표·따옴표 없는 값·`=` 공백·`href` 뒤 `rel`·대문자·`title="a>b"`·`/>`는 그대로 인정합니다.
- **HTML5 구조·혼합 속성 매트릭스 재확인**: DOCTYPE 내부 서브셋(첫 `>`에서 끝남, 내부 선언 안 링크 무시), 빈 주석 `<!-->`·`<!--->`, `--!>`·`--!!>`·`--!->`,
  CDATA `]]>`, `attrStep` 혼합 속성 13종 페이지를 `tagFromHtml`·`readHtmlTag` 1~40·64바이트 모든 청크 경계에서 같은 결과로 고정했습니다.
- **백업 검증·복원 날짜·id 규칙 일치 (`Shift.isIsoDate`, `BackupValidator`)**: `Shift.day()`·`BackupValidator.parseDate`가 정확히 10자리 ASCII `yyyy-MM-dd`만
  날짜로 봅니다(부호 붙은 해 `-2026-12-10`은 검증 경고와 같이 복원에서도 빠짐). 제어문자가 붙은 날짜(`2026-12-10\u0000`)와 id(`w\u0000`)는 `PayStore.decode`처럼
  `cleanText` 뒤 값으로 판정해, 중복 id·없는 근무지 참조 경고와 `cleanedChars`가 실제 복원(`renamedIds`·`unknownWorkplaceRefs`)과 일치합니다.
- **멈춘 0바이트 스트림 문구 통일 (`BackupValidator.STALLED_MESSAGE`·`ScanIntake.STALLED_MESSAGE`)**: 0바이트만 64번 넘게 돌려주며 멈춘 스트림은
  `파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.`(PadGuard `backup_file_stalled`와 같은 말)로 백업·사진 두 경로가 같게 안내합니다.
- **내보내기 결과 1회 전달·저장 실패 안내 (`MainActivity`)**: 회전·테마 설정은 `configChanges`, 테마 `recreate()`는 상태(`pendingExportKind`·`exportNotice`)로,
  대기 글은 `cacheDir/pending_export.txt`에서 한 번만 읽는 계약을 재확인했습니다. 새 저장이 실패하면 지난 성공의 `exportNotice`를 지우고 다시 그립니다.
- **검색어 80자 경계 (`ShiftSearch.normalizeQuery`)**: `MAX_QUERY_CHARS`에서 자를 위치가 서로게이트 쌍의 앞쪽 절반이면 이모지를 통째로 버립니다.
- **대비·360dp·다이얼로그 조합 재확인**: 요약 배지 3색조(글자 on 컨테이너)·`BackupStamp`·`ScanStamp` 캡션의 라이트·다크 대비 ≥ 4.5:1,
  `tag()` 뒤 `setSingleLine(false)`, `rethemeOpenDialog`→`render`→`updateActiveDialogWidth` 순서와 닫힌 다이얼로그 폭 미변경(`isShowing`).

### 실용 개선
- **마지막 문서 분석 결과 한 줄 (`ScanStamp`, 스캔 탭 카드)**: 사진 OCR·붙여넣기 자동 분석이 끝나면 시각과 결과를 저장해
  `최근 문서 분석: 2026-12-26 15:40 · 성공 · 3개 항목 인식` / `… · 실패 · 문서 항목을 찾지 못했습니다` / `… · 실패 · 사진에서 글자를 읽지 못했습니다`
  한 줄로 보여 줍니다. 없거나 깨졌으면 `아직 문서를 분석한 적이 없습니다.`. 순수 Java, ASCII 0-9만 받고 성공은 항목 1~99·실패는 0으로 고정합니다.

### 변경
- 매니페스트 `versionCode 18` / `versionName 0.1.8`, `AppUpdater.USER_AGENT` `PayCal/0.1.8`.
- `docs/releases/v0.1.8.md`·`docs/SOURCES.md`(16절)·6개 언어 README(v0.1.8 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,896/1,896 통과** (`sh tests/run-tests.sh`, v0.1.7 1,866 + v0.1.8 신규 30개 검사):
  canonical 따옴표 인식·HTML5 구조 13종 × 1~40·64바이트 청크, 백업 날짜·id 규칙 일치, `STALLED_MESSAGE`(65번째 실패·64번 일시 후 정상),
  `ShiftSearch` 80자 서로게이트, 내보내기 1회 전달·저장 실패 안내 제거, 배지·스탬프 대비·줄바꿈, `rethemeOpenDialog`·`updateActiveDialogWidth` 조합,
  `ScanStamp` 왕복·경계·연결, 버전·권한 2개·문서.
- 서명: 기존 PayCal 릴리스 키스토어 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70` (v0.1.7과 동일).
- `zipalign -c 4` OK · `apksigner verify` OK(v1 false / v2 false / v3 true) · `aapt dump badging` versionCode 18 / versionName 0.1.8 /
  minSdk 28 / targetSdk 35 / native-code `arm64-v8a` `armeabi-v7a` · 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.8.apk` (**9,757,465 bytes**) SHA-256 `749cfca0f884c1dba8a9ebc837a8012b08d448cd8e9348272c85c293bc60d610`,
  `PayCal-0.1.8.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 360dp에서 요약 배지 줄바꿈과 `ScanStamp`·`BackupStamp` 한 줄 표시, SAF 문서 제공자의 0바이트 멈춘 스트림 안내 실제 표시,
  테마 전환 `recreate()` 중 내보내기 결과 전달은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.7 — 2026-12-26

`versionCode 17`. v0.1.6의 업데이트 HTML 스캐너·문서 파서·백업 검증·4탭 UI를 **추가 심층 감사**해
**HTML 속성 따옴표 짝(닫힌 인용부호 뒤 홀로 남은 따옴표, prevSig) 버그**를 고치고, **전각/아랍어-인도
16진수·숫자 우회 거부**, **`NOFOLLOW_LINKS` 열기(TOCTOU 방어)**, **BOM-only 파일 empty 처리·손상 백업
문구 일관성**을 보강했으며, **마지막 JSON 백업 시각·건수 표시**(`BackupStamp`)를 새로 넣었습니다.
권한은 2개 그대로입니다.

### 심층 감사 수정
- **HTML 속성 따옴표 상태 기계 (`AppUpdater.attrStep`·`ATTR_DQ/SQ/EQ`·`elementAttrStateAt`, prevSig 버그)**: 값 따옴표는
  HTML5 속성 규칙대로 `=` 뒤(공백 허용)에만 열고, 닫힌 인용부호 뒤 속성 이름 자리에 홀로 남은 따옴표는 값 따옴표로 보지 않습니다.
  예전에는 그 따옴표가 따옴표를 다시 열어 다음 `>`를 요소 끝으로 보지 않고 다음 요소를 삼켰고, `rel="canonical"`을 앞 링크에
  잘못 귀속했습니다(`<a x="1" "><a href="/x/releases/tag/v0.1.0">x</a><link rel="canonical" href="/x/releases/tag/v0.0.9">` →
  예전 v0.1.0, 지금 v0.0.9). `tagFromHtml`(문자)과 `readHtmlTag`(바이트 증분) 두 경로가 같은 상태 기계를 씁니다.
- **`readHtmlTag` 0바이트 스트림 재확인**: 0바이트만 돌려주는 스트림은 65번째에 `IOException`으로 끝나고 잘린 태그를 돌려주지 않으며,
  일시적 0바이트 뒤 정상 스트림은 canonical을 그대로 읽습니다. `isSymlink`·`cleanupStaleApks` 고아 `.part` 6시간 경계(정확히 6시간 보존,
  6시간+1ms 삭제, 심링크는 시각 무관)도 회귀 테스트로 다시 고정했습니다.
- **전각·아랍어-인도 16진수·숫자 우회 거부 (`Json.isAsciiInt`·`AppUpdater.leadingInt`·`DateTimeInput`·`GlassOpacity`·`DocumentParser`)**:
  `Long.parseLong`·`Integer.parseInt`는 `Character.digit`을 써서 `１２０００`·`١٢٠٠٠` 같은 유니코드 숫자도 숫자로 읽습니다.
  `Json.num` 문자열 값, `DateTimeInput.parseTime/parseDate`, `GlassOpacity.parse`, `AppUpdater` 버전 비교(`leadingInt`)·API 숫자,
  `DocumentParser.toLong`이 이제 ASCII 0-9(+선택 부호)만 받습니다. `Json.isHex4`는 계속 ASCII 4자리 hex만 허용하고 전각·아랍어 hex는
  `ParseException`으로 거부합니다.
- **`NOFOLLOW_LINKS` 열기(TOCTOU 방어)**: `AppUpdater.fileMatchesSha256`, `MainActivity.readPendingExport`·`restoreScanBitmapFromCache`,
  `LocalOcr.sha256Hex`가 링크 검사 뒤 `Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)`로 열어 검사와 열기 사이 링크 치환을 막습니다.
  `MainActivity`에서 `FileInputStream` 직접 열기를 모두 없앴습니다.
- **BOM-only 파일 empty 처리·손상 백업 문구 일관성 (`BackupValidator.EMPTY_MESSAGE`·`CORRUPT_PREFIX`)**: `\uFEFF`·공백+BOM만 있는 파일은
  이제 'JSON 객체가 아닙니다'가 아니라 빈 입력과 같은 문장(`EMPTY_MESSAGE`)으로 안내합니다. 문법이 깨진 백업은 `CORRUPT_PREFIX` +
  줄·칸 안내, `PayStore.decode` 실패도 같은 접두를 씁니다.
- **4탭·배지·다이얼로그 상태 재확인**: `PaySummaryBadges` 배지가 `tag()` 뒤 `singleLine(false)`로 360dp에서 줄바꿈되고 배지마다
  접근성 설명을 유지합니다. `rethemeOpenDialog`가 초안·날짜 문구를 dismiss 전에 복사하고 그 사이 다른 다이얼로그가 열렸으면 건드리지 않으며,
  근무지 삭제·수정 뒤 `saveData`+`render`(폼 성공 후 `render`)로 급여·통계·최근 비교가 즉시 갱신되는 것을 다시 확인했습니다.

### 실용 개선
- **마지막 JSON 백업 시각·건수 표시 (`BackupStamp`, 설정 `내보내기 · 백업` 카드)**: JSON 백업을 클립보드로 복사하거나 파일로 저장하는 데
  성공하면 그 순간의 시각과 근무지·근무·템플릿 수를 저장해 `마지막 JSON 백업: 2026-12-26 15:40 · 근무지 2개 · 근무 35건 · 템플릿 3개`
  한 줄로 보여 줍니다. 백업한 적이 없거나 저장값이 깨졌으면 `아직 JSON 백업을 저장한 적이 없습니다.`를 보여 줍니다. 순수 Java.

### 변경
- 매니페스트 `versionCode 17` / `versionName 0.1.7`, `AppUpdater.USER_AGENT` `PayCal/0.1.7`.
- `docs/releases/v0.1.7.md`·`docs/SOURCES.md`(15절)·6개 언어 README(v0.1.7 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,866/1,866 통과** (`sh tests/run-tests.sh`, v0.1.6 1,820 + v0.1.7 신규 30개 검사):
  prevSig 따옴표 짝(청크 1~40바이트)·정상 따옴표 4종·0바이트 스트림·6시간 경계·`isSymlink`·전각/아랍어 숫자 거부(Json/DateTimeInput/GlassOpacity/
  AppUpdater/DocumentParser/BackupValidator)·`NOFOLLOW_LINKS` 심링크 거부·BOM-only empty·손상 백업 문구·배지 줄바꿈/접근성·`rethemeOpenDialog`·
  근무지 수정/삭제 갱신·`BackupStamp`·버전·권한 2개·문서.
- 서명: 기존 PayCal 릴리스 키스토어 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70` (v0.1.6과 동일).
- `zipalign -c 4` OK · `apksigner verify` OK(v1 false / v2 false / v3 true) · `aapt dump badging` versionCode 17 / versionName 0.1.7 /
  minSdk 28 / targetSdk 35 / native-code `arm64-v8a` `armeabi-v7a` · 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.7.apk` (**9,753,369 bytes**) SHA-256 `eb3470c3682f70eb1b3bb5cefd9c6ae1ae708abffab821fd023fe63e5385d592`,
  `PayCal-0.1.7.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 360dp에서 요약 배지 줄바꿈·`BackupStamp` 한 줄의 좁은 화면 표시, Android 앱 전용 캐시 파일에 심긴 링크의
  `NOFOLLOW_LINKS` 거부, 실제 GitHub 페이지의 따옴표 짝 재현은 이 빌드 환경(KVM 없음)에서 실행 검증하지 못했습니다.

## v0.1.6 — 2026-12-26

`versionCode 16`. v0.1.5의 업데이트 정리·JSON/백업·OCR 경로를 **추가 심층 감사**해 **고아 `.part` 정리 6시간 시간 경계**,
**`Lang.format` 단일 패스 치환**, **유니코드 줄바꿈(U+2028·U+2029) 정리**, **OCR 메모리·예외·안내 문구 일관성**을 보강하고,
**급여·통계 요약 배지**(월 목표 잔여/초과·최저임금 충족 여부)를 새로 넣었습니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **고아 `.part` 정리 6시간 경계 (`AppUpdater.cleanupStaleApks`)**: `PayCal-*.apk.part`는 마지막 수정 뒤 **6시간(`PART_STALE_MS`)을
  넘은 것만** 지웁니다. 최근 `.part`(정확히 6시간 포함)와 미래 수정 시각 파일은 보존하고, 6시간+1ms를 넘긴 고아 `.part`·옛 `.apk`·
  `.apk.sha256`·심볼릭 링크는 예전처럼 정리합니다. 기준 시각을 받는 `cleanupStaleApks(dir, keepName, nowMs)`를 추가했습니다.
- **`Lang.format` 단일 패스 치환 (`Lang`)**: `{0}`·`{1}`·`{2}` 자리표시자를 한 번만 훑어 치환해 인자 안의 `{2}` 같은 글자를
  재치환하지 않습니다. 범위 밖·숫자 아님·null 인자·null 템플릿을 안전하게 처리하고, 기존 `Lang.f`/`Lang.t`는 유지합니다.
- **`.sha256` 줄바꿈 경계 (`AppUpdater.parseSha256Text`)**: CRLF·LF·단독 CR·유니코드 줄바꿈(U+2028·U+2029)을 모두 줄로 나눕니다.
  전각 공백·NUL을 구분자로 받지 않고 63/65자 hex·깨진 줄을 계속 거부합니다.
- **유니코드 줄바꿈 U+2028·U+2029 (`Json`·`PayStore`·`BackupValidator`)**: `PayStore.cleanText`가 U+2028·U+2029를 줄바꿈(`\n`)으로
  정리하고 `unsafeCharCount`·백업 경고·`cleanedChars`에 셉니다. `Json.quote`는 `\u2028`·`\u2029`로 이스케이프하고, `PayStore.csv`는
  따옴표로 감싸며, `startsLikeFormula`는 U+2028·U+2029로 시작하는 셀을 수식 위험으로 봅니다. `Json` 문법 오류 줄·칸 계산에도 반영했습니다.
- **중첩 64·0바이트·중간 BOM 재확인 (`Json`·`BackupValidator`·`ScanIntake`)**: 중첩 64단계(배열·객체·혼합)는 통과, 65단계는
  `StackOverflowError` 없이 `ParseException`으로 거부합니다. 0바이트 스트림·토큰 사이 중간 BOM·`Json.num`/`Json.bool` 문자열 BOM·
  날것 제어문자 거절을 회귀 테스트로 다시 고정했습니다.
- **대량·윤년·해 넘김 정합성 (`ShiftSearch`·`RecentMonths`·`WeeklyAudit`)**: 1,742건 근무(2028-02, 윤년 2/29)로 검색 정렬·기간
  경계·필터·세전 추정, 최근 6/12개월 해 넘김·정산 시작일 28일, 윤년 주 주휴의 3월 귀속, 해 넘김 주 주휴의 2027-01 귀속을 재검증했습니다.
- **OCR 메모리·예외·문구 일관성 (`OcrSpec`·`OcrMessages`·`LocalOcr`·`GeminiOcr`)**: 빈 결과·메모리 부족·기본 실패 문장을 공통 상수로 모아
  기기 안 OCR과 Gemini API가 같은 문장을 씁니다. 실패 문장 규칙은 순수 Java `OcrMessages`로 분리해 `LocalOcr.describeFailure`가 위임합니다.
  `LocalOcr.prepare`는 ARGB 사본·축소/확대 중 `OutOfMemoryError`에 중간 비트맵을 정리하고 원본으로 계속하며, `api.recycle()` 실패가
  원래 예외를 가리지 않습니다. `GeminiOcr`의 `OutOfMemoryError`도 메모리 부족 안내로 돌려줍니다.

### 실용 개선
- **급여·통계 요약 배지 (`PaySummaryBadges`, `MainActivity.addSummaryBadges`)**: `급여·통계` 탭 정산 요약 카드에 월 목표까지 남은 금액 /
  목표 초과 금액(`목표까지 123,456원 남음` · `목표 +12,345원 초과` · `목표 달성 · 100%`)과 최저임금 충족 여부
  (`최저임금 충족 · 102%` / `최저임금 미달 · 97%`)를 한눈에 보는 배지로 보여 줍니다. 기존 팔레트 토큰만 사용하고 배지마다 접근성 설명을 붙입니다.

### 변경
- 매니페스트 `versionCode 16` / `versionName 0.1.6`, `AppUpdater.USER_AGENT` `PayCal/0.1.6`.
- `docs/releases/v0.1.6.md`·`docs/SOURCES.md`(14절)·6개 언어 README(v0.1.6 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,820/1,820 통과** (`sh tests/run-tests.sh`, v0.1.5 1,755 + v0.1.6 신규 65개 검사):
  `.part` 6시간 경계(5h59m59.999s·6h·6h+1ms·미래·심링크)·`Lang.format` 단일 패스(`{2}` 재치환 방지)·`.sha256` CR/U+2028/U+2029·
  U+2028·U+2029 `cleanText`/`quote`/CSV·중첩 64/65·0바이트·중간 BOM·1,742건 검색/추이/주휴·OCR 문구/OOM·`PaySummaryBadges`·UI 계약·
  버전·권한 2개·문서.
- 서명: 기존 PayCal 릴리스 키스토어 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70` (v0.1.5와 동일).
- `zipalign -c 4` OK · `apksigner verify` OK(v1 false / v2 false / v3 true) · `aapt dump badging` versionCode 16 / versionName 0.1.6 /
  minSdk 28 / targetSdk 35 / native-code `arm64-v8a` `armeabi-v7a` · 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.6.apk` (**9,753,369 bytes**) SHA-256 `7005302e7c3471d1878e2a775da47a8845bbee3b23af40001739dfcdd4a8e229`,
  `PayCal-0.1.6.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 요약 배지의 360dp 좁은 화면 줄바꿈·다크 대비, OCR OOM 뒤 원본 비트맵 폴백, Android 앱 전용 `cache/updates`의 6시간 경계
  `.part` 정리, 실제 SAF 문서 제공자의 0바이트 반환.

## v0.1.5 — 2026-12-26

`versionCode 15`. v0.1.4의 업데이트·백업·스캔·4탭을 **심층 감사**해 **심볼릭 링크 방어**, **0바이트 스트림 방어
(DocumentsProvider)**, **문서 중간 U+FEFF(BOM)·날것 제어문자 처리**, **회전·멀티윈도우 다이얼로그 창 폭**,
**스캔 사진 사본 잔류 정리**를 고치고, **날짜 상세 `[복제]`·`[수정]`·`[삭제]` 접근성·터치 크기**를 보강했습니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **심볼릭 링크 방어 (`AppUpdater`·`UpdateProvider`·`ScanProvider`)**: `isSymlink(File)`와 `apkFileIntact(File)`을 추가했습니다.
  `apkFileIntact`는 링크가 아니고 크기 22바이트~20MB이며 ZIP 로컬 헤더와 EOCD가 맞는지 전체를 읽지 않고 확인해
  0바이트·잘린 대기 APK를 설치 전에 걸러 냅니다. `fileMatchesSha256`는 링크면 false, `storeVerifiedApk`는 `.part`·dest
  자리의 링크를 따라 쓰지 않고 링크를 먼저 지우며 업데이트 폴더 자체가 링크면 `unsafe cache dir`로 거부합니다.
  `cleanupStaleApks`는 우리 이름(`PayCal-*`)의 링크를 링크 자체만 판정해 지우고(끊어진 링크·keep 자리 링크 포함,
  대상 파일 보존) `.part`·`.apk`·`.apk.sha256`의 `PayCal-` 접두 보호는 유지합니다. `UpdateCenter.pendingApk`는
  `apkFileIntact`로 대기 APK를 확인하고, `UpdateProvider.resolveApk`·`ScanProvider.resolve`는 디렉터리·파일 링크를 거부합니다.
  `ScanProvider.clearCapture`를 추가했습니다.
- **0바이트 스트림 방어 (`BackupValidator.readAll`·`ScanIntake.readLimited`)**: 일시적 0바이트 반환을 EOF로 오인해
  백업·사진을 자르던 `while (read(buf) > 0)` 루프를 없앴습니다. `BackupValidator.readAll`(4MB 상한)·`ScanIntake.readLimited`(16MB 상한)는
  일시적 0은 이어 읽고 64번 넘게 0만 주는 깨진 문서 제공자 스트림은 `IOException`으로 끝내며 상한 초과는 즉시 거절합니다.
  `AppUpdater.readHtmlTag`의 `n == 0 continue` 무한루프도 `zeroReads > 64`로 막았고, 같은 규칙을 `downloadBytes`·`readText`·
  `fileMatchesSha256`·`GeminiOcr.readLimited`·`LocalOcr`(tessdata 복사·SHA-256)·`MainActivity.readPendingExport`에도 적용했습니다.
- **문서 중간 U+FEFF(BOM)·날것 제어문자 (`DocumentParser`·`AppUpdater`·`Json`)**: `DocumentParser.normalizeInput`/`stripInvisible`이
  라벨과 값 사이의 BOM과 제로폭 문자(U+200B~200D·U+2060)를 지워 `시급: \uFEFF10,320원` 같은 줄의 금액이 빠지지 않게 했습니다.
  `AppUpdater.parseSha256Text`는 둘째 줄 첫 글자·해시와 파일명 사이의 BOM도 지웁니다. `Json.num`/`Json.bool`은 문자열 값의
  U+FEFF를 지우고 읽고(`"\uFEFF12000"` → 12,000원), `Json.Parser.readString`은 문자열 안의 날것 제어문자(U+0000~U+001F)를
  손상된 JSON으로 줄·칸과 함께 거절합니다(이스케이프된 `\n`·`\u0000`은 그대로 읽어 `cleanText`가 정리·경고).
- **4탭 회전·다이얼로그 창 폭 (`NarrowLayout.dialogWindowWidthDp`, `applyDialogWindowWidth`, `updateActiveDialogWidth`)**:
  세 다이얼로그(날짜 상세·확인/안내·입력 폼)의 창 폭 계산을 min(520, 화면−32)dp 하나로 모으고, 회전·멀티윈도우
  (`onConfigurationChanged`, `configChanges`라 재생성 없음) 때 열려 있는 다이얼로그 창 폭을 새 화면에 맞춥니다.
- **스캔 사진 사본 잔류 정리**: `cacheDir/scan_photo.bin`은 되살릴 상태가 없으면 끊어진 링크까지 포함해 지우고 복원 시
  심볼릭 링크·0바이트를 거부합니다. 카메라 촬영 사본 `cache/scans/capture.jpg`는 결과를 읽은 뒤·종료 시(`isFinishing`)·
  새로 시작(`state == null`)할 때 `ScanProvider.clearCapture`로 지웁니다(상태 복원 중 카메라 결과 대기는 보존).

### 실용 개선
- **날짜 상세 `[복제]`·`[수정]`·`[삭제]` 접근성·터치 보강**: `[삭제]`에도 근무지·시간이 들어간 접근성 설명(`"<근무지> <시간> 근무 삭제"`)을
  붙이고, 작은 버튼(`smallButton`) 최소 터치 높이를 44dp → 48dp로 올렸습니다.

### 변경
- 매니페스트 `versionCode 15` / `versionName 0.1.5`, `AppUpdater.USER_AGENT` `PayCal/0.1.5`.
- `docs/releases/v0.1.5.md`·`docs/SOURCES.md`(13절)·6개 언어 README(v0.1.5 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,755/1,755 통과** (`sh tests/run-tests.sh`, v0.1.4 1,710 + v0.1.5 신규 45개 검사):
  `isSymlink`·`apkFileIntact`(ZIP 구조·링크)·`fileMatchesSha256` 링크 거부·`cleanupStaleApks` 링크 3종 삭제·
  `storeVerifiedApk` `.part`/dest 링크 치환·디렉터리 링크 거부·`UpdateProvider`/`ScanProvider`/`UpdateCenter` 계약 ·
  `readAll`/`readLimited`/`readHtmlTag` 일시·영구 0바이트·상한 경계·`read() > 0` 루프 0건 · 문서 중간 BOM·제로폭·
  `parseSha256Text` 중간 BOM·`Json.num/bool` BOM·날것 제어문자 거절 · `dialogWindowWidthDp`·`updateActiveDialogWidth`·
  스캔 캐시·촬영 사본 정리·`[삭제]` 접근성·48dp · 버전·권한 2개 · 문서.
- 서명: 기존 PayCal 릴리스 키스토어 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70` (v0.1.4와 동일).
- `zipalign -c 4` OK · `apksigner verify` OK(v1 false / v2 false / v3 true) · `aapt dump badging` versionCode 15 / versionName 0.1.5 /
  minSdk 28 / targetSdk 35 / native-code `arm64-v8a` `armeabi-v7a` · 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.5.apk` (**9,749,273 bytes**) SHA-256 `6cd85242cc25815133a672d3bc9a870488cfe596ed2cf22aad98485a6363cfaa`,
  `PayCal-0.1.5.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 회전·멀티윈도우 다이얼로그 창 폭 재적용, 날짜 상세 `[삭제]` 내용 설명·48dp 터치, 카메라 촬영 뒤 capture.jpg 정리,
  실제 SAF 문서 제공자의 0바이트 반환, Android 앱 전용 `cache/updates` 링크 재현, 실기기 OCR의 BOM 유입.

## v0.1.4 — 2026-12-26

`versionCode 14`. v0.1.3의 4탭·한 화면 달력을 **추가 심층 감사**해 **HTML5 빈 주석(`<!-->`·`<!--->`)·
`--!>`·CDATA 스캐너**, **`SharedPreferences` 타입 안전(`SafePrefs`)**, **6주 달·360dp·태블릿 가로/세로 달력 칸
세로 예산**, **스캔 탭 사진 캐시·다이얼로그 팔레트 즉시 재적용**을 고치고, **날짜 상세 `[복제]`(근무 한 건을
다른 날로 바로 복사)** 를 넣었습니다. 권한은 2개 그대로입니다.

### 심층 감사 수정
- **HTML5 빈 주석·`--!>`·CDATA (`AppUpdater`)**: HTML5는 `<!-->`·`<!--->`를 여는 즉시 닫히는 빈 주석으로
  봅니다(NextStop v0.1.1과 같은 패턴). 예전에는 두 경로(`htmlConstructEnd` 문자·`htmlSkip` 바이트) 모두 이 둘을
  문서 끝까지 주석으로 삼켜 바로 뒤의 canonical 링크를 보지 못했습니다. 주석은 `-->`뿐 아니라 `--!>`로도
  끝나고(`--!->`는 아님), `<![CDATA[ … ]]>`는 `]]>`까지 한 구역으로 건너뜁니다(대소문자 무시, 안에 `>`가 있어도).
  바이트 상태 기계(`readHtmlTag`)는 `mode`(일반·주석·선언·CDATA) + `sub`(4: `"[CDATA["` 접두) + `commentStart`
  (빈 주석) + `--!` 종료 표시로 확장해 1바이트 청크 경계에서도 같은 결과를 내고, 2MB 빈 주석 반복도 선형 시간입니다.
- **`SharedPreferences` 타입 안전 (`SafePrefs`, 신규 순수 Java)**: `getInt`/`getLong`/`getString`/`getBoolean`은
  저장된 타입이 다르면 `ClassCastException`으로 앱을 죽입니다. `getAll()` 맵에서 `instanceof`로 타입을 확인해
  읽는 `SafePrefs`(`getString`·`getBoolean`·`getInt`·`getLong`)를 추가하고 `UpdateCenter`의 모든 상태 읽기,
  `MainActivity`(`storage().get`·`clockInAt`·`clockInWorkplace`), `OcrPrefs`, `ThemePreference`, `LauncherIcons`,
  `Views.disclosure`를 `SafePrefs` 경유로 바꿨습니다. 문자열·불리언은 같은 타입만, 숫자는 `Integer`↔`Long`
  범위 안에서 서로 받아 주며, 타입이 어긋난 값은 기본값으로 돌립니다. `PayStore.load`는 `ClassCastException`에도
  기본 데이터로 복구합니다.
- **달력 칸 세로 예산 (`NarrowLayout.calendarRowHeightDp`·`calendarCellFit`, `MainActivity.buildCalendarGrid`·`buildDayCell`)**:
  6주 달(2026년 8월·2027년 10월 등)은 주 행이 5주 달보다 낮습니다. 화면 높이에서 상태 표시줄·내비게이션 바
  여유(48dp), 초슬림 상단 바(48), 한 줄 요약(22), 페이지 여백(2+86), 카드 패딩(16), 요일 머리글(20/24),
  주 구분선(주 수)을 빼 주 수로 나눈 주 행 높이로 날짜 원 + 공휴일 + 근무 칩 + `+N` + 하루 급여 줄을 줄 단위로
  세어 들어갈 만큼만 보여 줍니다(360×640 6주 달: 칩 1개 + 급여, 공휴일이면 급여 생략 · 360×800: 칩 2개 + `+N` + 급여 ·
  태블릿 가로 1280×800: 칩 1개 + `+N` + 급여 · 태블릿 세로 800×1280: 칩 3개 + 급여). 칩 상한은 좁은 화면 2개·
  태블릿 3개이고, 자리가 없으면 `+N`·급여 줄을 생략합니다.
- **태블릿 720dp 캡 모델 일치 (`NarrowLayout.calendarCellWidthDp`)**: v0.1.3의 태블릿 가로 720dp 가운데 정렬을
  칸 폭 계산에도 반영해 800dp·1024dp 칸 폭이 같은 99.4dp입니다.
- **스캔 탭 사진 캐시 (`SCAN_CACHE_FILE`, `writeScanCache`·`restoreScanBitmapFromCache`·`clearScanCache`)**:
  첨부한 사진 바이트를 앱 전용 `cacheDir/scan_photo.bin`에 임시 사본으로 두어 테마 전환(`recreate`)·프로세스
  재생성에도 사진과 안내를 되살립니다. 회전은 `configChanges`로 재생성되지 않아 그대로 유지되고, 사진 지우기·
  불러오기 실패·앱 종료(`isFinishing`) 때 사본을 지웁니다.
- **다이얼로그 팔레트 즉시 재적용**: 야간/주간 모드가 바뀔 때 스캔 확인 창(`showScanConfirmDialog(p, draft)` —
  반영 대상·이름·시급·휴게·식대·정산일·지급일·공제·5인 이상·근무 시간·템플릿 저장 값 초안 유지), 요일 반복 등록
  (`openWeeklyRepeatDialog(tpl, days, weeks, date)` — 템플릿·요일·기간·기준 날짜 유지), 기기 글자 추출 안내,
  Gemini API 확인 창, 근무 복제 창이 입력값을 유지한 채 새 팔레트로 즉시 다시 그려집니다.

### 실용 개선
- **날짜 상세 `[복제]` (`ShiftPlanner.copyShift`, `openShiftDuplicateDialog`)**: 날짜 상세의 각 근무 줄 아래
  `[복제]` 버튼으로 그 근무(근무지·시작·종료·휴게·결근·메모)를 다른 날짜에 그대로 복제합니다. 날짜는 버튼형
  달력 피커나 빠른 선택 칩(`내일`·`모레`·`3일 후`·`다음 주 같은 요일`·`2주 후`)으로 고르고, 원래 날짜·대상
  날짜에 같은 근무가 이미 있음·근무지가 사라진 기록은 복제하지 않고 안내합니다. 360dp에서도 근무지 이름이
  밀리지 않게 버튼 줄을 이름 줄 아래에 따로 두었습니다.

### 변경
- 매니페스트 `versionCode 14` / `versionName 0.1.4`, `AppUpdater.USER_AGENT` `PayCal/0.1.4`.
- `SafePrefs.java` 추가(`tests/run-tests.sh` 컴파일 포함), `docs/releases/v0.1.4.md`·`docs/SOURCES.md`(12절)·6개 언어 README(v0.1.4 절)·CHANGELOG 갱신.

### 검증
- JVM 단위 테스트 **1,710/1,710 통과** (`sh tests/run-tests.sh`, v0.1.3 1,657 + v0.1.4 신규 53개 검사):
  HTML5 빈 주석·`--!>`·CDATA 16종 페이지 × `tagFromHtml`/`readHtmlTag`(1~24·64바이트 청크) · 닫히지 않은 구역 `null` ·
  2MB 빈 주석 반복 선형(<2초) · `SafePrefs` 타입 불일치·숫자 범위·null 맵 · 전 소스 `SharedPreferences` 직접 타입
  읽기 0건 · `PayStore.load` 생존 · 6주 달 주 행 높이·칸 예산(360×640·360×800·1280×800·800×1280)·불변식 전수 ·
  태블릿 720dp 캡 · `ShiftPlanner.copyShift` · `[복제]` 버튼·복제 다이얼로그 · 스캔 사진 캐시 · 다이얼로그 팔레트 재적용 ·
  버전·권한 2개 · 문서.
- 서명: 기존 PayCal 릴리스 키스토어 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70` (v0.1.3와 동일).
- `zipalign -c 4` OK · `apksigner verify` OK(v1 false / v2 false / v3 true) · `aapt dump badging` versionCode 14 / versionName 0.1.4 /
  minSdk 28 / targetSdk 35 / native-code `arm64-v8a` `armeabi-v7a` · 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.4.apk` (**9,749,273 bytes**) SHA-256 `65ea39018dc1edb8420b83a838627397a41f94dd6ee0ddad42072ad436b63994`,
  `PayCal-0.1.4.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 6주 달 칸 높이와 칩·`+N`·급여 표시(360×640·360×800·태블릿 가로/세로), `[복제]` 버튼·복제 다이얼로그 터치,
  테마 전환 뒤 스캔 사진 복원, 실제 GitHub HTML의 빈 주석·CDATA 처리, 손상된 `SharedPreferences` XML 복구.

## v0.1.3 — 2026-12-26

`versionCode 13`. **사용자 UI/UX 피드백("캘린더 때문에 못 봤다, 메인은 딱 달력만 한 화면으로")을 반영해 메인(달력) 탭을
네이버 캘린더처럼 한 화면에 달력만 남기고, 탭을 4개(캘린더 · 급여·통계 · 스캔 · 설정)로 정리**했습니다.
함께 v0.1.1~0.1.2 기능을 심층 감사해 **사진 EXIF 회전 보정·OOM 방어**, **tessdata SHA-256 검증·재복사**,
**Gemini 키 노이즈 제거·타임아웃 안내**, **문서 확인 창 시간 피커**를 넣었습니다. 권한은 2개 그대로입니다.

### UI/UX 개편 (메인 달력 한 화면 + 4탭)
- **메인(캘린더) 탭 = 한 화면에 딱 달력만**: 달력 위·아래에 쌓여 있던 이달 요약 카드(목표 진행률·지난달 대비·통계 요약·
  최저임금 안내), 주별 요약 칩 `WEEKS`, 빠른 등록 `QUICK ADD`, 출퇴근 타이머, 긴 안내 캡션, 하단 버전 문구를 모두 걷어 냈습니다.
  이제 달력 탭에는 **초슬림 상단 바**(`<` `2026년 12월` `>` · `오늘` · `+` 근무 추가 · 테마 토글), **얇은 한 줄 요약**
  (`12월 예상 1,234,567원 · 96시간 · 급여일 D-3 · 지난달 …`), **화면 높이를 채우는 월간 달력 격자**만 있습니다.
  달력은 스크롤 없이 한 화면에 들어오고(가중치 행), 태블릿 가로에서는 720dp로 가운데 정렬합니다.
- **달력**: 7열(일~토) · 일요일·공휴일 빨간 날짜 · 토요일 파란 날짜 · 오늘 진한 원형 · **탭한 날짜 2dp 기본색 테두리**
  (`selectedDate`, 회전에도 유지) · 근무지 색 막대 칩(`6h`)과 하루 예상 급여(`6.5만`). 날짜 **탭 → 불투명 날짜 상세**
  (근무별 `[수정]`·`[삭제]`, `+ 근무 추가`, 템플릿 1탭 추가, `요일 반복 등록 (월~금 등)`, 지난주 같은 요일 복사, 오늘이면 출근/퇴근),
  **길게 누르기 → 다른 날로 빠른 복사** 유지. 상단 `+`는 선택한 날짜(없으면 오늘)로 근무 추가 창을 엽니다.
- **급여·통계 탭**: 정산 요약(이번엔 **급여일 D-day 배지** 포함) · 월 목표 진행률 막대 · 통계 요약 · 최근 6개월 비교·연간 누적 ·
  근무 기록 검색(`[수정]`) · 항목별 상세 · 근무지별 집계 · 주차별 주휴수당 표·주휴 누수 점검.
- **스캔 탭(신규)**: 사진 촬영·선택, 기기 안 OCR(Tesseract)·선택형 Gemini API, OCR 결과 확인 창, 복사·공유 글자 자동 기입.
- **설정 탭**: 근무지 관리 · 템플릿 · 빠른 출퇴근(출퇴근 타이머) · **내보내기·백업**(급여 탭에서 이동) · OCR(Gemini API 키) ·
  테마 · 리퀴드 글래스 · 앱 아이콘 5종 · 업데이트 · 앱 정보. 공유 받은 글자·복사 감지 배너는 스캔 탭으로 엽니다.
- 하단 캡슐 독은 4탭 균등(360dp에서 칸 78dp), 새 탭 아이콘 `op_ic_photo`(Material `image`) 추가 — 런처 아이콘 5종은 그대로.

### 심층 감사 수정 · 실용 개선
- **사진 EXIF 회전 보정(`PhotoOrientation`, `decodeScanBitmap`)**: 세로로 찍은 명세표 사진이 픽셀은 가로이고 EXIF Orientation(1~8)로만
  바로 서 있어 90° 누운 채 OCR되던 문제를 고쳤습니다. 회전·반전을 픽셀에 반영한 뒤 미리보기·OCR에 넣습니다.
- **OOM 방어**: 디코드는 긴 변 1600px로 샘플링하고 `OutOfMemoryError`면 샘플을 두 배로 키워 최대 3회 시도,
  그래도 부족하면 앱이 죽지 않고 "사진이 너무 커서 메모리가 부족합니다"로 안내합니다(회전 실패 시 원본 유지).
- **tessdata 무결성(`LocalOcr`, `OcrSpec.traineddataSha256`)**: 크기뿐 아니라 **SHA-256**까지 맞아야 기존 언어 데이터를 재사용하고,
  복사 직후에도 해시를 확인합니다. 크기는 같고 내용이 깨진 파일은 다시 복사해 복구합니다.
- **Gemini OCR 견고성(`GeminiOcr`, `OcrPrefs`)**: 붙여넣은 키의 앞뒤 공백·줄바꿈·BOM·제로폭 문자를 걷어 내고(`stripKeyNoise`) 정규화해 저장,
  연결/응답 타임아웃·인터넷 없음·너무 큰 응답을 한국어로 안내, 401·403·429 응답의 서버 설명을 키를 지워(`redact`) 덧붙입니다.
  키는 여전히 `x-goog-api-key` 헤더로만 보내고 저장소·로그·백업·앱 정보 어디에도 남기지 않습니다.
- **OCR 결과 → 시간 피커 → 템플릿**: 문서 확인 창에서 읽은 **근무 시간을 버튼형 시간 피커로 바로 고쳐** 템플릿으로 저장할 수 있습니다
  (같은 시작=종료 거부, 자정 넘김 처리).
- `DateTimeInput`·피커 회귀 재확인: 자정 넘김(22:00→02:00), 같은 시작=종료 차단, 윤년 2/29, 테마 전환·종료 시 피커 정리, 360dp 배치.

### 변경
- 매니페스트 `versionCode 13` / `versionName 0.1.3`, `AppUpdater.USER_AGENT` `PayCal/0.1.3`.
- 6개 언어 README(v0.1.3 절·versionCode 13·`PayCal-0.1.3.apk`·릴리스 노트 링크·4탭 표)·`docs/releases/v0.1.3.md`·
  `docs/SOURCES.md`(11절)·`tests/run-tests.sh`(PhotoOrientation.java) 갱신.

### 검증
- JVM 단위 테스트 **1,657/1,657 통과** (`sh tests/run-tests.sh`, v0.1.2 1,610 + v0.1.3 신규 47개 검사):
  `PhotoOrientation` 8방향 · 4탭·초슬림 바·한 화면 달력(가중치 행·선택 테두리·제거한 카드)·탭별 이동 소스 계약 ·
  EXIF/OOM 방어 · `tessdata` SHA-256 · `GeminiOcr` 키 정리·타임아웃·403 설명 · 문서 확인 창 시간 피커 · 버전·권한 2개 · 문서.
- 서명: 기존 PayCal 릴리스 키스토어 재사용, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70` (v0.1.2와 동일).
- `zipalign -c 4` OK · `apksigner verify` OK(v1 false / v2 false / v3 true) · `aapt dump badging` versionCode 13 / versionName 0.1.3 /
  minSdk 28 / targetSdk 35 / native-code `arm64-v8a` `armeabi-v7a` · 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.3.apk` (**9,745,177 bytes**) SHA-256 `a98a7f5c4f5e2e6b06a860c95f30d80f785b277c96b0d2d3a0e19c493f5aa563`,
  `PayCal-0.1.3.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 360dp 좁은 화면·태블릿 가로의 한 화면 달력 배치(6주 달 칸 내용 높이), 상단 바 터치 높이, EXIF 회전 사진의 실제 OCR 인식률,
  tessdata 손상 재복사 복구, 피커·수정 창 터치 동작.

## v0.1.2 — 2026-12-26

`versionCode 12`. **모든 날짜·시간 입력을 버튼형 달력(`DatePickerDialog`)·시간 스피너(`TimePickerDialog`) 피커**로
바꾸고, 잘못 입력한 근무·템플릿·근무지를 어느 화면에서든 바로 고칠 수 있도록 **전 화면 `[수정]` 버튼**을 점검·보강했습니다.
권한은 2개 그대로입니다.

### 새 기능
- **버튼형 날짜·시간 피커 (`DateTimeInput`, `DatePickerDialog`, `TimePickerDialog`)**: 날짜·시간 직접 입력(`TYPE_CLASS_DATETIME`) 7곳을
  모두 버튼형 필드로 교체했습니다 — 근무 추가·수정 창의 **날짜·시작·종료**, 템플릿 추가·수정 창의 **시작·종료**,
  근무 복사 창의 **복사할 날짜**, 요일 반복 등록 창의 **기준 날짜**. 날짜 필드는 `2026-12-26 (토)`처럼 요일까지 보여 주고 누르면
  달력(`DatePickerDialog`, `android:datePickerMode=calendar`)이, 시간 필드는 `09:00`을 보여 주고 누르면 24시간제 시/분 휠 스피너
  (`TimePickerDialog`, `is24HourView=true`, `android:timePickerMode=spinner`)가 열립니다. 현재 값으로 초기화하고, 비었거나
  잘못된 값이면 오늘 / `09:00`·`15:00` 기본값으로 엽니다. 결과는 기존 포맷(`YYYY-MM-DD`, `HH:MM`) 그대로 저장하고
  `2026.12.26`·`9시`·`0900`·요일 꼬리 문자열도 읽습니다. 근무 수정 중 날짜를 바꿔도 다른 입력값은 보존합니다.
  피커는 한 번에 하나만 열고 다른 다이얼로그·테마 전환·종료 때 닫습니다.
- **전 화면 `[수정]` 버튼**: 근무 기록 검색(`ShiftSearch`) 결과 줄에 바로 근무 수정 창을 여는 `[수정]` 버튼을 추가했습니다.
  주별 주휴수당(`WeeklyAudit`) 표의 각 주차에 `이 주 근무 수정` 버튼을 넣고 주차 줄·달력 주별 칩을 눌러 그 주 근무 목록
  (`[수정]`/`[삭제]`)을 열 수 있게 했습니다. 템플릿 목록에 `[수정]` 버튼과 기존 값이 채워진 템플릿 수정 창(버튼형 시간 피커)을
  추가했고, 근무지 목록의 `[수정]`을 강조했습니다. 수정 창 저장 버튼은 근무·템플릿·근무지 모두 `수정 저장`으로 표시합니다.
- **피커 스타일**: `res/values/styles.xml`·`res/values-night/styles.xml`에 `AppTheme.Picker`(라이트/야간 Material 다이얼로그 부모,
  불투명 `op_dialog_background`, `op_primary`·`op_text`·`op_surface`, `AppTheme.DatePicker` calendar·`AppTheme.TimePicker` spinner)를
  추가했습니다. 새 권한·새 외부 라이브러리는 없습니다.

### 변경
- 매니페스트 `versionCode 12` / `versionName 0.1.2`, `AppUpdater.USER_AGENT` `PayCal/0.1.2`.
- 6개 언어 README(v0.1.2 절·versionCode 12·`PayCal-0.1.2.apk`·릴리스 노트 링크·DateTimeInput 구조)·`docs/releases/v0.1.2.md`·
  `docs/SOURCES.md`(10절 피커 출처)·`tests/run-tests.sh`(DateTimeInput.java) 갱신.

### 검증
- JVM 단위 테스트 **1,610/1,610 통과** (`sh tests/run-tests.sh`, v0.1.1 1,538 + v0.1.2 72개 검사): `DateTimeInput` 날짜·시간 변환
  (요일 라벨·잘못된 값·윤년·`24:00`·자정 넘김·기본값·왕복), 피커 소스 계약(`DatePickerDialog`·`TimePickerDialog` 24시간·스피너 테마·
  남은 직접 입력 0건·값 보존·수명 정리), 전 화면 `[수정]` 버튼과 `수정 저장` 라벨, 라이트/야간 스타일·대비, 버전·권한 2개,
  6개 언어 README·CHANGELOG·릴리스 노트·SOURCES.
- 서명: 기존 PayCal 릴리스 키스토어, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`.
- `zipalign -c 4`·`apksigner verify`·`aapt dump badging`(versionCode 12 / versionName 0.1.2 / minSdk 28 / targetSdk 35 /
  native-code `arm64-v8a` `armeabi-v7a`), 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.2.apk` (**9,741,007 bytes**) SHA-256 `eadccb24b4380a60a4095244636edeb0bb54315d32253a1a32b0183d9440e9e9`, `PayCal-0.1.2.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: 달력·시/분 휠 스피너 렌더링·터치감, 다크 테마 피커 색, 360dp 좁은 화면 피커 버튼 배치, 검색·주별 목록 `[수정]` 터치.

## v0.1.1 — 2026-12-26

`versionCode 11`. **온디바이스 한글 OCR(Tesseract4Android 4.9.0 + tessdata_fast `kor`·`eng` 번들)** 과
**선택형 사용자 본인 Gemini API 키 OCR 모드**(기본 OFF, 키는 앱 전용 저장소에만)·OCR 결과의
확인 후 반영 흐름을 추가했습니다. 권한은 2개 그대로입니다.

### 새 기능
- **온디바이스 OCR (`LocalOcr`, `OcrSpec`)**: `[근무지 · 설정] → DOCUMENT SCAN`에서 사진을 붙이고 `[사진 글자 읽기 (기기 안)]`을 누르면
  Tesseract4Android 4.9.0(Tesseract 5.5.1 · Leptonica 1.85.0)과 공식 `tessdata_fast` `kor`(1,677,415 B)·`eng`(4,113,088 B) 모델이
  사진 속 글자를 읽습니다. 언어 데이터와 JNI 라이브러리(`arm64-v8a`·`armeabi-v7a`, 2 ABI × 4 `.so`)를 APK에 내장해 처음부터
  오프라인·무료이며 사진은 기기 밖으로 나가지 않습니다. 첫 사용 때 assets를 `filesDir/ocr/tessdata/`로 복사(크기 검증),
  `OcrSpec.ocrScale`(최대 3000px·작은 사진 2배)로 전처리, `OEM_LSTM_ONLY`·`PSM_AUTO`·`kor+eng`로 읽고 `recycle()`합니다.
  APK는 581,609 B → 9,736,911 B.
- **선택형 본인 Gemini API 키 OCR (`GeminiOcr`, `OcrPrefs`, 설정 `OCR` 카드)**: 비밀번호 입력칸으로 본인 Gemini API 키를
  입력·저장·삭제하고, 키가 저장된 경우에만 사진 인식 화면에 `[Gemini API로 읽기]`가 나타납니다. 누르면 사진을 Google
  서버로 보낸다는 확인 창을 거쳐 `gemini-2.5-flash`(`generativelanguage.googleapis.com`)로 전송합니다(키는
  `x-goog-api-key` 헤더로만, URL·본문·로그에 없음). 키는 앱 전용 `SharedPreferences`(`paycal_secret`)에만 저장하고
  백업 JSON·복원 검증·앱 정보·업데이트·로그·공유에 넣지 않으며 화면에는 끝 4자리만 표시합니다(`maskKey`·`redact`,
  입력칸은 저장 직후 비움·`setSaveEnabled(false)`). 앱 코드·저장소·APK에 하드코딩된 키 0건.
- **OCR → DocumentParser → 미리보기·수정 → 반영**: `OcrSpec.sanitizeOcrText`로 정리한 글자를 바로 `DocumentParser.parse`로
  넘겨 기존 불투명 미리보기·확인 다이얼로그에서 고친 뒤 `[반영]`을 눌러야 저장합니다. 파서가 못 찾으면 붙여넣기 편집
  창에 읽은 글자를 채웁니다. OCR 안내(`ocrStatus`)는 회전에도 유지하고 종료 시 실행기를 정리합니다.

### 변경
- 매니페스트 `versionCode 11` / `versionName 0.1.1`, `android:extractNativeLibs="true"`, `AppUpdater.USER_AGENT` `PayCal/0.1.1`.
- `AppFacts.PERMISSION_USES`의 `INTERNET` 설명을 "GitHub 최신 버전 확인 · 선택형 Gemini API OCR"로 갱신(권한 수 2개 그대로).
- 6개 언어 README·`docs/OCR_DECISION.md`(v0.1.1 구현 기록)·`docs/SOURCES.md`(9절 OCR 출처)·`THIRD_PARTY_NOTICES.md`(Tesseract4Android·tessdata_fast) 갱신.

### 검증
- JVM 단위 테스트 **1,538/1,538 통과** (`sh tests/run-tests.sh`, v0.1.0 1,496 + v0.1.1 42개 검사): 번들 `tessdata`·`classes.jar`
  크기/SHA-256 공식 일치, 2 ABI × 4 `.so`, `build.sh` 패키징, `ocrScale`·`sanitizeOcrText`, OCR 글자 → `DocumentParser`,
  Gemini 키 규칙·가림·`redact`·요청/응답/오류 파싱, 로컬 HTTP 왕복(키 헤더만·URL/본문 없음·키 없으면 미호출·서버 에코 가림),
  백업·앱 정보·업데이트·로그의 키 비참조, 저장소 하드코딩 키 0건, UI 소스 계약, 6개 언어 README·문서.
- 서명: 기존 PayCal 릴리스 키스토어, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`.
- `zipalign -c 4`·`apksigner verify`·`aapt dump badging`(versionCode 11 / versionName 0.1.1 / minSdk 28 / targetSdk 35 /
  native-code `arm64-v8a` `armeabi-v7a`), 권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만. APK 안 `assets/tessdata` 해시 일치·
  `lib/<abi>/*.so` 8개·`AIza…` 키 형태 0건.
- 릴리스 자산 `PayCal-0.1.1.apk` (**9,736,911 bytes**) SHA-256 `48b1860a0e360bf0187f5682dc8fc78f8c1013738121d0377a84802d4bb8e32f`,
  `PayCal-0.1.1.apk.sha256` (GitHub Releases `Latest`).
- 실기기 미검증: Tesseract 한글 인식 정확도·속도·메모리·네이티브 크래시, Gemini API 실호출(본인 키 필요), OCR 카드·진행 표시 렌더링.

## v0.1.0 — 2026-12-26

`versionCode 10`. 설정 탭 **앱 정보 카드**(`AppFacts`: 버전 `v0.1.0` · 권한 2개 · 저장된 근무지/근무/템플릿 수 한 줄 배지),
SAF 파일 저장 성공 안내를 EXPORT 카드에 유지(`exportNotice`), 그리고 `AppUpdater` HTML 주석·DOCTYPE·PI 건너뛰기·인용 속성 안 `>` 방어·
증분 선형 스캔·예산 조각 방어·`\u` 4자리 hex 엄격·`cleanupStaleApks` `PayCal-` 접두 보호, 종합 회귀 감사를 추가했습니다.

### 새 기능
- **설정 탭 앱 정보 카드 (`AppFacts`, `buildAppInfoCard`)**: `[근무지 · 설정]` 맨 아래 `ABOUT · 앱 정보` 구역에
  `v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 2개`처럼 **버전 · 권한(2개) · 저장된 기록 수**를 한 줄 배지로 보여 줍니다
  (360dp 좁은 화면에서는 줄바꿈). 아래에 `버전 v0.1.0 · 권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES`, 권한별 용도
  (`INTERNET(GitHub 최신 버전 확인) · REQUEST_INSTALL_PACKAGES(업데이트 설치 화면 열기)`), 저장된 기록 요약을 적습니다.
  `AppFacts`는 순수 Java이고 `PERMISSIONS`는 매니페스트 선언 순서와 테스트로 대조합니다.
- **SAF 파일 저장 성공 안내 유지 (`exportNotice`)**: JSON 백업·CSV 급여명세서 저장 뒤 토스트가 사라져도 `EXPORT · BACKUP` 카드 안
  초록 안내(`파일로 저장했습니다`)로 `…바이트 · 근무지 N개 · 근무 N건 · 템플릿 N개`(CSV는 `근무 N건 기준`)를 남깁니다.
  회전·재생성에도 유지(300자 상한)하고 복원으로 데이터가 바뀌면 지웁니다.

### 종합 회귀 감사 — 버그 수정 (재현 + 회귀 테스트)
- **`AppUpdater` HTML 주석·선언·처리 명령어**: `<!-- … -->` 안의 canonical 링크·`<!DOCTYPE …>`·`<?…?>` 안 링크를 태그로 오인하던 문제 →
  `htmlSkip`(스트림)·`htmlConstructEnd`(문자열)로 건너뜁니다(닫히지 않은 주석은 문서 끝까지).
- **`AppUpdater` 인용 속성 안 `>`**: `title="a>b"`가 요소를 일찍 끝내 canonical을 못 읽던 문제 → 요소 끝 `>`를 따옴표 바깥에서만
  찾습니다(`findElementEnd`, `elementQuoteAt`, `advanceCandidate`; 마커가 href 인용 안일 때 따옴표 상태를 이어 씀).
- **`AppUpdater` 적대적 비선형 스캔**: canonical 판정을 후보별 증분 상태(`stage`·`scanPos`·`quote`)로 선형화(1.5MB 태그 실행·2MB 주석·
  2MB 마커·인용 열린 `>` 반복 <2초). 예산 중단 조각 태그 방어를 전 컷·청크에서 재확인, peek 0바이트 재시도.
- **`\u` 4자리 hex 엄격 (`Json.isHex4`)**: `\u+041`·`\u-001`처럼 부호가 붙은 이스케이프를 거부(AppUpdater·Json 파서 모두).
- **`cleanupStaleApks` `PayCal-` 접두 보호**: `*.part`·`*.apk.sha256`이면 다른 앱 파일까지 지우던 문제 → `PayCal-` 접두 파일만 정리.
- **회귀 재확인**: exportedAt ISO-8601 오프셋·분수 초·최상위 전용·중첩 64/65, 짝 없는 서로게이트·DEL·U+FFFE/U+FFFF·BOM,
  삭제 근무지·월 경계 주·해 넘김 주휴·0원 달·목표 포화·윤년·5인 이상 주 45h·평일 16:00~02:00 가산, `rethemeOpenDialog`·SAF 잔류 정리·
  `onDestroy`·360~599dp·WCAG 30+7쌍, 6개 언어 README 구조·링크·v0.1.0 일치.
- `AppUpdater.USER_AGENT` `PayCal/0.1.0`, `versionCode 10` / `versionName 0.1.0`.

### 검증
- JVM 단위 테스트 **1,496/1,496 통과** (`sh tests/run-tests.sh`, v0.0.9 1,448 + v0.1.0 48개 검사).
- 서명: 기존 PayCal 릴리스 키스토어, APK Signature Scheme v3 전용(v1/v2 비활성), signer cert SHA-256
  `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`.
- `zipalign -c 4`·`apksigner verify`·`aapt dump badging`(versionCode 10 / versionName 0.1.0 / minSdk 28 / targetSdk 35),
  권한 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개만.
- 릴리스 자산 `PayCal-0.1.0.apk` (**581,609 bytes**) SHA-256 `e93400d8fd09bd8a15231c1f221dd8c0d568f883c4d4c5eb6f92c838b3ae8642`, `PayCal-0.1.0.apk.sha256` (GitHub Releases `Latest`).

## v0.0.9 — 2026-12-26

`versionCode 9`. 급여·통계 탭 근무 기록 검색의 **결과 합계 한 줄 배지(건수·시간·세전 추정액)** 와 2026/2027 최저임금 참고 캡션,
백업 JSON `exportedAt` 메타(ISO-8601 오프셋·초, 복원 요약 `내보낸 시각`, 기존 v1 백업 100% 호환), 그리고
`AppUpdater` canonical 요소 경계·`.sha256` 엄격 형식·심볼릭 링크 정리·`SingleFlight`, `PayStore`/`Json` U+FFFE·U+FFFF·DEL 정리와
`encode` 멱등, `ShiftSearch.haystack` 80자 상한 제거, `MainActivity` SAF 잔류 파일 정리·테마 전환 다이얼로그 초안 유지·
메모 초안 64KB 상한·`onDestroy` 리스너 분리의 최종 마감 감사를 추가했습니다.

### 새 기능
- **검색 결과 합계 한 줄 배지 (`ShiftSearch`)**: 급여·통계 `SEARCH` 구역에서 결과가 있으면
  `검색 결과 2건 · 12시간 · 세전 추정 123,840원 · 2일`처럼 **건수·시간·세전 추정액**을 배지(`tag`)로 보여 주고,
  아래에 `세전 추정 = 일치 근무의 시급×근무시간 + 5인 이상 가산(연장·야간·휴일), 주휴수당·식대·결근 차감 제외 · 최저임금 2026년 10,320원`
  한 줄 참고 캡션을 붙입니다(해 넘김 검색이면 `2026년 10,320원 · 2027년 10,700원`). 세전 추정액(`Result.estimatedGross`)은
  일치한 근무만 근무지·날짜로 묶어 `PayCalculator`의 날짜별 금액(기본급 + 5인 이상 가산)과 같은 식으로 계산하며,
  시급이 없는 삭제된 근무지 기록은 0원으로 봅니다. 결근은 0원·결근 건수로 따로 셉니다.
- **백업 JSON `exportedAt` 메타 보강 (`PayStore.exportedAtNow`/`exportedAtLabel`, `BackupValidator`)**:
  백업 `exportedAt`을 날짜만 적던 것을 ISO-8601 오프셋·초 형식(`2026-12-26T07:45:12+09:00`)으로 바꿨고,
  복원 검증 요약에 `내보낸 시각: 2026-12-26 07:45`를 보여 줍니다. 예전 v1 백업(날짜만 적힌 `2026-12-26`·`exportedAt` 없음·숫자 값)도
  그대로 검증·복원되며, `exportedAt`은 최상위 값만 읽습니다. `encode(data, exportedAt)`로 시각을 지정해 인코딩할 수 있습니다.

### 심층 최종 마감 감사 — 버그 수정 (재현 + 회귀 테스트)
- **`AppUpdater.tagFromHtml` canonical 요소 경계**: `href` 뒤에 `rel="canonical"`이 오면 `rel` 앞 300자를 되짚어
  바로 앞의 옛 릴리스 링크를 canonical로 고르던 문제(예: `<a href="…/v0.0.1">…<link href="…/v0.0.9" rel="canonical">` → v0.0.1) →
  canonical `rel`이 속한 요소의 `<`부터 `rel` 뒤 400자까지만 읽습니다(닫히지 않은 태그가 뒤의 링크를 끌어오지 않게 상한).
- **`AppUpdater.parseSha256Text` 엄격 형식**: 64자 hex로 시작하는데 구분자가 없는 줄(65자 이상 hex·`0x…`·`hex:파일`)을 조용히 건너뛰고
  다른 유효한 줄의 해시를 돌려주던 문제 → 깨진 해시 줄이 하나라도 있으면 거부합니다(파일 이름 안 64자 hex도 경계 없이 검사).
- **`AppUpdater.cleanupStaleApks` 심볼릭 링크**: `isFile()`이 링크를 따라가 링크 파일을 지우던 문제 → `Files.isSymbolicLink`면 건드리지 않습니다.
- **`SingleFlight` / `isDownloadInFlight()` 보호**: 한 번에 하나(`begin` 1회)·`adopt` 교체·`DELIVERING` 중 `adopt`·`take` 종료 상태를 테스트로 고정하고
  `UpdateCenter.cleanupStaleApks`의 다운로드 중 가드를 함께 확인했습니다.
- **`Json.quote`·`PayStore.cleanText`/`encode` U+FFFE·U+FFFF·DEL**: XML 1.0이 허용하지 않는 U+FFFE·U+FFFF와 DEL을 정리·이스케이프하고
  `encode`가 모든 글자 항목을 `cleanText`로 정리해 재인코딩 멱등을 유지합니다(SharedPreferences XML 손상으로 전체 기록을 잃는 위험 방지).
- **`ShiftSearch.haystack` 80자 상한 제거**: 검색 대상 글도 검색어 정리(`normalizeQuery`)를 거쳐 앞 80자 뒤의 메모·이름이 검색되지 않던 문제 →
  길이 제한 없는 `normalizeText`(NFC·소문자·공백 정리)로 정규화합니다.
- **`MainActivity` SAF 잔류 파일 정리**: `pending_export.txt`(급여 데이터 포함)를 `onCreate`(대기 중이 아니면)·`onResume`(대기 종류만 남고 결과가 오지 않으면 `clearPendingExport`)·
  `onDestroy`의 `isFinishing()`에서 정리합니다. 1.에서만 지우던 예전 규칙은 상태를 되살린 재생성에서 남은 파일을 놓쳤습니다.
- **`MainActivity.rethemeOpenDialog` 입력 초안**: 야간/주간 전환 때 JSON 붙여넣기·문서 글자 붙여넣기·빠른 복사 다이얼로그가 닫히며 입력을 잃던 문제 →
  입력칸 글자·날짜를 그대로 다시 띄웁니다(`openPasteRestoreDialog(prefill)`, `openPasteScanDialog(prefill, allowClipboard)`, `openQuickCopyDialog(source, initialDate)`).
- **`MainActivity` 회전 편집 초안·`onDestroy`**: 편집 입력 초안의 메모를 64KB(`MAX_DRAFT_CHARS`)로 제한해 거대 붙여넣기로 Bundle을 넘기지 않게 했고,
  `onDestroy`는 다이얼로그 닫힘 리스너를 먼저 떼어 종료 뒤콜백을 막고 `pendingSharedText`를 비웁니다.
- `AppUpdater.USER_AGENT` `PayCal/0.0.9`, `versionCode 9` / `versionName 0.0.9`.

### 검증
- JVM 단위 테스트 **1,448/1,448 통과** (`sh tests/run-tests.sh`, v0.0.8 1,380개 + v0.0.9 68개 검사).
  - 검색 세전 추정(휴일 10h 171,200·평일 연장 117,700·야간 64,200, `PayCalculator` 날짜별 금액과 일치, 삭제 근무지 0원,
    결근만 0원, 해 넘김 최저임금 `2026년 10,320원 · 2027년 10,700원`), haystack 80자 상한 제거·NFD 검색 유지,
    exportedAt(새 형식·예전 v1 날짜만·없음·숫자·중첩·decode→재인코딩 호환), canonical `rel` 뒤 `href`·400자 경계,
    `.sha256` 엄격 형식, 중첩 64/65·20,000, 심볼릭 링크 유지, SingleFlight 상태,
    U+FFFE·U+FFFF·DEL·BOM·12,000건 왕복 멱등, 삭제 근무지, 월 경계 주(11/30~12/6)·해 넘김 주(12/28~1/3),
    윤년 2028-02-29·급여일, 0분 달, 목표 Long.MAX_VALUE 포화, 5인 이상 45h·40h 경계·휴일+야간·스플릿·5인 미만,
    WeeklyAudit 제외+결근·null, PayStats 해 넘김, MainActivity SAF·테마 전환·onDestroy·회전 키 소스,
    360~599dp, WCAG 텍스트 30쌍·비텍스트 7쌍, 6개 언어 README 구조·전환 링크.
- 빌드: JDK 17 + Android SDK 35 build-tools 35.0.0, 순수 `aapt2` + `javac` + `d8` + `zipalign`.
- 서명: 기존 PayCal 릴리스 키스토어로 **APK Signature Scheme v3 전용** 서명
  (signer cert SHA-256 `AC:E3:65:E5:D0:D6:14:DA:51:16:E4:D5:36:9A:2E:E5:63:21:D5:F6:1A:27:5A:6A:19:F7:B7:9D:67:A0:64:70`, v1/v2 비활성).
- `zipalign -c 4` 통과 · `apksigner verify` 통과 · `aapt dump badging`: versionCode 9 / versionName 0.0.9 / minSdk 28 / targetSdk 35.
- 릴리스 자산 `PayCal-0.0.9.apk` / `PayCal-0.0.9.apk.sha256` (GitHub Releases `Latest`).
- 권한: `INTERNET`, `REQUEST_INSTALL_PACKAGES` **2개만** 유지.

## v0.0.8 — 2026-12-26

`versionCode 8`. 급여·통계 탭의 정산 월 근무 기록 빠른 검색(`ShiftSearch`, 근무지 이름·메모·날짜, 검색어 회전·재생성 보존),
백업·정산 파일 제안 이름에 날짜·시각(`PayCal-backup-YYYYMMDD-HHmm.json`, `PayCal-summary-YYYY-MM.csv`),
그리고 백업 최상위 멤버만 읽기·공백 뒤 BOM·짝 없는 서로게이트·12,000건 왕복, 업데이트 `.sha256` BOM·canonical 대소문자/속성 경계·
오래된/손상 APK 정리(`cleanupStaleApks`), 최근 6개월 연간 귀속·0원 달·목표 0원·연도 가중 최저임금, 야간/주간 전환 때 열린
다이얼로그 팔레트 즉시 재적용의 심층 감사를 추가했습니다.

### 새 기능
- **근무 기록 빠른 검색(`ShiftSearch.java`)**: 급여·통계 `SUMMARY`(최근 6개월 카드) 아래 `SEARCH` 구역에 검색 카드를 넣어 현재 정산 기간(정산 월)의
  근무를 근무지 이름·메모·날짜로 찾습니다. 정산 화면의 근무지 필터를 따르고 기간 밖 근무는 뺍니다. NFC·대소문자 무시·공백 낱말 AND(`카페 대타`),
  `결근` 검색, 삭제된 근무지는 `알 수 없는 근무지` 표시. 결과 줄 `12/7 (월) 09:00~15:00 · 6시간 · 대타 근무`을 누르면 그 날짜 상세가 열리고,
  위에 `검색 결과 2건 · 12시간 · 2일` 요약을 보여 줍니다. 검색어는 회전·재생성에도 유지(`shiftQuery`, 2,000자 상한)하며 입력할 때마다 카드 안 결과만
  다시 그립니다(`검색어 지우기` 포함).
- **파일 제안 이름에 날짜·시각(`PayStore.backupFileName`/`summaryFileName`)**: JSON 백업 `PayCal-backup-YYYYMMDD-HHmm.json`,
  CSV 급여명세서 `PayCal-summary-YYYY-MM.csv`(정산 월 기준).

### 심층 감사 — 버그 수정 (재현 + 회귀 테스트)
- **공백 뒤 BOM 백업 거부(`BackupValidator`, `Json.stripLeadingBom`)**: `" \uFEFF{...}"`처럼 공백 뒤에 BOM이 붙은 백업을 `PayStore.decode`는 읽는데
  검증은 `JSON 객체가 아닙니다`로 거부하던 문제 → 앞쪽 공백 사이 BOM을 함께 제거하는 `Json.stripLeadingBom`을 검증과 `.sha256` 해석이 함께 씁니다.
- **최상위 멤버만 읽기 확인**: `{"meta":{"app":"OtherApp","shifts":[…]}}` 중첩 객체의 app·shifts는 스키마·앱 확인에도 근무 목록에도 쓰지 않습니다
  (validator·decode 모두 최상위만 읽음). 짝 없는 서로게이트·제어문자 정리, 반쪽 이모지 U+FFFD 멱등 왕복, 12,000건 왕복을 회귀 테스트로 고정.
- **`AppUpdater.parseSha256Text` 개행 뒤 BOM**: `"\n\uFEFF<hex>  파일"`처럼 BOM 앞에 공백이 있으면 null을 돌려주던 문제 → `Json.stripLeadingBom`으로 정리합니다.
- **`AppUpdater` canonical 판정(`findCanonicalRel`)**: `REL="CANONICAL"`·`rel = "canonical"`·따옴표 없는 `rel=canonical` 인정,
  `data-rel="canonical"`·`rel="canonicalize"` 오인 제거(스트림 스캐너와 `tagFromHtml` 공용).
- **업데이트 APK 정리(`AppUpdater.cleanupStaleApks`, `UpdateCenter`)**: 대기 APK가 사라졌거나 이미 설치본·안전하지 않은 이름일 때 기록만 지우고
  옛 `PayCal-*.apk`·`.part`·`.apk.sha256`이 쌓이던 문제 → `cleanupStaleApks(dir, keepName)`로 정리(검증된 대기 APK만 유지).
  **기록된 SHA가 없거나 64자 hex가 아닌 대기 APK**를 검증 없이 설치 안내에 쓰던 문제 → 지우고 기록을 비웁니다. 다운로드 중에는 쓰고 있는 `.part`를
  지우지 않도록 `isDownloadInFlight()` 가드, 앱 시작(`onCreate`)에서도 정리.
- **`RecentMonths` 연간 기록 달 수**: 삭제된(등록되지 않은) 근무지의 근무까지 `기록 N개월`에 세던 문제 → 정산 계산과 같은 근무지만(등록된 근무지·필터,
  결근 포함) 셉니다.
- **`RecentMonths` 해 넘김 연간 누적**: 12월 마지막 주 주휴(예: 2026-12-28~31 → 66,048원)는 2027년 1월·연간에 붙는데, 그 해 날짜 근무가 없으면
  `2027년 누적 기록 없음`으로 보이던 모순 → `annualHasRecord()`로 금액이 있으면 `2027년 누적 실수령 66,048원 · 근무 0분 · 지난해 마지막 주 주휴 포함`.
- **`PayStats` 연도 가중 최저시급**: `r.workplaces`에 없는 근무지의 다음 해 근무까지 가중되어 2026년만 일한 사람이 `10,510원 · 98%`처럼 나오던 문제 →
  `r.workplaces`의 근무지만 가중합니다(`10,320원 · 100% · +0원`).
- **야간/주간 전환 때 열린 다이얼로그 즉시 재적용(`MainActivity.rethemeOpenDialog`)**: 닫기만 하던 것을 날짜 상세(같은 날짜)·근무 편집(입력칸 초안)·
  확인/안내(같은 문구·동작, `activeDialogRebuilder`)·근무지/템플릿 편집(같은 대상)은 새 팔레트로 다시 띄웁니다. 회전·글꼴 변경에는 유지.
- `AppUpdater.USER_AGENT` `PayCal/0.0.8`, `versionCode 8` / `versionName 0.0.8`.

### 품질·문서
- JVM 단위 테스트 **1,380/1,380 통과**(v0.0.7 1,295 + v0.0.8 85개 검사): ShiftSearch(NFC/NFD·대소문자·AND·날짜·결근·필터·기간 경계·삭제 근무지·빈 검색어·
  문구·5,000건 성능), 파일 이름 형식, 백업 중첩 meta/app/schema·공백 뒤 BOM·반쪽 이모지 정리 5개·12,000건 왕복, `.sha256` BOM·canonical 대소문자/속성 경계·
  `readHtmlTag` 1~24바이트 청크, `cleanupStaleApks`, RecentMonths 연간 귀속·0원 달·12개월 창, PayStats 가중, WeeklyAudit 시급 0원·제외·빈 기간,
  GoalProgress 목표 0원·음수, PaydayCountdown 2월 말일·윤년, MainActivity 검색/테마 전환/재생성/onDestroy 소스, 360~599dp·WCAG(`op_surface_high`), 6개 언어 README.
- `docs/releases/v0.0.8.md`, 6개 언어 README(v0.0.8·versionCode 8·`PayCal-0.0.8.apk`·1,380 검사·릴리스 노트 링크), 단색 배경·불투명 다이얼로그·권한 2개 규칙 유지.

## v0.0.7 — 2026-12-26

`versionCode 7`. 최근 6개월 급여·근무시간 비교와 연간 누적 미니 카드(`RecentMonths`), 근무지 적용 상태 한 줄 배지(`Workplace.statusBadges`),
그리고 업데이트 HTML 스캐너의 겹치는 접두·O(n) 링·긴 태그 수정, JSON 중첩 64 제한·StackOverflowError 방어, 빈 `.sha256` 파일 예외,
중복 id 8,000건 백업 디코드 O(n²) 수정, 최저임금 1원 미달 100% 모순 수정, 백업 왕복 멱등·최대 크기 경계·SAF 잔류 파일 정리의 심층 감사를 추가했습니다.

### 새 기능
- **최근 6개월 비교 · 연간 누적 미니 카드(`RecentMonths.java`)**: 급여·통계 `SUMMARY` 구역의 정산 요약 아래 작은 카드로 최근 6개월(정산 시작일·근무지 필터 그대로)의 달별 근무시간·실수령액과 직전 달 대비 증감(`+N원`/`-N원`), 월 평균·최고 달, 기준 연도 1/1~12/31 연간 누적(실수령·근무시간·기록 달 수)을 보여 줍니다.
  정산 내역 텍스트에는 `[최근 6개월 추이 · YYYY년 M월~M월]` 블록, CSV에는 `최근 6개월 비교` 표와 `YYYY년 누적` 행을 넣습니다.
- **근무지 적용 상태 배지(`Workplace.statusBadges`)**: `근무지별 집계` 각 행에 `3.3% 공제 · 5인 이상 · 주휴 적용`처럼 공제 방식·5인 이상 여부·주휴수당 적용 여부를 한 줄 배지로 표시합니다.

### 심층 감사 — 버그 수정 (재현 + 회귀 테스트)
- **`AppUpdater.readHtmlTag` 겹치는 접두**: 부분 일치 중 어긋나면 무조건 0/1로 되돌려 `/releases/releases/tag/v0.0.9` 같은 겹침 마커를 놓쳐 null을 돌려주던 문제 → KMP 실패 함수로 되돌아갑니다.
- **`readHtmlTag` O(n²) 제거**: 후보가 완성될 때마다 지금까지 읽은 전체 HTML을 복사해 canonical 요소를 확인하던 것을 최근 1024바이트 링만 보도록 바꿔, 2MB 페이지에 링크 후보가 8만 개가 넘어도 선형 시간에 끝납니다.
- **`readHtmlTag` 96자 초과 태그**: 96자에서 잘라 유효한 태그처럼 돌려주던 문제 → 초과 후보는 버립니다(`MAX_TAG_CHARS`, `tagFromReleaseLocation`도 같은 규칙).
- **href가 rel보다 앞선 canonical**: 후보 완성 글자 하나만 보던 탓에 `<link href="…/releases/tag/v1" rel="canonical">`의 rel을 보지 못하고 앞의 옛 링크를 고르던 문제 → 요소의 `>`까지(최대 400바이트) 읽은 뒤 canonical을 판정합니다.
- **`AppUpdater.parseReleaseJson` 중첩 제한**: 깊게 중첩된 JSON에서 `StackOverflowError`로 앱이 죽던 문제 → 중첩 64단계 제한(`MAX_JSON_DEPTH = 64`)과 `StackOverflowError` 방어.
- **`parseSha256Text("")` 예외**: 0바이트 `.sha256` 자산에서 `StringIndexOutOfBoundsException`이 나던 문제 → 빈 문자열은 null.
- **`PayStore.decode` 중복·빈 id O(n²)**: 2,000건 2.6초, 8,000건 3분 넘게 걸리던 `PayData.newId` 반복 스캔 → `IdAllocator`(HashSet+번호 이어 매기기)로 8,000건 약 10ms. `PayData.newId`도 HashSet 기반 선형으로 수정.
- **백업 왕복 멱등·시각 정규화**: `PayStore.encode`가 정규화되지 않은 자정 넘김 시각(`endMin < startMin`)을 그대로 써서 재백업과 달라지던 문제 → encode에서도 시작·종료를 정규화(`normalizeStartMin`/`normalizeEndMin`)해 왕복이 바이트까지 같습니다.
- **`PayStats` 최저임금 1원 미달 경계**: 평균 시급 10,319원이 반올림으로 `100% · -1원`처럼 모순 표시되던 문제 → 최저임금 미만이면 비율을 99%로 막습니다.
- **`MainActivity.onDestroy`**: `timerTick`만 지워 삭제 확인·지연 업데이트 등 `main`에 대기 중인 다른 콜백이 Activity를 붙잡던 것 → `removeCallbacksAndMessages(null)`·`deferredUpdateDialog = null`.
- **SAF 대기 파일(`cacheDir/pending_export.txt`) 정리**: 저장 선택창을 열지 못하면 방금 캐시에 둔 파일을 즉시 지우고, SAF 흐름 없이 새로 시작되면(`state == null`) 지난번에 남은 대기 파일을 정리합니다.
- `AppUpdater.USER_AGENT` `PayCal/0.0.7`, `versionCode 7` / `versionName 0.0.7`.

### 품질·문서
- JVM 단위 테스트 **1,295/1,295 통과**(v0.0.6 1,237 + v0.0.7 58개 검사): readHtmlTag 1~48바이트 청크·겹침·href 뒤 rel canonical·96자 상한·2MB 밀집 선형 시간, parseReleaseJson 64/65·20만 단계, sha256 빈 파일·엄격 형식, 중복 id 8,000건·빈 id·newId 12,000건, 최대 크기 자기 백업(12,000건) 왕복·문자 2,000,000 / 바이트 4MB 경계, 중첩 64 경계, ShiftPlanner 5,000건 성능, 윤년 2/29·해 넘김 신정 5인 이상·스플릿 결근 2종·휴일+야간 중복 가산·최저임금 10,319/10,320/10,321 경계, RecentMonths 6개월·연간·시작일 25·필터·범위, 텍스트/CSV 블록, 상태 배지, onDestroy/재생성 보존/SAF 복구 소스, 360~599dp 카드 글자 폭, WCAG 추가 쌍, 6개 언어 README 구조·링크.
- `docs/releases/v0.0.7.md`, 6개 언어 README(v0.0.7·versionCode 7·`PayCal-0.0.7.apk`·1,295 검사·릴리스 노트 링크), 단색 배경·불투명 다이얼로그·권한 2개 규칙 유지.

## v0.0.6 — 2026-12-26

`versionCode 6`. 날짜 상세의 템플릿 1탭 등록 정돈(`ShiftPlanner.addTemplate`), 백업·복원 결과 상세 요약 카드
(`BackupValidator.Result.summaryText`), 월간 주휴 합계 배지(`WeeklyAudit.Summary.totalsLine`), 그리고 업데이트 HTML 바이트
증분 스캐너(`AppUpdater.readHtmlTag`)·prerelease/draft 거부·윤년/급여일 경계·5인 이상 중복 가산·SAF 저장 안전성·
대량 5,000건 백업·문서 파서 형식의 심층 감사와 회귀 테스트를 추가했습니다.

### 새 기능
- **템플릿 1탭 등록 정돈(`ShiftPlanner.addTemplate`)**: 날짜 상세 카드에 `이 날에 템플릿으로 바로 추가` 칩 줄을 넣어 고른 날짜에 템플릿을 한 번에 추가합니다.
  같은 날·근무지·시각의 근무가 이미 있으면 `DUPLICATE`로 건너뛰어 연타로 같은 근무가 두 건 생기던 문제를 없앴고, 템플릿에 근무지가 없으면 선택 근무지 → 첫 근무지 순으로 씁니다.
  달력 `QUICK ADD`의 템플릿 칩도 같은 규칙을 쓰고, 새 id 생성은 HashSet 기반으로 바꿔 대량 데이터에서도 빠릅니다.
- **백업·복원 결과 상세 요약 카드(`BackupValidator.Result.summaryText`)**: 복원 완료 후 근무지·근무·템플릿 수, 건너뜀(객체 아님·날짜 잘못됨),
  보정(중복 id 새 id·제어문자/반쪽 이모지 정리·범위 밖 시각·범위 밖 숫자·BOM 제거), 참고(등록되지 않은 근무지·기본값 추가)를
  한 카드로 보여 줍니다. 파일 저장 후에는 바이트 수와 건수를 토스트로 알려 줍니다.
- **월간 주휴 합계 배지(`WeeklyAudit.Summary.totalsLine`)**: `WEEKLY ALLOWANCE` 맨 위에 `받은 주휴 합계 82,560원 · 놓친 주휴 33,024원 · 더 일하면 최대 +30,960원`
  한 줄 배지, 정산 텍스트 `[주별 주휴]` 아래 같은 줄, 달력 주별 칩에 기회와 놓친 주휴를 함께 표시합니다.

### 심층 감사 — 버그 수정 (재현 + 회귀 테스트)
- **`AppUpdater.readHtmlTag` 바이트 증분 스캐너(신규)**: 200 HTML 폴백이 2MB 상한에서 자른 뒤 태그를 찾다가
  상한이 `/releases/tag/v0.0.9` 한가운데면 `v0.0.` 같은 잘린 태그를 돌려주던 문제 수정. 바이트를 읽는 대로
  마커(`/releases/tag/`) 일치 상태를 이어 가며 1바이트·8KB 어떤 청크에서도 같은 결과를 내고, 상한에서 잘린 후보는 버립니다.
  `rel="canonical"`(속성 순서 무관)을 우선하고 `tagFromHtml(html, truncatedAtEnd)`도 끝에서 잘린 후보를 건너뜁니다.
- **prerelease·draft 거부**: `ReleaseInfo.isStable()`을 더해 API 응답이 `prerelease:true`·`draft:true`면 업데이트 안내에 쓰지 않고
  웹 리다이렉트 대체 경로로 넘어갑니다. `fallbackRelease`도 `v0.0.7-beta.1` 같은 프리릴리스 태그와 200 HTML의 프리릴리스 canonical 태그를 거부합니다.
- **`pendingState` 보강**: 호출자의 `validName`과 별개로 `isSafeApkName`을 다시 확인해 경로가 섞인 이름·다른 접두사는 항상 `PENDING_CLEAR`.
- **`WeeklyAudit.Week.hint()` 선택 규칙**: `opportunity`·`forfeited`를 따로 비교해 30,960원 기회보다 100원 누수를 먼저 고를 수 있던 문제 → 두 금액의 합으로 비교(같으면 부족 시간이 적은 쪽).
- **결근 날짜 수(`WeekWorkplace.absentDays`)**: 하루 스플릿 근무 두 건을 모두 결근 처리해도 `결근 1일`로 표시합니다.
- **SAF 파일 저장 안전성(`MainActivity`)**: 내보낼 CSV·JSON을 상태 Bundle이 아닌 `cacheDir/pending_export.txt`에 두고 Bundle에는 종류만 남깁니다
  (5,000건 JSON 660KB를 Bundle에 넣으면 TransactionTooLarge 위험). 대기 글을 잃으면 조용히 건너뛰지 않고 실패를 알리고, 저장 후 파일을 지웁니다.
  파일 스트림이면 `getFD().sync()`로 마무리를 보장하고, 저장 결과(바이트·건수)를 알려 줍니다.
- **`DocumentParser`**: `시업 09:00 종업 18:00` · `출근시간 09:00 / 퇴근시간 17:30` · `근무시작 09:00 근무종료 18:00`(자정 넘김 포함) 형식,
  사업장명 꼬리의 파이프(`|`) 구분자, `월 급여액:` 라벨을 처리합니다.
- `AppUpdater.USER_AGENT` `PayCal/0.0.6`, `versionCode 6` / `versionName 0.0.6`.

### 품질·문서
- JVM 단위 테스트 **1,237/1,237 통과**(v0.0.5 1,141 + v0.0.6 96개 검사): `readHtmlTag` 청크 13종·상한 잘림, prerelease/draft 거부(로컬 HTTP),
  `pendingState`, 윤년 2월 정산·월말 31→28/29 급여일 클램프·해 넘김 주휴 경계·5인 이상 중복 가산 7종, `PayStats` 해 넘김 가중,
  5,000건 왕복 성능·검증, 복원 요약 카운트·문구, 계약서 시각 형식·오탐 방지·10만 자 경계, 360~599dp 글자폭·WCAG 추가 쌍,
  6개 언어 README.
- `docs/releases/v0.0.6.md`, 6개 언어 README(v0.0.6·versionCode 6·`PayCal-0.0.6.apk`·1,237 검사·릴리스 노트 링크), 단색 배경·불투명 다이얼로그·권한 2개 규칙 유지.

## v0.0.5 — 2026-12-26

`versionCode 5`. 주별 주휴수당 브레이크다운·누수 점검(`WeeklyAudit`), 달력 날짜 길게 누르기 빠른 복사,
그리고 통계 필터·주휴 경계·백업/JSON·문서 파서·업데이트(SemVer 프리릴리스·SHA-256)·MainActivity 다이얼로그/재생성의
심층 감사와 회귀 테스트를 추가했습니다.

### 새 기능
- **주별 주휴수당 브레이크다운·누수 점검(`WeeklyAudit.java`)**: 정산 기간의 월~일 한 주씩 ① 주휴를 받은 주,
  ② 15시간까지 몇 분이 부족한지와 그 근무지에서 **더 일하면 받을 주휴수당**(예: `14시간 54분 · 15시간까지 6분 부족 ·
  주휴 기회 30,960원`), ③ **결근으로 놓친 주휴**(예: 16시간 개근이면 받았을 33,024원), ④ **주휴 제외 설정으로
  놓친 주휴**(20시간이면 41,280원), ⑤ 시급 0원, ⑥ 근무 없는 주를 사유·행동 안내 문장으로 보여 줍니다.
  - 급여·통계 `WEEKLY ALLOWANCE` 카드 맨 위 `주휴 누수 점검` 안내 상자(요약 headline + 주별 불릿)·표 아래 주차별 사유,
    달력 `WEEKS` 주별 칩(부족 시간·`더 일하면 +N원`·`놓친 주휴 N원`)과 월 누수 요약 줄, 정산 텍스트 `[주별 주휴]` 블록,
    CSV 주차별 표의 `판정` 열에 반영했습니다.
  - 한 주에 근무지가 여럿이면 기회 금액은 **합산하지 않고 가장 가까운 근무지 하나**로 셉니다(예: A 7h·B 7h → 32,100원).
  - **근무 없는 주를 "개근 X"(빨강)로 표시하던 문제**: `WeekSummary.anyShift` 추가, 15h·개근 칸을 `—`로 표시합니다.
    주휴 제외 설정으로 O/X는 다 맞는데 0원인 주에도 이제 `주휴 제외 설정` 사유가 붙습니다.
- **달력 날짜 길게 누르기 → 다른 날로 빠른 복사(`ShiftPlanner.copyDay`, `MainActivity.openQuickCopyDialog`)**:
  근무가 있는 날짜를 길게 누르면 그날 근무 전부(근무지·시각·휴게·결근·메모)를 내일·모레·3일 후·다음 주 같은 요일·
  2주 후 빠른 칩이나 날짜 입력으로 고른 날에 복사합니다. 새 id를 주고, 같은 날·근무지·시각의 근무가 이미 있으면 건너뜁니다.
  `copySameWeekdayLastWeek`도 같은 복사 로직을 재사용합니다.

### 심층 감사 — 버그 수정 (재현 + 회귀 테스트)
- **통계 요약 필터 불일치(`PayStats`)**: 근무지 필터를 넘기면 평균 시급·근무시간·최저임금은 필터 기준으로 계산되는데
  **주휴수당 비중(gross/weeklyAllowance)만 r 전체 기준**으로 계산되던 문제 → 세전·주휴수당·비중까지 같은 필터 기준으로 합산합니다.
- **주차 합계 주휴수당 int 오버플로우(`WeekSummary.allowance`)**: 근무지 30곳 × 주 40시간 × 상한 시급 1천만 원이면
  주차 합계(24억)가 int를 넘어 음수가 되던 문제 → `long`으로 변경.
- **프리릴리스 SemVer 문자열 비교(`AppUpdater.compareVersions`)**: `1.0.0-beta.10`이 `beta.2`보다 작게,
  `alpha.beta`가 `alpha.1`보다 작게 비교되던 문제 → SemVer 2.0.0 §11 규칙(점 구분·숫자 식별자 수 비교·숫자 < 문자·짧은 쪽 먼저·
  빌드 메타데이터 무시)으로 수정.
- **SHA-256 파일 엄격 검증(`AppUpdater.parseSha256Text`/`parseSha256File`)**: `.sha256` 본문에서 첫 64-hex 토큰만
  뽑던 것을 sha256sum 형식 줄만 허용(63/65자 거부, 서로 다른 두 해시 거부, 글 사이·파일 이름 자리의 다른 해시 거부)으로 바꿨습니다.
- **200 HTML 업데이트 폴백**: `tagFromHtml`이 본문 앞쪽의 다른 릴리스 링크를 먼저 집지 않도록 canonical 링크를 우선하고,
  512KB를 넘는 HTML(최대 2MB, `MAX_HTML_BYTES`)에서도 태그를 찾는 회귀 테스트를 추가했습니다.
- **깊게 중첩된 JSON(`Json.Parser`)**: `[[[[…` 수천 단계로 `StackOverflowError`가 나 백업 복원이 죽던 문제 → 깊이 상한 64단계
  (`JSON 중첩이 너무 깊습니다`)로 거부하고 거대 배열(20,000개 항목)도 예외 없이 경고합니다.
- **제어문자·깨진 UTF-8(`PayStore.cleanText`, `Json.quote`)**: NUL·제어문자·DEL은 SharedPreferences XML을 깨뜨려
  재시작 때 전체 데이터가 기본값으로 초기화될 수 있어, 복원 문자열에서 탭·줄바꿈만 남기고 제거하며, 짝 없는 서로게이트(반쪽 이모지)는
  U+FFFD로 바꿉니다. 백업 검증은 정리한 글자 수를 경고합니다.
- **중복 id 왕복 무결성(`PayStore.decode`)**: 같은 id의 근무지·근무·템플릿이 있으면 첫 항목만 id를 유지하고 나머지는 새 id를 주며,
  검증 경고에 그 사실을 적습니다.
- **자정 넘김 종료<시작 백업**: `startMin 1320, endMin 120`처럼 종료가 시작보다 작게 저장된 근무를 1분짜리로 보정하던 문제 →
  +1440을 더해 22:00~익일 02:00(240분)으로 읽습니다. 범위 밖 시작·종료 시각도 경고 후 보정합니다.
- **MainActivity 다이얼로그·수명**
  - 다이얼로그를 한 번에 하나만 유지합니다(`activateDialog`). 빠른 두 번 누르기·자동 업데이트 팝업이 겹쳐 쌓이지 않고,
    자동 업데이트 안내는 다른 다이얼로그가 닫힌 뒤로 미뤄 띄웁니다(`deferredUpdateDialog`).
  - `onDestroy`에서 타이머 콜백을 제거하고 떠 있는 다이얼로그를 닫아 창 누수(WindowLeaked)를 막습니다. 타이머 틱도 `alive()` 가드.
  - 야간/주간 모드가 바뀌면 낡은 색의 다이얼로그를 닫고 새 테마로 다시 그립니다(회전·글꼴 변경에는 닫지 않음).
  - 재생성 시 열어 둔 **날짜 상세(선택일)**와 **근무 편집 입력칸**(근무지·날짜·시작·종료·휴게·결근·메모)을 그대로 되살립니다.
  - 복원한 근무지 필터가 사라졌으면 초기화하고, 숫자 입력이 int를 넘으면 0으로 잠기지 않고 상한으로 포화시켜 검증에 걸리게 합니다.
  - 근무지 저장 시 시급·식대·결근 차감·월 목표를 `PayStore` 상한과 같게 자릅니다(저장값과 재시작 후 값 불일치 방지).
- **문서 파서·클립보드(`DocumentParser`, `ScanIntake`)**: 100,000자 경계와 배너 90자 자르기가 이모지(서로게이트 쌍)를
  반으로 잘라 깨진 글자를 만들던 문제 수정, 사업장명 양끝 따옴표·괄호(`'○○카페'`, 「행복마트」) 제거.
- **WCAG·좁은 달력**: 글자 색 10종 × 배경 5종(라이트·다크) 전 조합 ≥ 4.5:1, 톤 컨테이너 9쌍 ≥ 4.5:1, 비텍스트 6쌍 ≥ 3:1,
  360~599dp 전 구간 달력 칸 내용폭 ≥ 40dp·공휴일/칩 글자/날짜 원이 칸 안에 들어옴을 회귀 테스트로 고정.
- `AppUpdater.USER_AGENT` `PayCal/0.0.5`, `versionCode 5` / `versionName 0.0.5`.

### 품질·문서
- JVM 단위 테스트 **1,141/1,141 통과** (v0.0.4 1,009 + v0.0.5 132개 검사): WeeklyAudit 전 상태·기회/누수 합산 규칙·해 넘김 5주·
  결근+지각 조합·15시간 899/900분 경계·24억 long 합계, PayStats 필터, copyDay, JSON 중첩/제어문자/중복 id/자정 넘김/거대 배열,
  DocumentParser·ScanIntake 이모지, SemVer·SHA-256 엄격 검증·800KB HTML 폴백(로컬 HTTP 서버), WCAG 100쌍, 360~599dp 달력,
  6개 언어 README 버전·링크.
- 6개 언어 README·`docs/releases/v0.0.5.md`·이 CHANGELOG를 v0.0.5 내용으로 갱신, 권한 2개·단색 배경·불투명 다이얼로그 규칙 유지.

## v0.0.4 — 2026-12-26

`versionCode 4`. JSON 백업·복원 사전 검증(상세 거부 사유), 근무지 필터별 통계 요약(평균 시급·주휴수당 비중·
최저임금 대비), 그리고 스플릿·자정 넘김·경계 주·해 넘김·공제·문서 파서·CSV·업데이트·WCAG 대비의 심층 감사와
회귀 테스트를 추가했습니다.

### 새 기능
- **JSON 백업 복원 사전 검증(`BackupValidator.java`)**: 복원하기 전에 ① 비어 있음/JSON 객체 아님,
  ② 문자 2,000,000자 또는 UTF-8 4MB 초과, ③ UTF-8 BOM(제거 후 읽고 경고), ④ JSON 문법 오류 —
  **몇 번째 줄·몇 번째 칸**인지, ⑤ schema 없음 / `paycal.v1`이 아님(새 버전 백업이면 앱 업데이트 안내) /
  app이 PayCal이 아님, ⑥ workplaces·shifts·templates가 배열이 아님을 검사해 상세 사유를 보여 줍니다.
  객체가 아닌 항목·날짜가 잘못된 근무(복원에서 빠짐)·없는 근무지를 가리키는 근무·중복 id·허용 범위를
  벗어난 숫자(시급 최대 10,000,000원, 식대·결근 차감 최대 100,000,000원, 월 목표 최대 1,000,000,000원)는
  경고 후 보정합니다. 붙여넣기 복원은 다이얼로그 안에 오류를 표시하고, 파일 복원은 불투명 안내 창을 띄우며,
  경고가 있으면 복원 뒤 `백업 복원 완료 · 확인할 내용` 창으로 알립니다.
- **근무지 필터별 통계 요약(`PayStats.java`)**: 급여·통계 `SUMMARY` 카드에 선택한 정산 기간·근무지 필터 기준
  **평균 시급**(실제 근무시간 가중), **주휴수당 비중**(세전 합계 대비, 소수 첫째 자리), **최저임금 대비**
  (연도별 최저시급을 근무시간으로 가중; 해를 넘기면 2026년 10,320원·2027년 10,700원 가중), **총 근무시간**을
  표시합니다. 정산 내역 텍스트(`[통계]` 줄)에도 포함됩니다.

### 심층 감사 — 버그 수정 (재현 + 회귀 테스트)
- **목표 진행률 오버플로우(중요)**: `GoalProgress.percent()`가 `net × 100`을 long으로 계산해 실수령액이
  약 9.2×10¹⁶ 이상이면 `-100%`·막대 0%가 되던 버그 → BigInteger로 정확히 계산하고 int 상한에서 멈춥니다.
  `totalGoal` 합계도 long을 넘으면 `Long.MAX_VALUE`에서 포화합니다.
- **CSV 수식 주입·줄바꿈**: `\r`·`\n`으로 시작하는 셀(`" =1+1"`로 바뀌어 `'`가 빠지던 문제)과
  앞 공백 뒤 `=`가 오는 셀도 `'`를 붙입니다(`PayStore.startsLikeFormula`). 줄바꿈은 공백으로 뭉개지 않고
  RFC 4180대로 따옴표 안에 보존합니다.
- **UTF-8 BOM JSON**: `Json.parse`/`PayStore.decode`가 BOM에서 "숫자가 아닙니다 (0)"로 실패하던 문제 →
  BOM을 공백처럼 건너뛰고 `stripBom`으로 먼저 제거합니다. `Json.ParseException`으로 줄·칸을 함께 안내합니다.
- **휴게시간이 총 근무시간 이상**: `BreakRule`이 `hint(480, 600)`을 "기준 충족"으로 안내하던 문제 →
  `breakExceedsSpan` 추가, "실제 근무가 0분으로 계산됩니다" 경고로 바꾸고 편집 화면 경고 색도 `warning()` 기준으로.
- **시작=종료 근무**: `Shift.spanMinutes()`가 같음(`end == start`)에도 +1440을 더해 24시간으로 계산하던 문제 →
  0분·야간 0분·표시 `09:00~09:00`(종료<시작만 자정 넘김).
- **200 HTML 업데이트 확인 폴백**: `tagFromReleaseLocation`이 남은 글자 전체가 태그 글자여야 한다고 요구해
  HTML anchor(`.../releases/tag/v0.0.4">`)에서 null을 돌려주던 문제 → 첫 허용되지 않는 글자에서 끊고
  `tagFromHtml`로 canonical/anchor 링크를 찾습니다.
- **손상된 업데이트 APK 삭제**: `UpdateCenter.pendingApk`가 캐시된 APK의 SHA-256을 다운로드 때 기록한 값과
  대조해 불일치(손상·변조)면 파일을 삭제하고 pending 키를 지웁니다(`AppUpdater.fileMatchesSha256`).
- **문서 파서 오탐·거대 텍스트**: `근무지 주소: ...`를 이름 `주소`로, `근무지 근무요일: ...`을 `근무요일`로,
  `(근무지) ○○편의점`을 `) ○○편의점`으로 읽던 오탐 수정(라벨 인접 공백은 수평 공백만, 라벨 주변 괄호 허용,
  항목 이름 거부 목록). 글자는 `MAX_TEXT_CHARS = 100,000`자까지만 분석하고 참고 안내를 남기며
  `ScanIntake`도 같은 상한을 씁니다(예전에는 200,000자까지 파싱에 넘김).
- **WCAG 2.2 비텍스트 대비 3:1**: 다크 `op_choice_stroke` #5A6A80→#64758C(2.90→3.40 on choice_fill),
  라이트 `op_slider_track` #8C9DB1→#6E8096(2.42→3.53 on choice_fill), 다크 `op_slider_track`
  #55657A→#667790(2.69→3.51). 라이트 `cal_sunday`/`cal_holiday_text` #D32F2F→#C62828
  (op_surface_high 위 4.32→4.88).
- `AppUpdater.USER_AGENT` `PayCal/0.0.4`, `versionCode 4` / `versionName 0.0.4`.

### 품질·문서
- JVM 단위 테스트 **1,009/1,009 통과** (v0.0.3 823 + v0.0.4 186개 검사). 로컬 HTTP 테스트 서버로
  403→302 폴백, API 200 비JSON→웹 200 HTML 폴백, 다운로드 리다이렉트·200 HTML 거부를 검증했습니다.
- 6개 언어 README·`docs/releases/v0.0.4.md`·이 CHANGELOG를 v0.0.4 내용으로 갱신, 권한 2개·단색 배경·
  불투명 다이얼로그 규칙 유지.

## v0.0.3 — 2026-12-26

`versionCode 3`. 월 목표 급여 진행률 막대, 정산 내역 텍스트·CSV 공유, 휴게시간 자동 제안 도우미,
문서 파서 보강과 식대·업데이트 확인·대비·좁은 달력 버그 수정.

### 새 기능 (벤치마크 반영)
- **월 목표 실수령액 진행률 막대**(`GoalProgress.java`): 근무지 설정에 `월 목표 실수령액`을 넣으면 달력 요약과
  급여·통계 요약에 막대(달성 전 파랑 / 달성 후 초록)와 `목표 2,000,000원 중 67% · 650,000원 남음`,
  달성 시 `목표 … 달성 (112%) · +240,000원`을 표시. 전체 보기에서는 목표가 있는 근무지 합산, 필터 시 해당 근무지 목표.
- **정산 내역 텍스트·CSV 공유**: `[정산 내역 텍스트 복사]` `[정산 내역 텍스트 공유]` `[CSV 급여명세서 공유]`
  (`ACTION_SEND text/plain`, 추가 권한 없음). `PayStore.exportSummaryText` 신규.
- **휴게시간 자동 제안 도우미**(`BreakRule.java`, 근로기준법 제54조): 4시간 이상 30분·8시간 이상 60분을 안내하고
  `[권장 휴게 N분 넣기]`로 입력칸을 채움. 법정 최소보다 짧으면 경고 색 안내(저장은 막지 않음). 근무 편집·템플릿 편집에 적용.
- **공제 10원 미만 절사 안내**: 금액 상세 카드와 CSV에 `항목별 원 단위 버림 후 10원 미만 절사` 문구 표시.

### 문서 파서 보강 (`DocumentParser`)
- 라벨 없는 요일 범위·목록(`월~금 09:00~18:00 (휴게 1시간)`, `화,목 17:30~23:00`, `월요일, 화요일`),
  `(근무요일) 월~금` 같은 괄호 라벨.
- `휴게시간은 12:00~13:00` 같은 휴게 시간대 → 휴게시간으로 읽고, 근무 시간 파싱에서는 마스킹해 오인 방지.
- `급여 지급일: 2027년 1월 10일`, 쉼표 없는 `시급 10700원`, `2027.01.01 ~ 2027.12.31` 날짜 범위.
- `2026년 12월~2027년 1월`·`1월~3월`은 요일로 읽지 않음.

### 버그 수정
- **새벽 근무 야간수당 누락(중요)**: `Shift.nightOverlap`이 야간 창을 `day=0`(그날 22:00~다음 날 06:00)부터만 확인해
  `00:00~06:00`, `05:00~06:00` 같은 새벽 시간의 야간 가산이 0분으로 빠지던 버그 → 전날 밤 창(`day=-1`)부터 포함.
  (예: 05:00~09:00 → 야간 60분, 00:00~06:00 → 360분·가산 32,100원, 22:00~06:00 → 480분 유지)
- **결근 차감 이중 계산**: 같은 날 스플릿 근무 두 건을 모두 결근 처리하면 차감이 2일분 되던 버그 → 결근 날짜 수(`absentDays`) 기준.
- **시작=종료 입력**: 시작과 종료를 같게 넣으면 자정 넘김으로 바꿔 24시간 근무로 저장되던 입력을 안내하고 막음(근무·템플릿 편집).
- **식대 이중 계산**: 같은 날 스플릿 근무 2건이면 1일분만 줄 식대가 2일분으로 계산되던 버그 → 출근 날짜 수(`t.workedDays`) 기준.
- **실행 시 자동 업데이트 확인**: 화면 문구(“하루 한 번 자동으로 확인”)와 달리 2분 뒤부터 앱을 열 때마다 GitHub API를
  호출하던 문제 → 성공 후 24시간(`CHECK_INTERVAL_MS`) 유지, 실패 후 15분(`FAILED_RETRY_MS`) 재시도.
- **WCAG 대비**: 라이트 `op_text_muted` #667180→#5C6776(4.30→4.99 on surface_high), 다크 #8591A2→#93A0B1
  (3.80→4.58 on primary_container). `Palette.contrastRatio` 추가, 핵심 색 쌍 전부 ≥ 4.5:1 테스트.
- **380~412dp 달력**: 공휴일 이름 최대폭이 칸 내용폭보다 넓던 구간 수정(`NarrowLayout.calendarHolidayMaxWidthDp`).
- **재생성 시 상태 보존**: 파일 저장창(SAF) 중 화면이 재생성되면 `pendingCsvText`·`pendingJsonText`를 잃던 문제 → 인스턴스 상태 저장.
- **CSV 수식 주입**: `=`·`+`·`-`·`@`로 시작하는 글자 셀 앞에 `'`를 붙임.
- `AppUpdater.USER_AGENT` 0.0.3, `versionCode 3` / `versionName 0.0.3`.

### 품질
- JVM 단위 테스트 **823/823 통과** (v0.0.2 622개 + v0.0.3 201개 검사).
- 6개 언어 README·`docs/releases/v0.0.3.md`·`docs/SOURCES.md` 갱신, 권한 2개·단색 배경·불투명 다이얼로그 규칙 유지.

## v0.0.2 — 2026-12-26

`versionCode 2`. OCR 엔진 없이 **기기 기본 글자 추출 → 클립보드 자동 감지 / 텍스트 공유 → 1탭 파싱**,
정산 경계에서도 법대로 온전한 주로 계산하는 주휴·주 40시간, 달력 UX 개선, 문서 파서·삭제 UX 버그 수정.

### 문서 자동 기입 — OCR 솔직하게 다시 정리
- **앱 내 OCR 엔진은 넣지 않았습니다.** ML Kit 한국어 번들(전이 의존성 98개·AndroidX/Play Services/Firebase,
  Play Services 없는 기기 제약)과 Tesseract4Android(AAR 12.8 MB + 한국어 모델 1.7 MB fast)를 검토하고
  순수 `javac/d8` 빌드·최소 권한·오프라인 조건을 위해 채택하지 않았습니다(`docs/OCR_DECISION.md`).
  앱 안의 "v0.0.2에서 OCR 연결" 예고 문구를 없애고 사실대로 안내합니다.
- **사진에서 글자 복사 안내** 다이얼로그: 갤럭시 텍스트 추출·OPPO/ColorOS 스마트 텍스트·Google 렌즈·
  아이폰 라이브 텍스트로 복사하는 4단계.
- **클립보드 자동 감지**: PayCal로 돌아오면 파서 결과 2개 이상 항목인 문서 글자를 `ScanIntake`가 감지해
  요약 배너 + `[복사한 글자로 자동 기입]`을 표시. 인사말·한 항목만 있는 글은 무시.
- **텍스트 공유 인텐트**(`ACTION_SEND text/plain`): 다른 앱에서 공유 → PayCal을 고르면 붙여넣기 창이
  바로 열림. 추가 권한 없음(여전히 `INTERNET`, `REQUEST_INSTALL_PACKAGES` 2개).
- **문서 파서 강화**: OCR 오인 `O/o→0`, `I/l/|→1`, `10, 320` 콤마 공백, `원` 누락, 탭·줄바꿈,
  `2027년 최저시급 10,700원` 안내 문구를 시급으로 오인하지 않기, `정산 기간: 매월 25일~...`,
  `근무요일: 월~금 09:00~15:00` 같은 한 줄 표기.
- 확인 창에 **급여 지급일(1~31)** 입력 추가, 명세서 식대가 월 합계일 수 있다는 확인 안내.

### 계산 정확성 — 주휴·연장 경계 수정 (중요)
- **월~일 온전한 한 주로 주휴·주 40시간 판정**: 정산 시작일(1~28일)이 25일이어도 12/21~12/27 같은 주를
  잘라 세지 않습니다. 그 주 전체 근무로 15시간·개근·주 40시간을 판정하고, **일요일이 속한 정산 기간에
  한 번만** 반영해 두 기간의 중복·누락을 막았습니다. 기간 밖 근무는 주휴·주 40시간 판정에만 쓰고
  기본급에는 넣지 않습니다(시급노트와 같은 기준).
- **해를 넘는 정산 기간 안내**: 2026-12-25~2027-01-24처럼 2026·2027년에 걸치면 두 해 최저시급
  (10,320원 / 10,700원)을 함께 안내하고, 근무일 연도별 최저임금 경고는 그대로 유지합니다.
- **가산 중첩 검증**: 2027-02-09 대체공휴일 11시간(8h×1.5 + 3h×2.0), 2026 성탄절 18:00~익일 06:00
  12시간(휴일 8h×1.5 + 4h×2.0 + 야간 8h×0.5), 평일 18:00~06:00 12시간(1일 8h 초과+야간),
  같은 날 두 타임 합산(12h)을 테스트로 고정했습니다.
- **반올림 기준 명시**: 기본급·가산·주휴는 원 단위 반올림(901분×10,700원=32,136원), 공제는 원 단위 버림 후
  10원 미만 버림. 5인 미만 15시간 이상 주휴 적용, 결근 다음 주 회복, 기간 밖 결근도 개근을 깨뜨림을 테스트.

### UI·UX (시급노트·하우머치·알바 헬퍼·근무노트·네이버 캘린더 벤치마크)
- **달력 요약**: 지난달 대비 실수령액 배지(`지난달 대비 +N원 / -N원 / 지난달 기록 없음`),
  다음 급여일 D-day 배지(`D-N` / `지급일!`). 근무지 설정·문서 확인 창에 급여 지급일(1~31) 입력,
  29~31일은 짧은 달 말일로 당겨 계산. 미설정이면 설정 안내 문구.
- **지난주 복사**: 날짜 상세에서 같은 요일 7일 전 근무를 새 id로 복사(시간·휴게·메모·결근 유지,
  같은 근무가 이미 있으면 건너뜀).
- **요일 반복 등록**: 템플릿 + 요일(기본 월~금) + 기간(1·2·4·8주)을 골라 한 번에 채움. 같은 근무는 중복 안 함.
- **360dp 좁은 휴대폰 달력**: 카드 여백 4dp, 칸 여백 1dp, 날짜 원 24dp, 칸 글자 8sp로 줄여 시간 칩이
  잘리지 않게 조정. 800dp 태블릿은 기존 여유(칸 100dp 이상) 유지. 긴 공휴일 이름은 칸에서 말줄임,
  전체 이름은 날짜 상세에 표시.
- **급여 탭**에도 지난달 대비 배지·해 넘김 최저임금 안내 추가, 주차별 표 설명을 온전한 주 기준으로 수정.

### 버그 수정
- **근무지 수정 → 삭제 UX**: 수정 다이얼로그 안에서 `이 근무지 삭제`를 누르면 부모 수정 창을 먼저 닫고
  삭제 확인을 띄움. 삭제 후 뒤의 수정 창에서 `[저장]`을 눌러 이미 지워진 근무지를 저장하던 문제를 막고,
  저장 시 삭제 여부를 다시 확인합니다.
- 근무지 삭제 시 그 근무지로 진행 중인 출퇴근 기록도 함께 취소합니다.
- 이미 삭제된 근무 기록을 수정 창에서 저장하려 하면 안내하고 닫습니다.
- 문서 파서가 계약서의 `2027년 최저시급 10,700원` 안내 문구를 실제 시급으로 오인하던 문제 수정.
- 주차 표가 정산 시작일 경계에서 잘린 주를 따로 계산해 주휴·주 40시간 연장을 누락/중복하던 문제 수정.

### 품질
- JVM 단위 테스트 **622개 검사 전부 통과**(v0.0.1의 깨져 있던 README 검사 수 불일치도 수정).
- 6개 언어 README를 v0.0.2 내용으로 갱신, 6개 언어 상호 링크 검사 유지.
- 권한 2개 유지, 라이트 `#F5F6F8` / 다크 `#0E1014` 단색 배경, 모든 다이얼로그 `DIALOG_PERCENT=0` 유지.

## v0.0.1 — 2026-12-26

First release. Package `dev.warage.paycal`, versionCode 1, minSdk 28 / targetSdk 35.
Pure Java + Android SDK (no Gradle), repository [`WaraGe/PayCal`](https://github.com/WaraGe/PayCal).

### 캘린더 (탭 1) — 네이버 캘린더풍 월간 달력
- 일~토 월간 격자: **일요일·법정공휴일은 빨간 날짜**, **토요일은 파란 날짜**, **오늘은 진한 원형 강조**.
- 날짜 칸 안에 **공휴일 이름**(`삼일절`, `대체·삼일절`, `추석`, `성탄절` …)과 **근무지 색 막대가 붙은 근무 칩**
  (`6h`, `6.5h`, 결근은 `결근`) + 그날 예상 급여(`6.5만`).
- 2026·2027 대한민국 공휴일 표 46일 내장(대체공휴일 2026년 4일·2027년 7일, 2026-05-11 시행 개정으로
  새로 공휴일이 된 **노동절(5/1)·제헌절(7/17)**, 2026-06-03 지방선거일 포함).
- 상단 `< 2026년 12월 >` + `[오늘]` 전환, 요약 카드에 **이달 예상 실수령액 · 세전/공제 · 총 근무시간 ·
  주휴수당 합계 · 근무일수**.
- 주별 요약 칩(1주차 … 각 주 근무시간, `주휴 O/X`, 주휴수당, 15시간까지 남은 시간).
- 날짜를 누르면 불투명 상세 다이얼로그: 그날 근무 목록(근무지·시간·휴게·예상 급여·메모) + 공휴일 안내 +
  `[수정] [삭제]` + `[+ 근무 추가]` + 오늘이면 `[지금 출근]`/`[지금 퇴근]` 원탭.
- 오늘 근무 **템플릿 원탭 등록**(기본: 오픈 09:00~15:00, 마감 17:00~23:00) + 출근/퇴근 타이머(경과 시간,
  예상 급여 1초 갱신).

### 급여 · 통계 (탭 2)
- **정산 요약**: 선택 정산 월(정산 시작일 1~28일 반영, 예: 25일 → 12/25~다음 달 1/24)·근무지 필터 기준
  세전 총액 · 예상 실수령액 · 공제액 · 근무일/시간.
- **항목별 상세**: 기본급 / 주휴수당 / 연장근로 가산 / 야간근로 가산 / 휴일근로 가산 / 식대·수당(비과세) /
  결근 차감 → 세전 합계 → 소득세·지방소득세(3.3%) 또는 국민연금·건강보험·장기요양·고용보험(4대보험) →
  공제 합계 → 예상 실수령액.
- **근무지별 집계**: 가게별 색 도트, 시간, 주휴수당, 세전/실수령.
- **주차별 주휴수당 표**: 1주차~ 주차별 근무시간 · 15시간 충족 · 개근 · 주휴수당 금액(근무지가 여러 곳이면
  근무지별 하위 행).
- **내보내기 · 백업**: CSV 급여명세서 클립보드 복사 / 파일 저장(SAF), JSON 백업 복사 / 파일 저장 / 파일·
  붙여넣기로 복원(기존 데이터 덮어쓰기 전 확인).

### 근무지 · 설정 (탭 3)
- **문서 스캔 · 자동 기입**:
  - 사진 촬영(`ACTION_IMAGE_CAPTURE`, 앱 전용 `ScanProvider`) / 사진 선택(`ACTION_OPEN_DOCUMENT`)으로
    명세서·근로계약서 사진 첨부(앱 안에만 보관, 외부 전송 없음).
  - **사진 속 글자 인식(OCR)은 v0.0.2에서 연결**됨을 앱 안에 솔직하게 표시.
  - 지금 바로 동작: **한국어 문서 파서**(`DocumentParser.java`) — 명세서·계약서에서 복사한 글자를 붙여넣으면
    사업장명, 시급, 월급, 기본급, 주휴수당, 연장/야간/휴일수당, 식대, 국민연금·건강보험·장기요양·고용보험·
    소득세·지방소득세·공제 합계·실수령액, 근무 시간(자정 넘김 포함), 근무 요일(월~금, 월·화·…), 휴게시간,
    급여 지급일, 정산 시작일, 5인 이상 여부, 3.3%/4대보험을 읽음. 문서에 없는 값은 추측하지 않음(월급만
    있으면 209시간 기준 시급 역산 후 그 사실 표시).
  - 결과는 항상 **불투명 미리보기·확인 다이얼로그**에서 사용자가 직접 고친 뒤 `[반영]`을 눌러야 저장.
- **근무지 관리**: 다중 근무지 CRUD — 이름, 색상(8색), 시급(+ `2026 최저 10,320원` / `2027 최저 10,700원`
  빠른 칩과 연도별 최저임금 미달 안내), 기본 휴게시간, **5인 이상 사업장 토글**, **주휴수당 적용 토글**,
  **공제 방식(없음 / 3.3% / 4대보험)**, 정산 시작일 1~28일, 식대·수당, 결근 차감, 메모.
- **자주 쓰는 근무 템플릿** 추가·삭제.
- **빠른 출퇴근 기록**: 근무지 선택 → `[지금 출근]` → 경과 시간·예상 급여 → `[지금 퇴근 · 근무 기록에 추가]`.
- **화면 · 테마**: 다크 / 라이트 / 자동(시스템).
- **리퀴드 글래스**: 하단 독(`dock_glass_pct`)·카드(`card_glass_pct`) 투명도 슬라이더 2개(0~100%),
  100% 완전 투명, **모든 다이얼로그는 항상 불투명(`DIALOG_PERCENT = 0`)**.
- **앱 아이콘 5종**: 클래식 페이캘 · 모노 다크 · 미니멀 화이트 · 네이버풍 캘린더 · 급여 원장 — 선택 즉시
  런처 아이콘과 앱 상단 로고가 함께 바뀜.
- **앱 업데이트**: GitHub `WaraGe/PayCal` Releases 확인(실행 시 알림 팝업 켜기/끄기, 수동 확인, API 403/실패
  시 `releases/latest` 302 `Location` 태그로 대체 경로, `.sha256`·API digest 대조, SHA-256 검증 후에만
  설치 화면, 서명 키 불일치 안내).

### 계산 규칙
- **최저임금(연도별)**: 2026년 10,320원/시간(고용노동부고시 제2025-47호, 월 환산 2,156,880원) ·
  2027년 10,700원/시간(고용노동부고시 제2026-60호, 월 환산 2,236,300원). 2027년 근무에 시급이 10,700원
  미만이면 근무지 목록·정산 요약·근무 편집에 자동 안내.
- **주휴수당**(근무지별·주(월~일)별, 사업장 규모 무관): 1주 15시간 이상 + 결근 없음 → `min(주 근무, 40h) ÷ 40 × 8h × 시급`
  (14h 54분 → 0원, 15h → 30,960원, 20h → 41,280원, 24h → 49,536원, 22.5h → 46,440원, 45h → 40h 상한 82,560원).
- **가산(상시 5인 이상만)**: 연장(1일 8h·주 40h 초과) ×0.5, 야간(22:00~06:00) ×0.5, 휴일 8h 이내 ×0.5·8h 초과 ×1.0.
  5인 미만은 가산 없음.
- **공제(근로자 부담, 2026 요율)**: 3.3% = 소득세 3% + 지방소득세 0.3% · 4대보험 = 국민연금 4.75% + 건강보험
  3.595% + 장기요양(건강보험료×13.14%) + 고용보험 0.9% — 항목별 원·10원 미만 버림, 식대는 비과세로 제외.
- 정산 시작일 1~28일(1이면 1일~말일, 25면 매월 25일~다음 달 24일).

### 설계 · 품질
- 배경은 라이트 `#F5F6F8` / 다크 `#0E1014` **단색 무채색만** — 그라데이션·오브 없음.
- 권한은 `INTERNET`, `REQUEST_INSTALL_PACKAGES` **2개만** — 저장소·위치·연락처·카메라 권한 없음.
- 순수 Java + Android SDK(`aapt2`·`javac`·`d8`·`zipalign`), 전용 릴리스 키스토어(v3 전용 서명).
- JVM 단위 테스트 **488개 검사** 전부 통과(최저임금·요율 상수, 공휴일 표, 주휴수당 경계, 가산·공제,
  정산 주기, 달력 격자, JSON/CSV 왕복, 문서 파서 실제 샘플, 아이콘·유리·업데이터 규칙, 리소스 일관성).
- README 6개 언어(한국어·English·简体中文·繁體中文·日本語·ไทย).
