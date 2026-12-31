// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.0 — 앱 정보 카드용 사실 요약(순수 Java, Android 의존 없음).
// v0.2.0 — 현재 버전 줄(versionLine)과 기능 요약(featureSummary) 추가.
package dev.warage.paycal;

/**
 * 설정 탭의 <b>앱 정보</b> 카드에 보여 줄 사실을 한곳에서 만든다.
 *
 * <p>버전 표시({@link #versionLabel}·{@link #versionLine}), 매니페스트에 선언된 권한 목록({@link #PERMISSIONS} — 순서까지
 * {@code AndroidManifest.xml}과 같으며 테스트로 대조한다), 지금 기기에 저장된 근무지·근무·템플릿
 * 수를 한 줄 배지({@link #summaryBadge})와 설명 줄({@link #permissionsLine}, {@link #dataLine}),
 * 그리고 v0.2.0의 기능 요약({@link #featureSummary})으로 만든다.
 */
public final class AppFacts {
  private AppFacts() {}

  /** v0.2.0: 앱 정보 카드의 기능 요약 — 4탭과 대표 기능을 한 줄로. v0.2.4: 시급·월급 모드 분리·추가 지급·차감·연차. v0.2.6: 달력 스와이프·년월 선택·정직원 자동 연장·예상 급여명세서·휴무·휴가. v0.2.7: 공휴일 급여(법정/추가수당형)·특근 수당·접이식 설정. v0.2.8: 버튼 40dp·팝업 글자 17/14sp 정리. v0.2.9: 글꼴 배율 상한 1.25×·가로 버튼 폭 420dp. v0.3.0: 태블릿 세로 버튼 알약·열린 팝업 글꼴 실시간 재계산·다운로드 진행률. v0.3.1: 예상 급여명세서 PNG 공유·저장·월별 예상 vs 실제 입금 이력. v0.3.2: 주 40·52시간 진행 바·근무지 보관(아카이브)·정산 기간 프리셋(전월 16일~당월 15일)·반복 패턴 채우기·근무 겹침·짧은 휴식 점검. v0.3.3: 실시간 수당(LivePay·출근 중 예상 급여/연장수당 배지)·근무 기록 빠른 필터(전체·연장·특근·야간·휴무·휴가·메모)·월간 근무표 텍스트 공유(ScheduleShare)·교차 보안 감사(compareNumeric·RFC 8259 숫자·비밀 키-값 가림). v0.3.4: 다가오는 공휴일 미리보기·고정 휴무/연차 잔여 한 줄 요약·목표 실수령액 역산(NetTarget)·4대 출력물 교차 일치 감사. v0.3.5: 입금 차액 문의 문구 초안(DepositInquiry)·최근 6개월 누적 요약(PeriodTotals)·공제 방식별 실수령 비교(TaxCompare). v0.3.6: 연간 급여·세금 누적 요약(YearSummary)·근무지별 정산 기간 합계(SplitPeriodTotals). v0.3.7: 전월 대비 증감 한 줄 요약(MonthCompare)·문의 초안 날짜별 근거(DepositInquiry.Evidence)·시급·일급·주급·월급 환산(PayRate). v0.3.8: 퇴직금 계산기 풀 업그레이드(Severance — 입사일·예상 퇴직일 재직일수와 1년 미만 D-day, 최근 3개월 기록 불러오기, 상여금·연차수당 3/12, 예상 퇴직소득세·세후 실수령, 결과 복사). v0.3.9: 실제 입금 3상태 구분(미입력·입금 없음 확인(0원)·입금 기록)과 근무지·정산 기간별 분할 입금 대조(입금일·금액 여러 건 합계·차이, 문의 초안·명세서 이미지·CSV/텍스트 내보내기 일관 반영, DepositLedger). v0.4.0: 분할 입금·퇴직금 심층 감사 수정(1900년 경계 입금 이력, 손상 백업 입금 형식 판정, 비밀 값 따옴표 마스킹, 연간 CSV 입금 없음 확인)과 주차별 예상 급여(WeeklyPay — 주차별 날짜 급여 + 주휴수당). v0.4.1: UI/UX 전면 개편 — 네이티브 리퀴드 글래스 플로팅 하단 탭 바(LiquidGlassTabBar: 드래그 탭 이동·스프링 스냅·동심원 28−4=24dp 알약), 순수 화이트/블랙 캔버스와 0% 그라데이션 단색 표면, 동심원 모서리 공식·32sp 히어로 숫자(tnum·−0.02em)·클린 달력(오늘 링·선택일 반전 원·근무일 미니 점)·tabular-nums 금액 줄. v0.4.2: 서리 블러(RenderEffect) 제거 — 선명한 반투명 크리스탈 유리 탭바(스펙큘러 림·상단 렌즈 하이라이트, 불투명 반전 알약 대신 반투명 유리 선택 알약·선택 잉크), 잡으면 1.07배 확대·스프링 스냅·햅틱, 여백 5대 공식(8·16·24dp만·같은 묶음 8dp/묶음 사이 24dp·왼쪽 시작선 통일·버튼 터치 48×48dp·인접 버튼 8dp). v0.4.3: 홈(달력) 탭 = 꽉 찬 메인 캘린더 — 컴팩트 헤더·월 예상 실수령액 요약 띠(`2,619,527원 · 근무 18일 · 연장 50h`, 탭하면 급여·통계), 살아 있는 달력 칸(상태 점·짧은 태그 16-22/연+2/휴무/휴가·예상 금액 tabular-nums·오늘 링·선택일 반전 원·하이라이트), 달력 아래 선택한 날 요약 + 원탭 기록 바([정상] [연장 +] [휴무] [상세], 48dp 터치·8dp 간격). v0.4.4: 원탭 기록 되돌리기(Undo) 막대·월 이동 뒤 선택일 「일」 유지·달력 칸 TalkBack 안내 정리, 감사 수정(따옴표 키+따옴표 없는 값 비밀 가림, 업데이트 리다이렉트 GitHub 호스트 제한, 탭 바 탭 경계·다중 손가락 취소·확대 알약 자름, 0분 근무 기본 틀 24시간 버그). v0.4.5: 날짜·시간 직접 입력 통일(연·월·일/시·분 휠 + 숫자 탭 키패드 + 13월·0월·32일·0일·평년 2/29·4/31·24시·25시·60분 인라인 오류 차단), 숫자 칸 범위 검증(NumberInput), 홈 월 띠 1줄 요약(전월 대비·목표 달성률·급여일 D-day), 교차 패치(크리스탈 유리 setAlpha 알파 배수·업데이트 릴리스 노트 정제·html_url/URL 백슬래시 검증·가로모드 상단 바 960dp 정렬). v0.4.6: 금액 입력칸 전수 MoneyCheck — 상한 초과(최대 100,000,000원까지 입력할 수 있습니다)·음수·비숫자 금액을 조용히 자르지 않고 인라인 오류+토스트로 저장 차단, NumberInput.Draft·MoneyInput.Draft 입력 초안 보존(다시 그리기·onPause·재생성·테마 전환에도 입력 중 글자·오류 복원), 교차 패치(PadCTS v1.3.0·PadFont v1.3.0·NextStop v0.1.22·SmoothOS v0.3.9 — crossedBoundary 같은 칸 오인 햅틱 수정·NaN 방어, AppUpdater 태그 Location protocol-relative 거절·수동 5홉, 업데이트 카드 릴리스 노트 요약·APK 크기 MB·대기 APK 메타), 360dp 달력 칸 금액·태그 글자 수 맞춤, 원탭 기록 되돌리기 결과 상태 불일치 거절. v0.4.7: MoneyCheck 위 금액 보정 스텝·단축 금액 칩(−10만·−1만·+1만·+5만·+10만, 시급 −100·+100·+500·+1,000 — MoneyInput.step), 업데이트 카드 릴리스 페이지 열기 버튼·대기 APK 설치 요약(짧은 SHA-256·서명 일치)과 formatBytes 999,999 B→1.00 MB 반올림 경계 수정, 교차 패치(AppUpdater API 첫 URL 포함 전 홉 isAllowedCheckUrl 경로 제한·tagFromLatestPageBody 저장소 스코프), 홈 지난주 복사·급여일 D-day 배지 탭 이동. v0.4.8: 홈 「지난주 복사」 직후 5초 [되돌리기] 막대(복사한 근무 일괄 되돌리기·HomeCalendar.copyLastWeekUndo), 업데이트 카드 마무리(릴리스 주소 복사·공유, 설치·대기 APK 서명 키 지문 shortFingerprint, 긴 릴리스 노트 [더 보기]/[접기] 상태 유지, 대기 APK SHA-256 전문 접이식), 교차 패치(AppUpdater isAllowedDownloadUrl 저장소 경로·hasSafePath·hasUrlSafeChars·2,048자·githubusercontent 리터럴 경로 검사 + downloadBytes 홉 정책 5홉, 탭 바 드래그 시작 이중 햅틱 방지·45ms 경계 스로틀, NumberInput·MoneyInput 「-0」 거부·초안 공백 trim 후 상한). v0.4.9: 업데이트 확인 기록 3줄(성공/실패·시각·사유, UpdateHistory)과 [체인지로그 보기] 다이얼로그, 업데이트 카드 버튼 2줄 분리([릴리스 페이지 열기] / [주소 복사]·[공유]), 홈 반복 기록 묶음(「지난주 복사」+요일 반복 칩 월~일 한 줄·같은 주 요일 복사·되돌리기 뒤 [다시 복사] 재시도), 교차 패치(다운로드 자산 호스트 objects·release-assets 정확 일치·DOWNLOAD_URL_MAX 2,048, summarizeBody 마커 선형 스캔, boundaryHapticDue 시계 역행 오버플로 방지, 설치 서명 지문 프로세스 캐시·대기 SHA-256 64자 hex 검증·확인 예외 실패 기록, Undo 경합 사전 검증). */
  public static final String FEATURE_SUMMARY =
      "4탭(캘린더 · 급여·통계 · 스캔 · 설정) · 시급·월급 모드 분리·정규직 월급제(정직원)·기본 시간 밖 자동 연장 1.5배 · 공휴일 급여·특근 수당 · 주휴수당·가산·공제 · 추가 지급·차감·연차 · 달력 스와이프·년월 선택 · 예상 급여명세서·입금액 비교(미입력·입금 없음 확인(0원)·입금 기록 3상태) · 근무지·정산 기간별 분할 입금 대조(입금일·금액 여러 건 합계·차이) · 예상 급여명세서 PNG 공유·저장 · 월별 예상 vs 실제 입금 이력 · 주 40·52시간 진행 바 · 근무지 보관 · 정산 기간 프리셋(전월 16일~당월 15일) · 반복 패턴 채우기 · 근무 겹침·짧은 휴식 점검 · 실시간 수당(LivePay) · 근무 기록 빠른 필터(전체·연장·특근·야간·휴무·휴가·메모) · 월간 근무표 텍스트 공유 · 다가오는 공휴일 미리보기 · 고정 휴무·연차 잔여 요약 · 목표 실수령액 역산 · 입금 차액 문의 문구 초안 · 최근 6개월 누적 요약 · 연간 급여·세금 누적 요약(연간 요약 텍스트·CSV 복사) · 근무지별 정산 기간 합계 · 공제 방식별 실수령 비교 · 전월 대비 증감 한 줄 요약 · 문의 초안 날짜별 근거 · 시급·일급·주급·월급 환산 · 퇴직금 계산기(입사일·퇴직일 재직일수·1년 미만 D-day·최근 3개월 평균임금·상여금·연차수당 3/12·예상 퇴직소득세·세후 실수령·결과 복사) · 주차별 예상 급여(주급 · 주휴수당 포함) · 휴무·휴가 태그 · 사진 OCR · JSON 백업 · GitHub 업데이트 · 버튼 40dp·팝업 글자 17/14sp · 글꼴 배율 상한 1.25×·가로 버튼 폭 420dp · 태블릿 세로 버튼 알약·열린 팝업 글꼴 실시간 재계산·다운로드 진행률 · 모노크롬 UI/UX 개편(선명한 크리스탈 유리 플로팅 탭 바 — 블러 0%·스펙큘러 림·반투명 유리 선택 알약·드래그 이동 1.07배·동심원 모서리·히어로 실수령액) · 여백 5대 공식(8·16·24dp·48×48dp 터치) · 홈=꽉 찬 메인 캘린더(컴팩트 월 실수령액 띠·살아 있는 달력 칸 태그/금액·선택한 날 원탭 기록 바 [정상] [연장 +] [휴무] [상세]) · 원탭 기록 되돌리기(Undo) · 월 이동 뒤 선택일 유지 · 날짜·시간 직접 입력(연·월·일/시·분 휠 + 숫자 탭 키패드 + 13월·32일·24시·60분 오류 차단) · 숫자 칸 범위 검증(NumberInput) · 홈 월 띠 1줄 요약(전월 대비·목표·D-day) · 크리스탈 유리 setAlpha 알파 배수·업데이트 릴리스 노트 정제·html_url 검증·가로 상단 바 960dp · 금액 입력칸 범위 검증(MoneyCheck — 상한 초과·음수·비숫자 인라인 오류+저장 차단) · 입력 초안(Draft) 보존(다시 그리기·재생성·테마 전환) · 탭 경계 햅틱(crossedBoundary) · 업데이트 카드 릴리스 노트 요약·APK 크기(MB)·대기 APK 메타 · 360dp 달력 칸 글자 맞춤 · 금액 보정 스텝·단축 금액 칩(−1만·+1만·+5만·+10만) · 업데이트 릴리스 페이지 열기·설치 요약(짧은 SHA·서명 일치) · 홈 지난주 복사·급여일 D-day 탭 이동 · 지난주 복사 되돌리기 · 릴리스 주소 복사·공유 · 서명 키 지문 · 릴리스 노트 접기 · SHA-256 접이식 · 「-0」 거부 · 업데이트 확인 기록 3줄 · 체인지로그 보기 · 릴리스 버튼 2줄 분리 · 홈 요일 반복 칩 · 다시 복사 · 홈 화면 위젯(이번 달 예상 실수령·급여일 D-day·오늘 [정상]/[휴무] 원탭 기록·5초 중복 탭 방어) · 위젯 크기별 레이아웃(좁은 위젯은 금액·D-day만, 넓은 위젯은 [정상]/[휴무]까지) · 월~금 한 번에 복사(이미 기록된 날 건너뜀) · 자산 size 상한 검증 · 클립보드 복사 반환값 구분 · 업데이트 펼침 상태 위생 · 확인 기록 지우기 · 오류 사유·소요 시간(ms) 진단 복사 · GitHub 릴리스 경로 자산 바인딩 · 위젯 마지막 갱신 시각·넓은 위젯 전월 대비 한 줄 · 확인 기록 성공/실패 필터 · 진단 공유(실패 시 클립보드 폴백) · api.github.com releases 다운로드 제한 · 타입 안전 pref 읽기 · 위젯 5초 되돌리기(Undo·상태 줄 탭) · 위젯 전월 대비 양수/음수 단색 강조 · 진단 기기 줄(Android·versionCode·언어) · digest sha256 엄격 검증 · JSON 깊이 64 · 확인 슬롯 prefs 가드 · 확인 기록 접이식(최근 1줄 + [자세히 보기]) · 실패 줄 탭 오류 사유 전문·다음 행동 안내 다이얼로그(오프라인·HTTP 403·시간 초과) · 업데이트 확인 16초 시간 예산(UpdateCheck.TOTAL_MS) · 아코디언 고아·손상 pref 정리 · 확인 기록 필터 건수 배지(전체 N·성공 N·실패 N)·최근 성공률 한 줄·실패 시 원탭 [다시 확인]과 다음 행동 안내 · httpStatus 단어 경계·HTTP 우선 분류·hopTimeout 올림 오버플로 방지 · 업데이트 다운로드 재시도(최대 3회·800/1,600 ms)·.part 안전 정리·선언 Content-Length 64 MB 사전 거부·short read 재시도·ENOSPC 즉시 중단 · 다운로드 전체 시간 예산 3분 · 확인 요약(건수 배지·최근 성공률) 진단 본문 · 확인 소요 시간 단조 시계(nanoTime) · UpdateCheck 시계 뺄셈 오버플로 방지·소켓 누수 방지 · 다운로드 재시도 진행 안내(다시 시도 1/2)·[다운로드 취소](워커 interrupt·.part 정리) · 위젯 5초 되돌리기 안내 만료 자동 재그리기·상태 줄 48dp 터치 · 진단 공유 제목(PayCal v0.5.7 진단)·본문 머리말·공유 앱 없음 안내 · 오류 토큰 마스킹(maskTokens)·시간 초과 (16초 예산) 라벨 · 진행률 십진 MB · 확인 기록 실패 2건 이상 인라인 다음 행동 caption(오프라인·HTTP 403·시간 초과·그 밖) · 다운로드 취소 중 상태 형식화(취소하는 중…·진행률 동결) · 취소 소요 시간(ms) 진단 · 늦은 취소 시 설치 화면 미오픈 · AUTH_HEADER 1자부터 토큰 마스킹 · 빈 기록 렌더 필터 유지 · 단조 시계 진행 스로틀 · storeVerifiedApk Error에도 .part 없음 · 도움말 ⓘ 정보 아이콘(열면 ×·48dp) · 아코디언 헤더 전체 행 탭(셰브런 비클릭) · 다운로드 진행률·재시도 스냅샷(재생성 뒤에도 이어 표시) · 최근 다운로드 결과 3건 구조화 기록(성공·취소·실패 — 시각·파일·사유·진단 포함) · Authorization Bearer *** 정규화(이중 마스킹 수정) · 도움말 열림 상태 기억(help.* 허용 목록) · 다운로드 기록 실패·취소 줄 탭 상세(사유 전문·다음 행동·[다시 받기]) · 단색 가로 진행 막대(0~100%·미정 indeterminate·취소/완료/실패 숨김) · 늦은 취소 시 설치 화면 미오픈 · 오래된 워커 finally 경합 방지 · 다운로드 통계 한 줄(최근 3건 성공률·평균 소요 ms) · 실패 상세 [복사]·롱프레스 복사 · SHA 기대/실제 앞부분 요약 · 대기 APK 정보·[파일 지우기] · 도움말 모두 접기/초기화(help.* 허용 목록·고아 정리) · CANCEL_LOCK·DOWNLOAD_HISTORY_LOCK·단일 finishedAt · 받아 둔 업데이트 블록 [파일 지우기] · 평균 속도 남은 시간(남은 시간 약 N초·단조 시계) · chunked 십진 KB/MB 수신 크기 · TalkBack 진행 낭독 버킷(10%·1 MB) · API 다이제스트·체크섬 불일치 라벨 분리 · ms JSON 정수 리터럴 검증·빈 시각 줄 차단 · .sha256 자산 손상 원인 세분화(len65·name·two·empty·format → 체크섬 파일 손상 라벨·원인 요약·다음 행동) · 기록 3건 이상 압축 표시(확인 N건(성공률 P%) · 다운로드 N건(성공률 P%) · [기록 펼치기]/[기록 접기] · open.update_records) · 다운로드 기록 전체/성공/실패 필터 칩·건수 배지 · [기록 요약] 다이얼로그([복사]·[공유]) · [파일 지우기] 확인 창(파일명·십진 크기·SHA-256 앞부분) · 성공 상세 대기 APK 서명 키 요약 · 대기 APK SHA-256 캐시·NOFOLLOW 가드 강화 · 보관 근무지 급여일 D-day 제외 · 다운로드 기록 실패 분류 필터 칩(HTTP 403·시간 초과·체크섬·저장 공간 · 건수 배지) · 대기 APK 서명 키 캐시(파일 키) · [기록 요약] 확인·다운로드 기록 지우기 바로가기·성공률 추세 · 보관 근무지 휴무·휴가 선택·출근 표시 수정 · 기록 한도 최근 10건(확인·다운로드 · 성공률 추세 10건 기준·기존 3건 데이터 호환) · [기록 요약]·카드 기록 지우기 확인 창(건수 표시) · [진단 공유] 머리말 다운로드 실패 분류별 건수·성공률 추세 · HTTP 5xx·그 밖의 실패 필터 칩(모든 실패 1:1 분류·0건 분류 숨김·effectiveFilter로 사라진 분류만 전체 복귀) · HTTP 5xx 전용 라벨·다음 행동 · 확인 기록 실패 분류 필터 칩(HTTP 403·HTTP 5xx·시간 초과·오프라인·그 밖의 실패·건수 배지)과 진단 공유·기록 요약 건수 · 지운 기록 1회 되돌리기 · 최근 4초 창 남은 시간(EtaWindow·멈춤 반영) · 대기 APK 메타 캐시(PendingMetaCache·서명 캐시와 아카이브 1회 읽기 공유) · 요약 다이얼로그 스크롤 상한(버튼 5개 이상 세로 열·스크롤 여백 예산 포함) · 다운로드 실패 줄 HTTP 5xx 라벨 통일 · 최근 실패만 [다시 받기](newestFailure·isNewestFailure) · 확인 실패 분류별 다음 행동 정리(categoryNextAction) · [기록 요약] 필터 상태 줄·분류 건수 필터 바로가기 · 다운로드 기록 5건 기본 접힘 [자세히 보기](open.update_dl_history) · 설치 직전 호환성 검사(InstallArchive·InstallArchiveCache·InstallCheck — 패키지·서명·다운그레이드) · 감사 수정([진단 공유] 사라진 분류 필터를 effectiveFilter로 · 모르는 결과 코드를 통계·접힘·최신 실패 라벨 창에서 제외 · 버튼 6개 이상 다이얼로그 높이 예산 boxCapPx) · 확인·다운로드 기록 필터 ui prefs 기억(update_history_filter·download_history_filter — 시작 시 손상·미지·앞뒤 공백 값 1회 정리·이전 migrateStoredFilter, [기록 비우기] 시 전체 초기화) · 확인·다운로드 실패 분류 400자 상세 기준(classifyText·classifySource) · HTTP 5xx·TLS(보안 연결 실패) 상세 제목·다음 행동 통일 · 확인 기록 6건 이상 기본 5건 접힘 [자세히 보기](toggleA11y) · 감사 수정(다운로드 기록 비운 뒤 남던 open.update_dl_history pref 정리·effectiveFilter 되돌림 pref 저장·요약 다이얼로그 바로가기 pref 저장) · TLS 전용 분류 칩(TLS·건수 분리) · 확인 실패 그 밖의 실패 전용 다음 행동(NEXT_OTHER·categoryNextAction 우선 적용) · [되돌리기] 확인 창 재생성 유지(undoDialogKind·canUndo·dialogDismissHook) · 모르는 다운로드 결과 코드 집계 일관성 점검·다운로드 결과별 건수 한 줄(countsLine) · 감사 수정(확인 기록 줄 라벨 400자 상세 우선·nextAction 그 밖의 실패) · 대기 APK minSdk·같은 versionCode 사전 안내(pendingCompatNotice) · 설치 차단(pendingInstallBlock·pendingInstallBlockNotice·pendingDeleteHint) 시 비활성 [설치할 수 없어요] · 분류 칩 다시 탭 시 전체 해제(toggleSelection) · 바로가기/칩 포커스(focusChip)·TalkBack 설명(filterShortcutA11y) · 감사 수정(분류가 아닌 바로가기 라벨 빈 값·바로가기 접힘 해제·보관 근무지 활성 보정·ShiftPlanner 보관 대체 근무지 거부·currentVersionCode 캐시) · 대기 APK 정보 한 줄 정리(pendingMetaInfoLine — 360dp·1.15× 폭 예산) · 저장 공간 정리 안내(UpdateStorage — cache/updates 오래된 .idsig/.part 십진 KB/MB·NOFOLLOW 원탭 정리·대기 동반 파일·6시간 .part 보호·디렉터리 안전) · 차단된 대기 APK 업데이트 팝업 [파일 지우기] 바로가기(확인 창 연결) · [기록 요약] 실패 분류 바로가기 최근 실패 우선·교대 배분(summaryFilterShortcuts) + 분류 줄 0건 숨김(summaryCategoryLine) · 다운로드 결과별 건수 한 줄(countsLine) 카드 표시 · 감사 수정(설치할 수 없는 대기 APK에서 설치 권한 callout이 먼저 보이던 순서) · v1.0.0 최종 안정화 릴리스(부호 붙은 0 \"+0\" 거부 MoneyInput · 월 기본급 MAX_BASE_SALARY 클램프 PayCalculator — 마지막 심층 감사)";

  /** 매니페스트가 선언한 권한 정확히 2개(이 순서 그대로). 저장소·카메라·위치 권한은 없다. */
  public static final String[] PERMISSIONS = {
    "android.permission.INTERNET",
    "android.permission.REQUEST_INSTALL_PACKAGES"
  };

  /** 권한마다 무엇에 쓰는지 짧은 설명. */
  public static final String[] PERMISSION_USES = {
    "GitHub 최신 버전 확인 · 선택형 Gemini API OCR",
    "업데이트 설치 화면 열기"
  };

  /** 설치된 versionName(예: "0.1.0")을 "v0.1.0"처럼 보여 준다. 비었으면 안내 문구. */
  public static String versionLabel(String versionName) {
    String v = versionName == null ? "" : versionName.trim();
    if (v.isEmpty()) return "버전 정보 없음";
    if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1).trim();
    if (v.isEmpty()) return "버전 정보 없음";
    return "v" + v;
  }

  /** v0.2.0: 앱 정보 카드의 현재 버전 줄 — 예: "현재 버전 v0.2.0". 비었으면 versionLabel 안내만 쓴다. */
  public static String versionLine(String versionName) {
    String label = versionLabel(versionName);
    return "버전 정보 없음".equals(label) ? label : "현재 버전 " + label;
  }

  /** v0.2.0: 기능 요약 한 줄(카드 캐션). */
  public static String featureSummary() {
    return FEATURE_SUMMARY;
  }

  public static int permissionCount() {
    return PERMISSIONS.length;
  }

  /** "권한 2개" */
  public static String permissionCountLabel() {
    return "권한 " + PERMISSIONS.length + "개";
  }

  /** "권한 2개 · INTERNET · REQUEST_INSTALL_PACKAGES" */
  public static String permissionsLine() {
    return permissionCountLabel() + " · " + shortNames();
  }

  /** 권한 짧은 이름을 " · "로 이은 목록(android.permission. 접두 제거). */
  public static String shortNames() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < PERMISSIONS.length; i++) {
      if (i > 0) sb.append(" · ");
      sb.append(shortPermission(PERMISSIONS[i]));
    }
    return sb.toString();
  }

  /** "android.permission.INTERNET" → "INTERNET" */
  public static String shortPermission(String permission) {
    if (permission == null) return "";
    int dot = permission.lastIndexOf('.');
    return dot >= 0 && dot + 1 < permission.length() ? permission.substring(dot + 1) : permission;
  }

  /** "근무지 2개 · 근무 30건 · 템플릿 2개" (음수는 0으로 본다) */
  public static String dataLine(int workplaces, int shifts, int templates) {
    return "근무지 " + Math.max(0, workplaces) + "개 · 근무 " + Math.max(0, shifts) + "건 · 템플릿 "
        + Math.max(0, templates) + "개";
  }

  /** 한 줄 요약 배지: "v0.1.0 · 권한 2개 · 근무지 2개 · 근무 30건 · 템플릿 2개" */
  public static String summaryBadge(String versionName, int workplaces, int shifts, int templates) {
    return versionLabel(versionName) + " · " + permissionCountLabel() + " · " + dataLine(workplaces, shifts, templates);
  }

  /** 권한별 용도 설명: "INTERNET(GitHub 최신 버전 확인) · REQUEST_INSTALL_PACKAGES(업데이트 설치 화면 열기)" */
  public static String permissionsDetail() {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < PERMISSIONS.length; i++) {
      if (i > 0) sb.append(" · ");
      sb.append(shortPermission(PERMISSIONS[i]));
      if (i < PERMISSION_USES.length) sb.append('(').append(PERMISSION_USES[i]).append(')');
    }
    return sb.toString();
  }
}
