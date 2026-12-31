# PayCal v0.0.2 — 자료 출처와 검증 기록

이 문서는 PayCal의 계산 상수와 공휴일 표가 어디에서 왔는지 적어 둔 것입니다. 모두 공식 출처에서
확인한 값이며, 앱 안의 숫자(`PayRules.java`, `Holiday.java`)와 JVM 테스트(`PayCalTest.java`)는 이
문서의 값과 1:1로 검증됩니다.

## 1. 최저임금 (고용노동부 고시)

| 연도 | 시간급 | 월 환산액 (209시간) | 근거 |
| --- | --- | --- | --- |
| 2026 | **10,320원** | **2,156,880원** | 고용노동부고시 제2025-47호 (2025-08-05 고시, 2026-01-01~12-31 적용) |
| 2027 | **10,700원** | **2,236,300원** | 고용노동부고시 제2026-60호 (2026-08-05 고시, 2027-01-01~12-31 적용) |

- 2026년 고시 원문: https://www.moel.go.kr/info/lawinfo/instruction/view.do?bbs_seq=20250800121
  (PDF: https://moel.go.kr/common/downloadFile.do?bbs_id=19&bbs_seq=20250800121&file_ext=pdf&file_seq=20250800196)
  — "모든 산업 10,320원, 월 환산액 2,156,880원(주 소정근로 40시간, 월 환산 기준시간 수 209시간)"
- 2026년 보도자료: https://moel.go.kr/news/enews/report/enewsView.do?news_seq=18144
- 2027년 고시 원문: https://www.moel.go.kr/common/downloadFile.do?bbs_id=19&bbs_seq=20260800150&file_ext=pdf&file_seq=20260800249
  — "모든 산업 10,700원, 월 환산액 2,236,300원(209시간 기준)"
- 최저임금위원회 공지: 2026년 https://www.minimumwage.go.kr/customer/notice/view.do?bultnId=4657 ·
  2027년 http://www.minimumwage.go.kr/customer/notice/view.do?bultnId=4774
- 국가법령정보센터: 2026년 고시 `(2025-47, 20250805)` · 2027년 고시 `(2026-60, 20260805)`

앱에서는 연도별로 다른 최저시급을 씁니다. 근무 날짜가 2027년이면 시급이 **10,700원**보다 낮을 때
"2027년 최저시급 10,700원보다 N원 낮습니다" 안내를 띄웁니다(2026년은 10,320원 기준).
2028년 이후는 아직 고시가 없어 마지막 고시값(2027년 10,700원)을 기준으로 안내합니다.

## 2. 2026년 4대보험 근로자(본인) 부담 요율

| 보험 | 근로자 부담 | 전체(근로자+사업주) | 출처 |
| --- | --- | --- | --- |
| 국민연금 | **4.75%** | 9.5% | 국민연금공단 (2025.4월 국민연금법 개정, 2026년 9.5%부터 2033년 13%까지 매년 0.5%p 인상) |
| 건강보험 | **3.595%** | 7.19% | 국민건강보험공단 2026년도 보험료율 인상 안내 |
| 장기요양보험 | 건강보험료의 **13.14%** (보수월액의 0.9448%) | 같음 | 국민건강보험공단 / 4대사회보험 정보연계센터 |
| 고용보험(실업급여) | **0.9%** | 1.8% | 국민연금공단 Q&A · 4대사회보험 정보연계센터 (고용안정·직업능력개발사업은 사업주만 부담) |
| 산재보험 | 근로자 부담 없음 | 업종별 | — |

- 국민연금공단 "4대 보험료는 월급에서 얼마나 공제하나요?": https://www.nps.or.kr/pnsinfo/ntpsklg/getOHAF0097M0.do
  (’26.1월 기준 표: 국민연금 9.5%(근로자 4.75%), 건강보험+장기요양 8.1348%(근로자 4.0674%), 고용보험 0.9%)
- 국민건강보험공단 2026년도 보험료율 인상 안내: https://www.nhis.or.kr/nhis/etc/20251204_banner_pop01.do
  — 직장가입자 건강보험료율 7.19%, 장기요양보험료율 0.9448%(= 건강보험료 × 0.9448%/7.19% = 13.14%)
- 4대사회보험 정보연계센터: https://www.4insure.or.kr/pbiz/feii/inscIntroView.do

합산 참고(월 보수 기준, 근로자 부담): 4.75% + 3.595% + (3.595% × 13.14% = 0.4724%) + 0.9% ≈ **9.72%**.

PayCal은 각 항목을 원 단위로 버린 뒤 다시 10원 미만을 버립니다(보험료 고지 관행).

## 3. 3.3% 공제

- 프리랜서·사업소득 간이 공제: **소득세 3% + 지방소득세 0.3% = 3.3%**
  (소득세법 제127조·제104조, 지방세법 제103조의3 — 지방소득세 = 소득세의 10%)

## 4. 대한민국 공휴일 (2026·2027)

근거 법령: **「관공서의 공휴일에 관한 규정」 대통령령 제36290호 (2026-04-30 일부개정, 2026-05-11 시행)**
— https://www.law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1027161473 ·
https://www.law.go.kr/법령/관공서의공휴일에관한규정

- 제2조 제2호 "「국경일에 관한 법률」에 따른 국경일" → 3·1절, **제헌절(7/17)**, 광복절, 개천절, 한글날
- 제2조 제6호 **노동절(5/1)** 신설 (2026년부터 공휴일)
- 제2조 제10호의2 임기만료 선거일 → **2026-06-03 제9회 전국동시지방선거일** (공직선거법 제34조)
- 제3조 대체공휴일: 국경일·부처님오신날·노동절·어린이날·기독탄신일이 토요일/일요일과 겹칠 때,
  설/추석 연휴가 일요일과 겹칠 때, 평일에 다른 공휴일과 겹칠 때 → 다음 첫 번째 비공휴일.
  다만 1월 1일과 현충일(6/6)은 대체공휴일 대상이 아니고, 설·추석 연휴의 **토요일** 겹침도 대상이 아님.
- 음력 명절·부처님오신날 양력 날짜: 우주항공청 「2026년 월력요항」·「2027년 월력요항」(공고 제2026-0078호,
  2026-06-29 관보) / 한국천문연구원 달력자료 https://astro.kasi.re.kr/life/post/almanac
  - 2026: 설날 2/17(화), 부처님오신날 5/24(일), 추석 9/25(금)
  - 2027: 설날 2/7(일), 부처님오신날 5/13(목), 추석 9/15(수)

### 2026년 (22일 · 대체공휴일 4일)

| 날짜 | 요일 | 이름 |
| --- | --- | --- |
| 01-01 | 목 | 신정 |
| 02-16 ~ 02-18 | 월~수 | 설날 연휴 (설날 02-17) |
| 03-01 | 일 | 삼일절 |
| 03-02 | 월 | 대체공휴일 (삼일절) |
| 05-01 | 금 | 노동절 |
| 05-05 | 화 | 어린이날 |
| 05-24 | 일 | 부처님오신날 |
| 05-25 | 월 | 대체공휴일 (부처님오신날) |
| 06-03 | 수 | 전국동시지방선거일 |
| 06-06 | 토 | 현충일 (대체 없음) |
| 07-17 | 금 | 제헌절 |
| 08-15 | 토 | 광복절 |
| 08-17 | 월 | 대체공휴일 (광복절) |
| 09-24 ~ 09-26 | 목~토 | 추석 연휴 (추석 09-25, 토요일 겹침은 대체 없음) |
| 10-03 | 토 | 개천절 |
| 10-05 | 월 | 대체공휴일 (개천절) |
| 10-09 | 금 | 한글날 |
| 12-25 | 금 | 기독탄신일(성탄절) |

### 2027년 (24일 · 대체공휴일 7일)

| 날짜 | 요일 | 이름 |
| --- | --- | --- |
| 01-01 | 금 | 신정 |
| 02-06 ~ 02-08 | 토~월 | 설날 연휴 (설날 02-07) |
| 02-09 | 화 | 대체공휴일 (설날) |
| 03-01 | 월 | 삼일절 |
| 05-01 | 토 | 노동절 |
| 05-03 | 월 | 대체공휴일 (노동절) |
| 05-05 | 수 | 어린이날 |
| 05-13 | 목 | 부처님오신날 |
| 06-06 | 일 | 현충일 (대체 없음) |
| 07-17 | 토 | 제헌절 |
| 07-19 | 월 | 대체공휴일 (제헌절) |
| 08-15 | 일 | 광복절 |
| 08-16 | 월 | 대체공휴일 (광복절) |
| 09-14 ~ 09-16 | 화~목 | 추석 연휴 (추석 09-15) |
| 10-03 | 일 | 개천절 |
| 10-04 | 월 | 대체공휴일 (개천절) |
| 10-09 | 토 | 한글날 |
| 10-11 | 월 | 대체공휴일 (한글날) |
| 12-25 | 토 | 기독탄신일(성탄절) |
| 12-27 | 월 | 대체공휴일 (기독탄신일) |

임시공휴일(정부 수시 지정)과 2027년 이후에 새로 지정되는 선거일은 표에 넣지 않았습니다.
2028년 이후는 아직 공휴일 표가 없어 날짜 색·휴일 가산은 일반 평일처럼 계산합니다(일요일/토요일 색은 공통).

## 5. 근로기준법 계산 기준

- **주휴수당**: 근로기준법 제55조, 같은 법 시행령 제30조 — 1주 소정근로시간이 15시간 이상이고
  그 주의 소정근로일을 개근하면 유급 주휴일 부여. 단시간 근로자는 `1주 소정근로시간 ÷ 40 × 8시간 × 시급`
  (주 40시간 초과분은 8시간분 상한). 사업장 규모(5인 이상/미만)와 무관하게 적용됩니다.
  - v0.0.2부터 **월~일 온전한 한 주 전체**로 15시간·개근·주 40시간을 판정하고, 그 주의 **일요일이
    속한 정산 기간(달력 월)** 에 한 번만 반영합니다. 정산 시작일 25일이면 12/21~12/27 주는
    12/25~1/24 정산에 들어가며, 기간 밖 12/21~12/24 근무는 주휴·주 40시간 판정에만 쓰고 기본급에는
    넣지 않습니다. 반대쪽 정산(11/25~12/24)에는 이 주가 들어가지 않아 중복되지 않습니다.
    시급노트도 계산 화면에 "그 주 일요일이 속한 달에 넣어요"라고 같은 기준을 밝힙니다
    (https://tools.openhuman.kr/shift-pay, 2026-12-26 확인).
  - **반올림**: 기본급·가산·주휴수당은 원 단위 반올림, 공제 항목은 원 단위 버림 후 10원 미만 버림.
    주휴수당의 원·10원 미만 절사 규정은 법에 없어 기본급과 같은 원 단위 반올림을 씁니다
    (예: 901분 × 10,700원 = 32,135.67 → 32,136원).
  - 이 앱은 계약서의 '소정근로시간'이 아니라 실제 기록된 근무시간으로 주휴를 판정합니다. 계약상
    소정근로시간과 실제 근무가 다른 경우(휴가·조퇴 등)는 계약서·명세서로 확인해야 합니다.
- **연장·야간·휴일 가산**: 근로기준법 제56조 — 연장(1일 8시간·1주 40시간 초과) 50% 가산,
  야간(22:00~06:00) 50% 가산, 휴일근로 8시간 이내 50%(1.5배)·8시간 초과 100%(2배) 가산.
  상시 5명 이상 사업장에 적용(제11조, 시행령 제7조). 5인 미만은 가산 없이 실제 근무시간 × 시급만 지급.
- **비과세 식대**: 소득세법 시행령 제17조의2(월 20만원 한도)를 참고해 PayCal은 '식대·수당' 입력값을
  공제 대상에서 뺍니다(사용자가 직접 입력한 식대 한 건에 한함).

## 6. 경쟁 앱·계산기 벤치마크에서 채택한 것

조사 시점 2026-12-26. 출처: IndieIndex "주휴수당 계산기 비교"(6곳 직접 테스트, 2026-11-03)
https://indieindex.xyz/compare/juhyu-sudang-gyesangi/ · 시급노트 https://tools.openhuman.kr/shift-pay ·
매니지 "알바 급여 계산 앱 비교" https://manezy.epicode.co.kr/compare.html ·
WorkersNote https://workersnote.com/alba_note · 하우머치 Google Play https://play.google.com/store/apps/details?id=fac.doodle.howmuch ·
알바 헬퍼 https://monoapps.kr/alba-helper.html · 근무노트 https://jdjhaha4.github.io/geunmunote/ ·
네이버 캘린더 고객센터 https://help.naver.com/service/5620/contents/9176?lang=ko&osType=MOBILE ·
네이버 캘린더 일정 복사 https://m.blog.naver.com/nvsmartdiary/222558282414

| 도구 | 확인된 특징 | PayCal이 채택한 것 |
| --- | --- | --- |
| 한눈 계산기 | 출퇴근 시각 1분 단위, 휴게, 개근 여부, 5인 이상/미만, 휴일근로, 3.3%·4대보험(2026 요율) 공제 후 금액, 주 근무시간별 주휴수당 표 | 가산 토글, 2026 요율 그대로의 공제, 주차별 주휴 표 |
| 알바몬 계산기 | 시급→일·주·월급 환산, 주휴수당 별도 표시. 단 하루 9시간을 일해도 연장수당 0원으로 나옴(별도 입력 필요), 4대보험 9.32%(구 요율) | 자동 1일 8시간·주 40시간 초과 분리, 2026 최신 요율(약 9.72%) |
| 알바천국 계산기 | 근무시간 15~40시간 목록만 선택 가능(14h·40h 초과 불가), 결근 선택 없음 | 임의 시간·자정 넘김 근무·결근 토글 |
| Utileno / calculatorhost / ktoolio | 결근 선택은 일부만, ktoolio는 최저시급 미달 경고 유일 | 2026·2027 최저시급 미달 안내(연도별 기준) |
| 시급노트 | 한 줄 입력, 자정 넘김 근무, 정산 시작일·월급날, 투잡(일터별 계산), 기기 저장, 2027 최저임금 10,700원 안내, **주휴는 그 주 일요일이 속한 달에 반영**, **월급날 D-16 배지** | 다중 근무지별 주휴·공제 분리, 정산 시작일 1~28일, 근무지별 색 구분, **v0.0.2: 월~일 온전한 주 기준 + 일요일 속한 기간 반영 + 급여일 D-day 배지** |
| WorkersNote | 달력 기반 근무 기록, 출근 타이머, 받은 급여 메모 | 네이버 캘린더식 월간 달력 칸에 근무 칩·시간·예상 급여, 출퇴근 원탭 타이머 |
| 하우머치 | 여러 알바를 한 달력에서, 주휴·야간·연장·휴일 자동 계산, 4대보험·3.3%, 가불·상여·연차, 건별 급여, 위젯 | 다중 근무지 색 달력, 2026 요율 공제, 연차/가불은 범위 밖임을 명시 |
| 알바 헬퍼 | 캘린더 근무 기록, **최근 6개월 수입 추이·지난달 대비 변화**, **기간과 요일을 골라 반복 근무 등록**, 급여일 알림(유료) | **v0.0.2: 지난달 대비 실수령액 배지, 월~금 등 요일 반복 등록** (알림은 아직 없음) |
| 근무노트 | 반복 스케줄을 달력에 자동 채움, 출근 타이머, 주휴 근거 표시, 근무 확인서 이미지 공유 | 고정 반복은 요일 반복 등록으로, 하루 두 타임 합산·자정 넘김 근무 계산 유지 |
| 매니지 | 사장님용 인력 관리(근무표→급여 자동 계산, QR 출퇴근, 명세서 카톡 전송, 전자계약, 구독) | 알바생 개인용으로 가볍게: 가입·서버 없이 기기 저장, 주휴·가산·공제·CSV/JSON 백업. 전자계약·QR·카톡 전송은 사업장 기능이라 채택하지 않음 |
| 네이버 캘린더 | 월 뷰에서 이전·다음 달 일정을 한눈에, 날짜 길게 눌러 빠른 등록, 일정 상세의 **일정 복사**(반복 제외), 반복(매주 월~금) | 일~토 월간 격자·공휴일/토요일 색·오늘 원형 강조·상세 다이얼로그, **v0.0.2: 지난주 같은 요일 복사 + 요일 반복 등록** |

## 7. 문서 사진 자동 기입 (v0.0.2 범위 → v0.1.1 온디바이스 OCR)

> **v0.1.1 갱신(2026-12-26)**: 이제 앱 안에 실제 온디바이스 OCR(**Tesseract4Android 4.9.0** +
> 공식 `tessdata_fast` `kor`·`eng` 번들)이 들어 있고, 선택형으로 사용자 본인 Gemini API 키로
> `gemini-2.5-flash` 비전 OCR을 쓸 수 있습니다. 아래 v0.0.2 문단은 당시 결정의 기록이며 최신
> 내용은 `docs/OCR_DECISION.md`와 [9절](#9-사진-ocr-출처-v011)을 보세요.
- v0.0.2도 **사진 속 글자를 앱 안에서 읽는 OCR 엔진은 포함하지 않습니다.** ML Kit 한국어 번들(전이
  의존성 98개·AndroidX/Play Services/Firebase, Play Services 없는 기기 제약)과 Tesseract4Android
  (AAR 12.8 MB + 한국어 모델 1.7 MB fast/12.5 MB best, 실기기 정확도 미검증)를 검토한 결과
  순수 `javac/d8` 빌드·최소 권한·오프라인 조건을 지키려고 채택하지 않았습니다. 상세: `docs/OCR_DECISION.md`.
- 사진은 `ACTION_IMAGE_CAPTURE`(앱 전용 `ScanProvider`의 `cache/scans/capture.jpg`에 임시 쓰기 권한)
  또는 `ACTION_OPEN_DOCUMENT`(시스템 문서 선택)로 앱 안에만 보관하며 외부로 전송하지 않습니다.
  저장소·카메라 권한을 요청하지 않습니다.
- 대신 **기기 기본 글자 추출 → 복사 → 클립보드 자동 감지 → 1탭 파싱**을 넣었습니다. 갤럭시 텍스트 추출,
  OPPO·ColorOS 스마트 텍스트, Google 렌즈, 아이폰 라이브 텍스트 등으로 사진 속 글자를 복사한 뒤 PayCal로
  돌아오면, 파서가 항목 2개 이상을 읽은 문서 글자를 `ScanIntake`가 감지해 안내 배너를 띄웁니다.
  다른 앱에서 글자를 **공유**해 PayCal을 고르면(`ACTION_SEND text/plain`) 붙여넣기 창이 바로 열립니다.
- **한국어 텍스트 파서**(`DocumentParser.java`)는 사업장명·시급·월급·기본급·주휴수당·연장/야간/휴일수당·
  식대·공제액(국민연금·건강·장기요양·고용·소득세·지방소득세·3.3%)·실수령액·근무시간·요일·휴게시간·
  지급일·정산 시작일·5인 이상 여부를 읽습니다. v0.0.2에서 OCR 오인(`O→0`, `l/I→1`), `10, 320` 콤마
  공백, `원` 누락, 탭·줄바꿈, `최저시급 10,700원` 안내 문구를 시급으로 오인하지 않기, 2027년 계약서의
  `정산 기간: 25일~...`, 한 줄 `근무요일: 월~금 09:00~15:00`을 보강했습니다.
- 결과는 불투명 미리보기·확인 다이얼로그에서 사용자가 고친 뒤에만 저장합니다. 문서에 없는 값은
  추측하지 않습니다(월급만 있으면 209시간 기준 시급 역산 후 그 사실을 표시). 명세서의 식대·수당은
  월 합계일 수 있어 확인 창에 1일 금액인지 확인하라는 안내를 띄웁니다.

## 7-B. v0.0.3 벤치마크 점검 (2026-12-26)

조사 시점 2026-12-26. 출처: 알바천국 급여 계산기 https://www.alba.co.kr/rsc/inc/common/Calculator ·
슝 알바 급여 계산기 https://www.shoong.net/tools/payroll · 일한만큼 알바 달력 https://ilhanmankeum.com/work-log/ ·
근무노트 https://jdjhaha4.github.io/geunmunote/ · 워키도키 https://www.wkdk.kr/features/ ·
매니지 비교 https://manezy.epicode.co.kr/compare.html

| 도구 | 확인된 특징 | PayCal이 v0.0.3에서 채택한 것 |
| --- | --- | --- |
| 알바천국 계산기 | 시급·일일 근무시간·주 근무일수·주/월 연장·주휴 포함·4대보험(9.7%)/3.3%·수습 차감 | (기존) 정산 시작일·근무지별 공제·2026 근로자 요율 약 9.72%, (v0.0.3) 공제 10원 미만 절사 기준 표시 |
| 슝 계산기 | 달력 기록, 주휴·연장·휴일·야간수당·공휴일 유급, 주별 표, 엑셀 명세서 | (v0.0.3) 월 목표 진행률 막대·정산 텍스트/CSV 공유. 공휴일 유급은 법 해석 폭이 있어 채택하지 않음(5인 이상 휴일근로 가산만) |
| 일한만큼 알바 달력 | 휴일·연장·야간 개별 체크, 주별 주휴 표, 기록 백업·기기 옮기기 | (기존) 자동 가산·주차별 주휴 표·JSON 백업, (v0.0.3) 정산 텍스트 복사·공유 |
| 근무노트 | 출근 타이머, 반복 스케줄, 시급 인상 이력, 받은 금액과 명세 차이, 근무 확인서 이미지 공유 | (기존) 타이머·요일 반복·지난주 복사, (v0.0.3) 텍스트 공유로 정산 내역 전달 보충 (이미지·시급 이력은 범위 밖) |
| 워키도키 | 사장님용 GPS/Wi-Fi·NFC 출퇴근, 스케줄, 급여명세서 PDF | 알바생 개인용 유지, 위치 권한 없이 최소 권한 2개 |
| 공통 | 근로기준법 제54조 휴게(4시간 30분·8시간 60분)를 자동 계산해 주는 도구가 드묾 | (v0.0.3) `BreakRule` 휴게시간 자동 제안 도우미 — 근거: 근로기준법 제54조 |

## 8. 디자인 규칙

- 배경은 라이트 `#F5F6F8` / 다크 `#0E1014` **단색 무채색**만 사용합니다(그라데이션·오브 없음).
  근무지 색 칩과 공휴일 빨강/토요일 파랑은 달력 칸·배지 안에만 들어갑니다.
- 하단 독(`dock_glass_pct`)·카드(`card_glass_pct`) 투명도는 따로 조절하며, 100%는 완전 투명 유리,
  모든 다이얼로그는 슬라이더와 무관하게 불투명(`DIALOG_PERCENT = 0`)입니다.

## 9. 사진 OCR 출처 (v0.1.1)

조사·확인일: 2026-12-26 (Asia/Seoul).

| 자료 | 출처 | 크기 | SHA-256 | 라이선스 |
| --- | --- | --- | --- | --- |
| Tesseract4Android 4.9.0 AAR | JitPack `cz.adaptech.tesseract4android:tesseract4android:4.9.0` (원본 저장소 `adaptech-cz/Tesseract4Android`) | 12,848,454 B | `bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a` | Apache-2.0 |
| AAR의 `classes.jar` → `libs/tesseract4android/classes.jar` | 위 AAR | 49,997 B | `5466930812c64924a3bbe02dcc7dbfa4c4ba19eed86dd2ae5ec2a666301ad1a1` | Apache-2.0 |
| `kor.traineddata` → `assets/tessdata/` | `tesseract-ocr/tessdata_fast` `main` | 1,677,415 B | `6b85e11d9bbf07863b97b3523b1b112844c43e713df8b66418a081fd1060b3b2` | Apache-2.0 |
| `eng.traineddata` → `assets/tessdata/` | `tesseract-ocr/tessdata_fast` `main` | 4,113,088 B | `7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2` | Apache-2.0 |
| JNI `.so` 8개(2 ABI × 4) | 위 AAR의 `jni/<abi>/{libjpeg,libleptonica,libpngx,libtesseract}.so` | — | AAR 항목 그대로 | Tesseract Apache-2.0 · Leptonica BSD-2-Clause · libjpeg BSD · libpng |

- Tesseract4Android 4.9.0 구성: Tesseract 5.5.1 · Leptonica 1.85.0 · libjpeg v9f · libpng 1.6.48
  (`https://github.com/adaptech-cz/Tesseract4Android` README, 2026-12-26 확인). JitPack 모듈 메타데이터
  (`repo.gradle.org/artifactory/jitpack/cz/adaptech/tesseract4android/tesseract4android/4.9.0/tesseract4android-4.9.0.module`)의
  SHA-256과 내려받은 AAR 해시가 일치했습니다.
- `tessdata_fast` README: LSTM 전용(fast 8-bit) 모델, `https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/README.md`.
  `kor`·`eng` 두 파일 모두 위 `main` URL에서 내려받아 SHA-256이 일치했습니다.
- 선택형 Gemini API OCR: `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent`
  (Google Gemini API, 인증은 요청 헤더 `x-goog-api-key`, 키는 사용자가 직접 입력·저장하며 앱/저장소/APK에
  하드코딩하지 않음). 사용자 키의 사용량·요금 정책은 Google 계정 기준을 따릅니다.

## 10. 날짜·시간 입력 UI (v0.1.2)

- 안드로이드 플랫폼 표준 `android.app.DatePickerDialog`(달력 모드, `android:datePickerMode=calendar`)와
  `android.app.TimePickerDialog`(24시간제 `is24HourView=true`, 시/분 휠 `android:timePickerMode=spinner`)를
  앱 테마 `AppTheme.Picker`(라이트 `Theme.Material.Light.Dialog.Alert` / 야간 `Theme.Material.Dialog.Alert`)로
  연다. 외부 라이브러리는 추가하지 않았습니다(새 의존성·권한 없음).
- 참고: Android Developers — `DatePickerDialog`
  (`https://developer.android.com/reference/android/app/DatePickerDialog`), `TimePickerDialog`
  (`https://developer.android.com/reference/android/app/TimePickerDialog`), `TimePicker` spinner mode
  (`android:timePickerMode`). 조사일 2026-12-26 (Asia/Seoul).
- 날짜·시각 문자열 변환 규칙은 순수 Java `DateTimeInput.java`에 두고, 저장 형식(`yyyy-MM-dd`, `HH:MM`)은
  v0.1.1 이하와 같습니다.

## 11. 메인 달력 한 화면 개편·사진 EXIF 방향·OCR 견고성 (v0.1.3)

- **EXIF Orientation(1~8) 규칙**: Android Developers — `ExifInterface`(API 24+ `InputStream` 생성자,
  `TAG_ORIENTATION`)와 `android.graphics.Matrix`(회전 `postRotate`, 좌우 반전 `postScale(-1, 1)`),
  `Bitmap.createBitmap(source, x, y, w, h, matrix, filter)`.
  참고: `https://developer.android.com/reference/android/media/ExifInterface`,
  `https://developer.android.com/reference/android/graphics/Matrix`. 조사일 2026-12-26 (Asia/Seoul).
- 순수 Java `PhotoOrientation.java`가 1~8 방향의 시계 방향 회전(0/90/180/270)·회전 뒤 좌우 반전(2·4·5·7)·
  가로세로 교환(5~8)을 표로 정리했고, `MainActivity.decodeScanBitmap`이 `ExifInterface`로 태그를 읽어
  `Bitmap.createBitmap(..., matrix, true)`로 픽셀에 적용합니다. `BitmapFactory`는 EXIF 방향을 적용하지 않습니다.
- **tessdata 무결성**: v0.1.1에서 번들한 공식 `tesseract-ocr/tessdata_fast` `kor`·`eng`의 SHA-256
  (`OcrSpec.TRAINEDDATA_SHA256`)을 기기에 복사한 파일과 복사 직후 임시 파일에 대조합니다(`java.security.MessageDigest`).
- **한 화면 달력**: Android Developers — `ScrollView#setFillViewport(true)`(뷰포트보다 짧은 자식을 뷰포트 높이로 재측정)와
  `LinearLayout` 가중치(높이 `0dp`, `weight 1`)로 주 행이 남은 높이를 나눠 갖습니다.
  참고: `https://developer.android.com/reference/android/widget/ScrollView`.
- **스캔 탭 아이콘** `res/drawable/op_ic_photo.xml`: Material Design icon `image`(Apache-2.0, `THIRD_PARTY_NOTICES.md` 28절).
- 탭 구성: 캘린더 · 급여·통계 · 스캔 · 설정(4탭). 하단 독 칸 폭 `NarrowLayout.tabCellWidthDp = (min(520, w−40) − 8) / 4`.

## 12. HTML5 빈 주석·CDATA·SharedPreferences 타입 안전·달력 칸 예산 (v0.1.4)

- **HTML5 빈 주석·주석 끝·CDATA**: WHATWG HTML Standard — Tokenization의 Comment start state /
  Comment start dash state (`<!-->`·`<!--->`는 abrupt-closing-of-empty-comment로 즉시 닫힘), Comment end bang
  state (`--!>`로 주석 끝), CDATA section state (`<![CDATA[` ~ `]]>`).
  참고: `https://html.spec.whatwg.org/multipage/parsing.html#tokenization`. 조사일 2026-12-26 (Asia/Seoul).
  문자 스캐너(`htmlConstructEnd`·`commentEnd`)와 바이트 스캐너(`htmlSkip`)가 같은 규칙을 따릅니다.
- **`SharedPreferences` 타입 안전**: Android Developers — `SharedPreferences`(`getAll()`은 값 타입을 바꾸지 않은
  `Map<String, ?>` 복사본을 돌려주며, `getInt`/`getLong`/`getString`/`getBoolean`은 저장된 타입과 다르면
  `ClassCastException`을 던집니다). 참고: `https://developer.android.com/reference/android/content/SharedPreferences`.
  순수 Java `SafePrefs.java`가 `getAll()` 맵에서 `instanceof`로 타입을 확인해 읽습니다.
- **달력 칸 세로 예산**: Android Developers — `ScrollView#setFillViewport(true)`·`LinearLayout` 가중치 행(높이 `0dp`,
  `weight 1`). 화면 높이 추정에 `Configuration.screenHeightDp`·`screenWidthDp`를 사용하며, 상태 표시줄·내비게이션 바
  48dp는 보수적 여유입니다. 참고: `https://developer.android.com/reference/android/content/res/Configuration`.
- **근무 복제**: `ShiftPlanner.copyShift`는 v0.0.5 `copyDay`와 같은 중복 규칙(`hasShift`: 날짜·근무지·시작·종료·결근)을
  한 건에 대해 적용합니다. 새 외부 라이브러리·권한은 없습니다.

## 13. 심링크·0바이트 스트림·문서 중간 U+FEFF·다이얼로그 창 폭 (v0.1.5)

- **ZIP 구조 검사 (`apkFileIntact`)**: ZIP APK의 로컬 파일 헤더 서명(`PK\x03\x04` / 빈 아카이브 `PK\x05\x06`)과
  End of Central Directory record(`PK\x05\x06`, 22바이트 + 주석 최대 65,535바이트)를 확인합니다. 코드는 자매 앱
  PadRemote v0.1.1·PadGuard v0.1.2의 `apkFileIntact`와 같은 규칙입니다(PKWARE APPNOTE 4.3.6·4.3.16 형식).
- **심볼릭 링크 방어**: Android Developers — `java.nio.file.Files.isSymbolicLink(Path)` (API 26+, minSdk 28)로 링크
  자체를 확인하며 `File.delete()`는 링크 대상을 따라가지 않고 링크 항목만 지웁니다. `java.io.File`의
  `getCanonicalFile()`으로 업데이트 디렉터리 밖을 거부하는 기존 검사(`UpdateProvider.resolveApk`)는 유지하고 링크를
  먼저 거부합니다. 참고: `https://developer.android.com/reference/java/nio/file/Files#isSymbolicLink(java.nio.file.Path)`,
  `https://developer.android.com/reference/java/io/File#getCanonicalFile()`.
- **0바이트 스트림 방어**: Java `InputStream.read(byte[])` 계약은 입력이 아직 없을 때 0을 돌려줄 수 있고, EOF는 -1입니다.
  Android 문서 제공자(SAF `DocumentsProvider`)가 0을 계속 돌려주는 경우 `while ((n = read(buf)) > 0)`는 EOF로 오인하고
  `if (n == 0) continue`는 무한히 맴돕니다. `BackupValidator.readAll`·`ScanIntake.readLimited`는 일시적 0은 이어 읽고
  64번 연속 0이면 IOException으로 끝내며 NextStop v0.1.2 `BackupFiles.read`와 같은 규칙입니다. 참고:
  `https://developer.android.com/reference/java/io/InputStream#read(byte[])`.
- **문서 중간 U+FEFF(BOM)**: Unicode Standard U+FEFF ZERO WIDTH NO-BREAK SPACE(BOM)은 문서 맨 앞에만 의미가 있고
  본문 중간에는 보이지 않는 서식 문자(Cf)입니다. `DocumentParser.stripInvisible`은 U+FEFF와 제로폭 문자
  U+200B~200D·U+2060을 지웁니다(키 정리 `GeminiOcr.stripKeyNoise`와 같은 글자 집합).
- **JSON 문자열 제어문자**: RFC 8259 7절 “Strings” — U+0000~U+001F는 문자열 안에서 이스케이프해야 합니다.
  `Json.Parser.readString`은 날것 제어문자를 줄·칸과 함께 거부합니다. 참고: `https://www.rfc-editor.org/rfc/rfc8259#section-7`.
- **다이얼로그 창 폭**: 모든 다이얼로그 창 = `min(520, screenWidthDp − 32)` dp(`NarrowLayout.dialogWindowWidthDp`).
  화면 회전은 `android:configChanges`에 `orientation|screenSize|screenLayout|smallestScreenSize`가 있어 액티비티가
  재생성되지 않으므로 `onConfigurationChanged`에서 열린 창 폭을 다시 적용합니다. 참고:
  `https://developer.android.com/reference/android/app/Activity#onConfigurationChanged(android.content.res.Configuration)`.
- **터치 목표 48dp**: Material Design Accessibility — 최소 터치 목표 48×48dp. 작은 버튼(`smallButton`) 최소 높이를
  44dp에서 48dp로 올렸습니다. 참고: `https://support.google.com/accessibility/android/answer/7101858`.
- **스캔 사본 정리**: `cache/scans/capture.jpg`(`ScanProvider`)와 `cacheDir/scan_photo.bin`은 앱 전용 임시 파일이며
  결과 수신·종료·새 시작 시 지웁니다. 새 외부 라이브러리·권한은 없습니다.

## 14. 고아 .part 6시간 경계·Lang.format 단일 패스·U+2028/U+2029·요약 배지 (v0.1.6)

- **고아 `.part` 보존 시간**: Android Developers — `java.io.File#lastModified()`(마지막 수정 시각, ms)와
  `File#delete()`(디렉터리 항목만 삭제). 업데이트 폴더의 `PayCal-*.apk.part`는 중단된 쓰기 조각일 수 있으므로,
  마지막 수정 뒤 6시간(`AppUpdater.PART_STALE_MS = 6L * 60L * 60L * 1000L`)이 지난 것만 정리합니다.
  `nowMs - modified <= PART_STALE_MS`이면 보존(정확히 6시간 포함)하고, 기준 시각을 받는
  `cleanupStaleApks(File, String, long)`으로 테스트에서 경계를 고정합니다. 심볼릭 링크(`Files.isSymbolicLink`)는
  진행 중인 다운로드가 될 수 없으므로 시각과 무관하게 링크 자체만 지웁니다. 참고:
  `https://developer.android.com/reference/java/io/File#lastModified()`,
  `https://developer.android.com/reference/java/nio/file/Files#isSymbolicLink(java.nio.file.Path)`.
- **`Lang.format` 단일 패스 치환**: 템플릿(`{0}`·`{1}`·`{2}` …)을 왼쪽에서 오른쪽으로 한 번만 훑고 치환값을 결과에 바로
  붙여 다시 훑지 않으므로, 인자 안의 `{2}` 같은 글자가 재치환되지 않습니다(포맷 문자열 인젝션 방지). 새 외부 라이브러리 없음.
- **유니코드 줄바꿈 U+2028·U+2029**: Unicode Standard — U+2028 LINE SEPARATOR, U+2029 PARAGRAPH SEPARATOR는
  줄 구분자(Line_Break=ZL/ZP)입니다. RFC 8259 7절은 JSON 문자열 안에서 U+0000~U+001F만 금지하므로 U+2028·U+2029는
  허용되지만, 한 줄 배지·CSV 셀·HMAC/임베드 안전을 위해 `Json.quote`가 `\u2028`·`\u2029`로 이스케이프하고
  `PayStore.cleanText`가 복원 때 줄바꿈(`\n`)으로 정리합니다(`unsafeCharCount`·`BackupValidator` 경고에 포함).
  `PayStore.csv`는 U+2028·U+2029가 든 셀을 따옴표로 감싸고, `startsLikeFormula`는 화면에 줄바꿈으로 보이는 이 문자로
  시작하는 셀도 수식 위험으로 봅니다. `AppUpdater.parseSha256Text`는 CRLF·LF·단독 CR·U+2028·U+2029를 모두 줄로 나눕니다.
  참고: `https://www.rfc-editor.org/rfc/rfc8259#section-7`,
  `https://www.unicode.org/reports/tr14/`.
- **JSON 중첩 상한 64단계**: `Json.Parser.MAX_DEPTH = 64` — 읽기 전용 백업 파서가 거대하게 중첩된 입력에서
  `StackOverflowError`로 앱을 죽이지 않도록 65단계에서 `ParseException`으로 거부합니다. `BackupValidator`는 사전 검증에서
  같은 오류를 줄·칸과 함께 안내합니다. 참고: `https://www.rfc-editor.org/rfc/rfc8259#section-9`(구현 한계 허용).
- **OCR 실패 안내 공통 문구**: `OcrSpec.EMPTY_TEXT_MESSAGE`·`OOM_MESSAGE`·`DEFAULT_FAILURE_MESSAGE`와 순수 Java
  `OcrMessages`가 기기 안 OCR(Tesseract4Android)과 Gemini API 두 경로의 문장을 하나로 모읍니다. `OutOfMemoryError`는
  앱을 종료시키지 않고 메모리 부족 안내로 바꾸며, `LocalOcr.prepare`는 사본·축소/확대 중 메모리 부족 시 중간 비트맵을
  정리하고 원본으로 계속합니다. 참고: `https://developer.android.com/reference/java/lang/OutOfMemoryError`.
- **급여·통계 요약 배지 (`PaySummaryBadges`)**: 기존 `GoalProgress`·`PayStats`의 값을 짧은 문구로 요약해
  `급여·통계` 탭 정산 요약 카드에 `tag` 배지로 표시합니다. 색은 기존 팔레트 토큰(`op_success`/`op_success_container`,
  `op_warning`/`op_warning_container`, `op_primary_container`/`op_on_primary_container`)만 사용하며 단색 무채색 배경
  규칙을 바꾸지 않습니다. 접근성 설명은 배지마다 `setContentDescription`으로 붙입니다. 새 권한·새 외부 라이브러리 없음.

## 15. HTML 속성 따옴표 짝(prevSig)·전각/아랍어 숫자 거부·NOFOLLOW_LINKS·백업 스탬프 (v0.1.7)

- **HTML 속성 따옴표 상태 기계 (`AppUpdater.attrStep`·`ATTR_DQ/SQ/EQ`)**: HTML Standard §13.2.5.32~38 “Attribute name state / After
  attribute name state / Before attribute value state / Attribute value (double-quoted) state” — 따옴표 있는 속성 값은 `=` 뒤
  Before attribute value state에서 `"` 또는 `'`를 만났을 때만 시작하고, 속성 이름 자리의 `"`는 속성 이름 글자(parse error)로 취급됩니다.
  예전 스캐너는 따옴표 밖에서 만난 모든 `"`·`'`를 값 따옴표로 열어, 닫힌 인용부호 뒤 홀로 남은 따옴표(`<a x="1" ">`)가 다음 `>`를
  요소 끝으로 보지 못하고 다음 canonical 요소를 앞 링크에 삼켰습니다(prevSig 버그). `findElementEnd`·`elementAttrStateAt`·
  `advanceCandidate`가 같은 상태 기계를 씁니다. 참고: `https://html.spec.whatwg.org/multipage/parsing.html#tokenization`.
- **전각·아랍어-인도 숫자 우회 거부 (`Json.isAsciiInt`, `DateTimeInput`, `GlassOpacity`, `AppUpdater.leadingInt`, `DocumentParser`)**:
  Java `Long.parseLong`/`Integer.parseInt`는 `Character.digit(ch, radix)`를 사용해 Unicode Nd 숫자(FULLWIDTH ０-９ U+FF10~FF19,
  ARABIC-INDIC ٠-٩ U+0660~0669)를 그대로 숫자로 읽습니다. RFC 8259의 JSON 숫자는 ASCII 0-9만 허용하고, 백업 문자열 값·시각 입력·
  버전 비교·문서 금액은 ASCII 정수만 의미가 있으므로 파싱 전에 `'0' <= c <= '9'`인지 확인합니다. `Json.isHex4`는 계속 ASCII 4자리
  hex(0-9a-fA-F)만 허용합니다. 참고: `https://www.rfc-editor.org/rfc/rfc8259#section-6`,
  `https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/Character.html#digit(int,int)`.
- **`NOFOLLOW_LINKS` 열기 (TOCTOU 방어)**: `java.nio.file.Files.newInputStream(Path, OpenOption...)`에
  `LinkOption.NOFOLLOW_LINKS`를 넘기면 경로가 심볼릭 링크일 때 `IOException`으로 거부됩니다(Unix `O_NOFOLLOW`, API 26+, minSdk 28).
  `isSymlink` 검사와 열기 사이에 링크로 바뀌는 경쟁(TOCTOU)을 막기 위해 `AppUpdater.fileMatchesSha256`·`MainActivity` 캐시 읽기·
  `LocalOcr.sha256Hex`가 이 방식으로 엽니다. 참고:
  `https://developer.android.com/reference/java/nio/file/Files#newInputStream(java.nio.file.Path,java.nio.file.OpenOption...)`,
  `https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/nio/file/LinkOption.html`.
- **BOM-only 파일 empty 처리 (`BackupValidator.EMPTY_MESSAGE`·`CORRUPT_PREFIX`)**: Unicode BOM(U+FEFF)만 있는 파일·공백+BOM만 있는
  파일은 BOM을 뗀 뒤 내용이 비므로 빈 입력과 같은 문장으로 안내합니다. 문법 오류는 공통 접두와 `Json.ParseException`의 줄·칸을 붙입니다.
  참고: `https://www.unicode.org/versions/latest/corebook/ch5/`.
- **마지막 JSON 백업 스탬프 (`BackupStamp`)**: 성공한 JSON 백업(클립보드 복사·파일 저장)의 시각(ms)·근무지·근무·템플릿 수를
  `atMs|workplaces|shifts|templates` 한 문자열로 `SharedPreferences`에 두고 설정 `내보내기 · 백업` 카드에 한 줄로 표시합니다.
  `Label`은 `java.time.LocalDateTime` + 기기 시간대(`ZoneId.systemDefault()`). 저장값 숫자는 ASCII 0-9만 받고, 없거나 깨졌으면
  `아직 JSON 백업을 저장한 적이 없습니다.`를 보여 줍니다. 새 권한·새 외부 라이브러리 없음.

## 16. canonical rel 따옴표 인식·백업 날짜/id 규칙·멈춘 스트림 문구·문서 분석 스탬프 (v0.1.8)

- **HTML5 속성 토크나이저로 canonical rel 판정 (`AppUpdater.isCanonicalElement`·`isHtmlSpace`)**: HTML Standard §13.2.5.32~38 “Attribute name state /
  After attribute name state / Before attribute value state / Attribute value (double-quoted) state” — 속성은 태그 이름 뒤에서 공백·`/`로 구분해 읽고,
  따옴표로 시작하는 값은 다음 같은 따옴표까지가 속성 값입니다. 예전에는 요소 글자 전체에서 ` rel=`을 찾아 다른 속성 값 안의 글자
  (`<link title=" rel='canonical'">`)를 canonical로 오인해 진짜 canonical 링크를 가짜 요소가 이겼습니다. 이제 `rel` 속성 이름과 값이 `canonical`일 때만 canonical로 봅니다.
  참고: `https://html.spec.whatwg.org/multipage/parsing.html#tokenization`.
- **HTML5 DOCTYPE 내부 서브셋·빈 주석·`--!>`·CDATA**: HTML Standard §13.2.5.42~54 — DOCTYPE은 첫 `>`에서 끝나며(내부 서브셋 `[ … ]` 안의 선언도 같은 bogus-DOCTYPE
  구간에 들어갑니다) 그 안의 링크는 요소가 아닙니다. 빈 주석 `<!-->`·`<!--->`는 여는 즉시 닫히고, 주석은 `-->`·`--!>`로 끝나며(`--!-`·`--!!`는 끝이 아님),
  `<![CDATA[…]]>`는 `]]>`까지 한 구역입니다. `tagFromHtml`(문자)과 `readHtmlTag`(바이트) 두 경로가 같은 결과를 냅니다.
- **ISO-8601 날짜 `yyyy-MM-dd` (`Shift.isIsoDate`, `BackupValidator.parseDate`)**: `java.time.LocalDate.parse`는 `-2026-12-10` 같은 부호 붙은 해도 읽으므로,
  백업 복원·검증은 정확히 10자리 ASCII(0-9와 4·7번째 `-`)만 날짜로 봅니다. 백업 항목 id·날짜는 `PayStore.cleanText` 뒤 값으로 판정해 `PayStore.decode`와 같은 규칙을 씁니다.
  참고: `https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/time/LocalDate.html#parse(java.lang.CharSequence)`.
- **멈춘 0바이트 스트림 안내 (`BackupValidator.STALLED_MESSAGE`, `ScanIntake.STALLED_MESSAGE`)**: 문서 제공자(`ContentProvider`/`DocumentsProvider`)의 `InputStream.read(byte[])`가
  0을 돌려주는 것은 EOF가 아닙니다. 일시적 0은 이어 읽고, 64번 넘게 0만 돌려주면 `IOException`으로 끝내며, 백업 복원과 사진 읽기가 같은 문장
  (`파일을 끝까지 읽지 못했어요(저장소 응답 없음). 파일을 다시 골라 주세요.`)으로 안내합니다. 참고:
  `https://developer.android.com/reference/java/io/InputStream#read(byte%5B%5D)`.
- **Activity 재생성·SAF 결과 전달 (`MainActivity`)**: `android:configChanges`(orientation·screenSize·uiMode 등)로 회전·테마 설정 변경은 액티비티를 재생성하지 않고,
  테마 버튼 `recreate()`에는 `onSaveInstanceState`로 `pendingExportKind`·`exportNotice`를 넘깁니다. SAF 결과는 `onActivityResult`(재생성 뒤에도 `onResume`보다 먼저)에서
  `cacheDir/pending_export.txt`를 한 번 읽고 지웁니다. 새 저장이 실패하면 지난 성공 안내를 지웁니다. 참고:
  `https://developer.android.com/guide/components/activities/activity-lifecycle`.
- **마지막 문서 분석 스탬프 (`ScanStamp`)**: 사진 OCR·붙여넣기 자동 분석의 시각(ms)·결과(성공·항목 없음·글자 읽기 실패)·항목 수를 `atMs|outcome|fields` 한 문자열로
  `SharedPreferences`에 두고 스캔 탭 카드에 한 줄로 표시합니다. 숫자는 ASCII 0-9만 받고, 없거나 깨졌으면 `아직 문서를 분석한 적이 없습니다.`를 보여 줍니다.
  `ShiftSearch.normalizeQuery`는 80자 경계가 서로게이트 쌍의 앞쪽 절반이면 이모지를 통째로 버립니다. 새 권한·새 외부 라이브러리 없음.

## 17. 백업 변경 감지 힌트·rel 토큰 목록·스트림 비ASCII·링크된 updates 폴더 (v0.1.9)

- **백업 이후 변경 감지 (`BackupStamp.changeHint`)**: 마지막 JSON 백업의 근무지·근무·템플릿 수(`atMs|workplaces|shifts|templates`)와
  지금 수를 견주어 모두 같으면 `지금과 같음 · 백업한 뒤 기록 수가 그대로입니다.`, 하나라도 다르면
  `이후 변경됨 — 다시 백업하세요 · 근무 35 → 38건`처럼 바뀐 항목만 근무지→근무→템플릿 순서로 적습니다. 현재 건수는 `encode`와 같은 규칙으로
  음수 0·상한 `MAX_COUNT`(9,999,999)로 자릅니다. 숫자는 ASCII 0-9만 받고, 저장값이 없거나 깨졌으면 null(힌트 없음).
  화면에서는 `Views.caption` 줄바꿈 한 줄에 `op_warning`(달라졌을 때) 색입니다. 새 권한·새 외부 라이브러리 없음.
- **HTML `rel` 토큰 목록 (`AppUpdater.relHasCanonical`)**: WHATWG HTML Standard “rel attribute — unordered set of unique space-separated tokens”
  (`https://html.spec.whatwg.org/multipage/links.html#linkTypes`). `rel`은 ASCII 공백(space·tab·LF·FF·CR)으로 나눈 토큰 목록이며 한 토큰이 정확히
  `canonical`이면 canonical 링크입니다. `rel="canonical alternate"`·`rel="alternate canonical"` 인정, `canonicalize`·`canonicalx`·`xcanonical` 거부,
  비ASCII 공백 U+00A0은 HTML5 토큰 구분자가 아니므로 거부합니다.
- **바이트 스캐너 비ASCII 처리 (`AppUpdater.canonicalTagOf`)**: UTF-8 멀티바이트(예: NBSP C2 A0)를 ASCII 공백으로 바꾸면 `rel` 값이 토큰으로 쪼개져
  문자 경로(`tagFromHtml`·`isCanonicalElement`)와 판정이 달라집니다. 비ASCII 바이트는 토큰 구분자가 아닌 U+FFFD로 바꿔 두 경로가 같은 판정을 하게 했습니다.
- **링크된 `updates` 디렉터리 (`AppUpdater.cleanupStaleApks`)**: `java.nio.file.Files.isSymbolicLink`로 디렉터리 자체가 링크인지 먼저 보고, 링크면
  `listFiles()`로 대상을 따라가지 않고 0을 돌려줍니다. `storeVerifiedApk`의 `isSymlink(dir)` 거부(`unsafe cache dir`)와 함께, 링크를 통한 다른 폴더의
  `PayCal-*` 파일 삭제·덮어쓰기를 막습니다. 참고: `https://developer.android.com/reference/java/nio/file/Files#isSymbolicLink(java.nio.file.Path)`.
- **0바이트 스트림·`.part` 경계 재확인**: `readHtmlTag`는 0바이트만 64번 돌려준 뒤 정상 바이트가 오면 그대로 읽고, 65번째 0에서 `IOException`으로 끝납니다.
  `cleanupStaleApks`는 `PART_STALE_MS`(6시간)를 넘은 `.part`만 지우고 정확히 6시간은 보존합니다.

## 18. 태그 안 따옴표 속성 값의 주석 오인·ABOUT 정돈·달력 요약 두 줄 (v0.2.0)

- **HTML 태그 안 따옴표 속성 값과 주석 (`AppUpdater.htmlSkip`)**: WHATWG HTML Standard §13.2.5 "Tokenization" — "Attribute value (double-quoted) state"에서는
  `<`·`!`·`-`가 글자 그대로 속성 값에 들어가며 주석·선언·CDATA를 열지 않습니다(`https://html.spec.whatwg.org/multipage/parsing.html#attribute-value-double-quoted-state`).
  문자열 경로 `tagFromHtml`은 `findElementEnd`가 따옴표를 존중해 `<a title="<!--">…<link rel="canonical">`에서 canonical을 찾았지만,
  바이트 스캐너 `readHtmlTag`의 `htmlSkip`은 태그 안/따옴표 상태를 보지 않아 `<!--`를 주석으로 열어 뒤의 canonical을 삼켰습니다.
  v0.2.0은 `htmlState`에 `tagQuote` 칸을 더해(길이 6) `<` 뒤 첫 글자부터 `sub = 5`(태그 안)로 보고, 같은 `attrStep` 규칙으로
  따옴표를 `=` 뒤에서만 열고 따옴표 밖 `>`에서 태그를 닫습니다. 빈 선언 `<!>`는 제 `>`에서 닫히고, bogus 선언(`<!…`) 안의 `<`는
  선언을 다시 시작하지 않습니다(HTML5 "Bogus comment state": `>`까지 한 구역). 참고: `https://html.spec.whatwg.org/multipage/parsing.html#bogus-comment-state`.
- **ABOUT 앱 정보 카드 (`AppFacts.versionLine`·`featureSummary`)**: 카드 설명 줄은 설치된 `versionName`을 `현재 버전 v0.2.0`으로 보여 주고(v 접두·공백 정리,
  빈 값은 `버전 정보 없음`), 기능 요약은 4탭(캘린더 · 급여·통계 · 스캔 · 설정)과 주휴수당·가산·공제 계산·사진 OCR·JSON 백업·GitHub 업데이트를 한 줄로 적습니다.
  기존 `summaryBadge`·`permissionsLine`·`dataLine`은 그대로입니다. 새 권한·새 외부 라이브러리 없음.
- **달력 요약 두 줄 예산 (`NarrowLayout.CALENDAR_SUMMARY_DP`)**: 12sp 글자가 좁은 화면에서 두 줄로 줄바꿈해도 잘리지 않도록
  요약 줄 높이 예산을 22dp에서 40dp(12sp × 1.15 × 2)로 늘리고 `CALENDAR_CHROME_DP`를 224로 했습니다.
  360×640 한 화면 달력 주 행은 6주 달 62.3dp·5주 달 75.0dp이며, `calendarCellFit`(칩 1~상한·급여 줄·`+N`) 불변식은 그대로입니다.
- **코어 경계 재확인 (`PayStore`·`BackupStamp`·`ScanStamp`·`DocumentParser`·`OcrMessages`)**: `cleanText`/`unsafeCharCount`의
  NUL·U+2028·짝 없는 서로게이트 U+FFFD·U+FFFE/FFFF 처리, 스탬프 16/17자리 시각·상한 9,999,999·`ScanStamp` 항목 1~99·결과/항목 일치,
  월급 209시간 역산(고용노동부 월 소정근로시간 209시간)·중간 BOM 제거·`truncate` 서로게이트 경계, `OcrMessages` 공통 문구를 JVM 테스트로 고정했습니다.
  참고: `https://www.moel.go.kr/` (월 소정근로시간 209시간), `https://www.unicode.org/versions/latest/corebook/ch5/`.

## 19. 한글 제목 코드 포인트 예산·MAX_AT_MS·C1 제어 문자·O_NOFOLLOW·복원 요약 (v0.2.1)

- **canonical 요소 예산을 글자(코드 포인트)로 (`AppUpdater.CANONICAL_WINDOW`·`windowStartCodePoints`·`countCodePoints`)**: WHATWG Encoding Standard의 UTF-8은
  한글(U+AC00–U+D7A3)을 3바이트로 적으며, 연속 바이트는 `10xxxxxx`(`(b & 0xC0) == 0x80`)입니다
  (`https://encoding.spec.whatwg.org/#utf-8`). 예전 스트림 스캐너는 canonical 요소 창을 400**바이트**로 세어 마커 앞에 한글 제목이 있으면
  문자열 경로(400글자)와 답이 갈렸고(한글 130자 ≈ 390바이트 + 속성 이름 → 400바이트 초과), 한글 1400자(4200바이트) 제목은 두 경로 모두 놓쳤습니다.
  v0.2.1은 두 경로 모두 **글자(코드 포인트) 4096** 예산으로 세고, 스트림 경로는 연속 바이트를 새 글자로 세지 않습니다.
  `<link title="한글…" rel="canonical" href="…">`를 한글 1400자까지 canonical로 읽고 4200자는 버립니다. 창 끝의 조각 태그(`v0.2.`)는 문자열 경로
  `firstTagInCutElement`도 버립니다. `RING_SIZE`는 4096글자×4바이트×2 + 마커 14 + 태그 96을 담도록 65536입니다.
- **HTML5 `rel` 토큰과 수직 탭 (`AppUpdater.relHasCanonical`·`isHtmlSpace`)**: WHATWG HTML Standard “space-separated tokens”의 ASCII whitespace는
  U+0009 TAB·U+000A LF·U+000C FF·U+000D CR·U+0020 SPACE 다섯뿐이며(`https://infra.spec.whatwg.org/#ascii-whitespace`) 수직 탭(U+000B)은 구분자가 아닙니다.
  `rel="canonical\u000balternate"`·`rel="\u000bcanonical"`은 canonical이 아니고, NBSP(U+00A0)·U+2028·U+3000·U+0085·U+009B도 한 토큰입니다.
- **TOCTOU 방어 (`UpdateProvider.openFile`·`AppUpdater.storeVerifiedApk`)**: Android `android.system.Os.open(path, flags, mode)`에 `OsConstants.O_NOFOLLOW`를
  주면 마지막 경로 요소가 심볼릭 링크일 때 `ELOOP`으로 실패합니다(`man 2 open`의 `O_NOFOLLOW`, Android API 21+ `android.system.Os`/`OsConstants`).
  연 fd를 `Os.fstat(fd).st_mode`의 `S_ISREG`로 확인하고 `ParcelFileDescriptor.dup(fd)`로 넘긴 뒤 `Os.close(fd)` 합니다(`ParcelFileDescriptor.open(f, …)`은
  경로를 다시 열어 링크를 따라갑니다). `storeVerifiedApk`는 남은 `.part`(심볼릭 링크·일반 파일·하드 링크)를 먼저 지우고 새 파일로 만들며,
  연 직후 `isSymlink`·`isRegularNoFollow`(java.nio.file `Files.readAttributes(…, NOFOLLOW_LINKS)`)로 다시 확인합니다.
- **스탬프 시각 상한 (`BackupStamp.MAX_AT_MS`·`ScanStamp.MAX_AT_MS`)**: `253402300799999`(9999-12-31 23:59 UTC)에서 UTC+14:00(태평양 키리티마티)의
  14시간을 뺀 `253402250399999`를 상한으로 두면, 세계 어느 시간대에서도 `yyyy-MM-dd HH:mm`의 연도가 네 자리(9999)입니다.
  16~18자리 `atMs`(예: `9999999999999999`)는 다섯~여덟 자리 연도를 만들므로 `parse`가 깨진 값(null)으로 거부하고 `encode`·`label`은 보정합니다.
- **C1 제어 문자 (`Json.quote`·`PayStore.cleanText`·`unsafeCharCount`)**: Unicode C1 Controls(U+0080–U+009F — U+0085 NEXT LINE, U+009B CONTROL SEQUENCE
  INTRODUCER)은 `Character.isISOControl`이 참입니다(`https://www.unicode.org/reports/tr44/`). RFC 8259는 U+0000–U+001F만 이스케이프 없이 못 쓰지만,
  v0.2.1은 C1도 `\uXXXX`로 이스케이프해 내보내고(`parse`는 원문 C1도 읽음) 복원 때 `cleanText`가 지웁니다.
- **복원 완료 요약 (`RestoreDelta`, `MainActivity.applyRestoredBackup`)**: 복원 전 이 기기의 기록 수와 복원 뒤 기록 수, 마지막 JSON 백업(`BackupStamp`)의 기록 수를
  견주어 바뀐 항목만 `근무지 1 → 2개 (+1개)`·`근무 5 → 38건 (+33건)`처럼 적습니다. 영속 상태·권한 변화 없음.
- **복귀 재렌더 (`MainActivity.lastRenderedDay`)**: `render()`가 마지막으로 그린 `LocalDate.now()`를 기록하고 `onResume`은 오늘과 다르면(자정) 다시 그립니다.
  `LocalDate.now()`는 기기 기본 시간대(`java.time.ZoneId.systemDefault()`)를 씁니다. 새 권한·새 외부 라이브러리 없음.

## 20. 잔여 TOCTOU·HTML5 숫자 참조·ASCII 대소문자·SHA-256 백업 지문 (v0.2.2)

- **`AppUpdater.apkFileIntact` — NOFOLLOW_LINKS 단일 열기 + 위치 지정 읽기**: `java.nio.file.LinkOption.NOFOLLOW_LINKS`를 여는 연산에 주면 마지막 경로 요소가
  심볼릭 링크일 때 열기가 실패합니다(OpenJDK `FileChannel.open(Path, OpenOption...)`·Linux `open(2)`의 `O_NOFOLLOW`). 예전 `RandomAccessFile(file, "r")`은
  `isSymlink` 확인 뒤 경로를 다시 열어 TOCTOU가 있었습니다. v0.2.2는 `Files.readAttributes(…, NOFOLLOW_LINKS)`의 `isRegularFile`(`isRegularNoFollow`)로 먼저 거르고,
  열린 **같은 채널**에서 `ch.size()`와 위치 지정 읽기 `ch.read(ByteBuffer, long position)`으로 머리 4바이트·EOCD 꼬리 창을 읽습니다.
  참고: `https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/nio/channels/FileChannel.html#open(java.nio.file.Path,java.nio.file.OpenOption...)`, `man 2 open`.
- **`ScanProvider.openFile` — `Os.open(O_NOFOLLOW)` + `Os.fstat` `S_ISREG` + `ParcelFileDescriptor.dup`**: android.system.Os/OsConstants(API 21+)의
  `O_NOFOLLOW`·`O_CLOEXEC`·`O_CREAT`·`O_TRUNC`·`O_WRONLY`·`S_ISREG`를 씁니다. `ParcelFileDescriptor.open(File, int)`은 경로를 다시 열어 링크를 따르므로,
  연 fd를 `fstat`으로 확인한 뒤 `dup`으로 넘기고 원래 fd는 `Os.close` 합니다(UpdateProvider v0.2.1과 같은 패턴). 새 권한·새 외부 라이브러리 없음.
- **HTML5 숫자 문자 참조 (`AppUpdater.decodeNumericCharRefs`)**: WHATWG HTML Standard §13.2.5.80 “Numeric character reference state”
  (`https://html.spec.whatwg.org/multipage/parsing.html#numeric-character-reference-end-state`) — 결과 코드 포인트 0x00·서로게이트·0x10FFFF 초과는 U+FFFD,
  0x80–0x9F는 “numeric character reference end state”의 windows-1252 표(0x80→U+20AC €, 0x85→U+2026 …, 0x9F→U+0178 Ÿ, 표에 없는 0x81·0x8D·0x8F·0x90·0x9D는 그대로).
  속성 값에서 세미콜론이 없고 다음 글자가 `=` 또는 ASCII 영숫자면 문자 참조가 아닙니다. 숫자 참조는 HTML5 ASCII 공백(U+0009·U+000A·U+000C·U+000D·U+0020)을 만들 수 있고,
  windows-1252 매핑 결과는 어느 것도 ASCII 공백이 아닙니다(`https://infra.spec.whatwg.org/#ascii-whitespace`). 이름 있는 참조(&amp; 등)는 해석하지 않습니다.
- **ASCII 전용 대소문자 (`AppUpdater.asciiEqualsIgnoreCase`)**: Unicode 특수 케이스(터키어 U+0131 ı → I, U+0130 İ ↔ i, Kelvin U+212A K → k) 때문에
  `String.equalsIgnoreCase`·`toLowerCase(Locale.ROOT)`는 비ASCII 글자를 ASCII와 같다고 봅니다(`Character.toUpperCase` 참고:
  `https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/lang/Character.html#toUpperCase(char)`). v0.2.2는 ASCII A–Z만 접어
  `rel` 속성 이름·`canonical` 토큰·hex 비교를 합니다. AppUpdater에서 `String.equalsIgnoreCase` 호출을 제거했습니다.
- **SHA-256 내용 지문 (`PayStore.backupSignature`·`BackupStamp` 5칸)**: NIST FIPS 180-4 SHA-256(`https://csrc.nist.gov/pubs/fips/180-4/upd1/final`)으로
  `exportedAt`만 고정값(`SIGNATURE_EXPORTED_AT`, 2000-01-01T00:00:00+00:00)으로 바꾼 `PayStore.encode` 문자열을 해시합니다. 같은 내용이면 백업 시각이 달라도 같은 지문,
  메모·시급·시간·이름 등이 바뀌면 다른 지문입니다. 스탬프 형식은 `atMs|workplaces|shifts|templates|signature`(소문자 hex 64자)이며, v0.1.7~v0.2.1의 4칸 값은 지문 null로 읽어
  건수만 비교합니다(하위 호환). 영속 상태·권한 변화 없음.
- **복원 요약 지문·360dp (`RestoreDelta`)**: 복원 전·뒤 지문과 마지막 JSON 백업 지문을 비교합니다. 안내창 내부 폭 272dp(360dp 화면, `NarrowLayout.dialogInnerWidthDp`)
  안에서 가장 긴 토큰도 들어가고 공백에서 줄바꿈하며, 본문(`op_text_secondary`)·힌트(`op_warning`) 대비는 WCAG 2.1 AA(4.5:1) 이상입니다.
  참고: `https://www.w3.org/TR/WCAG21/#contrast-minimum`.


## 21. 폼 버튼 고정·커스텀 달력·숫자 전용 피커·정규직 월급제 (v0.2.3)

- **폼 다이얼로그 높이 상한 (`MainActivity.FormDialogBox`·`showFormDialog`, `NarrowLayout.DIALOG_MAX_HEIGHT_PERCENT`)**:
  Android `LinearLayout`의 가중치(weight)는 부모가 준 높이에서 자식 높이를 뺀 나머지를 배분합니다. `ScrollView`를 `new LinearLayout.LayoutParams(-1, 0, 1f)`로 두면
  남는 높이만 차지하고 뒤에 붙은 버튼 행(`LayoutParams(-1, -2)`, weight 0)은 항상 아래에 남습니다. 다만 `Dialog` 창이 `WRAP_CONTENT`일 때
  측정 모드가 `UNSPECIFIED`면 가중치 자식이 0px가 되고, `AT_MOST(화면 전체)`면 짧은 폼까지 화면 높이를 다 채웁니다. 그래서 v0.2.3은
  커스텀 `LinearLayout` 서브클래스가 `onMeasure`에서 `MeasureSpec.makeMeasureSpec(상한, MeasureSpec.AT_MOST)`로 상한을 주고(상한 = 화면 높이의 85%,
  `https://developer.android.com/reference/android/view/View.MeasureSpec`), 내용이 짧아 스크롤이 필요 없으면 스크롤 영역을 잠시 `WRAP_CONTENT`·weight 0으로 다시 재 상자를
  내용만큼만 키웁니다(`https://developer.android.com/reference/android/widget/LinearLayout.LayoutParams`).
- **커스텀 월간 달력 (`openDatePicker`·`CalendarGrid.build`)**: 기존 `android.app.DatePickerDialog`·`R.style.AppTheme_Picker`의 `datePickerStyle`/`datePickerMode`는
  제조사 테마(ColorOS·One UI)에서 무시되거나 다른 모양(원형 시계판 등)으로 열릴 수 있어, 앱이 직접 그린 불투명 다이얼로그(제목 + `<`/`>` 달 이동 + 일~토 요일 + 날짜 격자)로 바꿨습니다.
  격자·공휴일·오늘·요일 색은 이미 앱 달력이 쓰는 순수 Java `CalendarGrid.build`/`dateTone`(일~토 시작, `java.time`)을 그대로 씁니다.
  날짜 표시·저장은 기존 `DateTimeInput.dateLabel`/`formatDate`(ISO `yyyy-MM-dd`)입니다.
- **숫자 전용 24시간 피커 (`openTimePicker`·`timeNumberPicker`)**: `android.widget.NumberPicker` 두 개(시 0~23·분 0~59)로 숫자만 바꿉니다.
  `setFormatter(v -> String.format(Locale.ROOT, "%02d", v))`로 두 자리를 보이고, `setWrapSelectorWheel(true)`로 순환하며,
  `setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS)`로 숫자를 누르면 내부 입력칸에 포커스가 가 키보드로 직접 입력할 수 있습니다
  (`https://developer.android.com/reference/android/widget/NumberPicker`, `https://developer.android.com/reference/android/view/ViewGroup#FOCUS_AFTER_DESCENDANTS`).
  저장 형식은 기존 `HH:MM`(`DateTimeInput.minutesOf`·`timeLabel`) 그대로입니다.
- **정규직(월급제) 데이터 (`Workplace.baseSalary`·`monthlyOffDays`, `PayStore` `"baseSalary"`/`"monthlyOffDays"`)**: 월 기본급(원/월, 기본 0 — 0이면 기존 시급제)과
  한 달 고정 휴무일(0~31, 예: 주 1회=4·주 2회=8)은 참고·요약 표시용 값입니다. 예전 백업에 없는 필드는 `Json.num(…, 0)`으로 0을 읽어 하위 호환되며,
  `MAX_BASE_SALARY = 1,000,000,000원`·`MAX_MONTHLY_OFF_DAYS = 31` 밖의 값은 `PayStore.decode`가 자르고 `BackupValidator`가 경고합니다.
  `backupSignature`는 `encode` 문자열의 SHA-256이라 새 필드도 자동으로 지문에 들어갑니다.
- **월급제 계산 (`PayCalculator`)**: 월급제는 월 급여에 주휴수당이 포함된 것으로 보고 별도 주휴수당을 더하지 않습니다(주휴 관련 판정은 `WeeklyAudit.STATUS_SALARY`로 분리).
  세전 = 월 기본급 + 5인 이상 연장·야간·휴일 가산수당(근로기준법 제56조, 기존과 같은 기준) + 식대(비과세) - 결근 차감, 공제는 식대를 뺀 과세 대상에 기존 3.3%·4대보험 요율
  (v0.0.2절·§10)을 그대로 적용합니다. 월급제는 시급 최저임금과 직접 비교하지 않습니다. 가산수당의 환산 시급은 입력 시급이 있으면 그 시급, 없으면
  월 기본급 ÷ 209시간(고용노동부 월 소정근로시간 209시간, 18절과 같은 출처) 반올림입니다(`PayRules.salaryHourlyRate`). 시급제(`baseSalary == 0`) 계산식은 변경하지 않았습니다.
  새 권한·새 외부 라이브러리 없음.


## 22. 시급·월급 모드 분리·추가 지급·차감·연차·벤치마크 (v0.2.4)

- **월 비과세 식대 200,000원 한도 (`PayRules.MEAL_NONTAX_MONTHLY_LIMIT`·`mealNonTaxFree`·`mealTaxableExcess`)**:
  「소득세법」 제12조 제3호 러목 — 근로자가 받는 **월 20만원 이하의 식사대**는 비과세
  (`https://law.go.kr/LSW/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1001059372`). 국세청 「소득세 집행기준 12-0-5」 ④ —
  식사대를 월 20만원 이상 받으면 **월 20만원까지** 비과세, 초과분은 과세(`https://www.intn.co.kr/news/articleView.html?idxno=2042858`).
  PayCal은 월 고정 식대 중 200,000원까지를 비과세로 보고 초과분만 과세 대상에 더합니다.
- **퇴직금 간편 계산 (`PayEstimate.severance`·`PayEstimate.NOTE`)**: 「근로자퇴직급여 보장법」 제8조 제1항 — 계속근로기간 1년에 대하여
  30일분 이상의 평균임금(`https://www.law.go.kr/lsLinkCommonInfo.do?chrClsCd=010202&lsJoLnkSeq=1030452303`).
  고용노동부 퇴직금 계산 공식 `퇴직금 = (1일 평균임금 × 30일) × (재직일수 ÷ 365)`
  (`https://www.easylaw.go.kr/CSP/csp1/lifeLawDetail/getLifeLawDetail.do?csmfldSeq=999&itrfldNo=3&itritmNo=2&itrrlNo=1`, `https://moel.go.kr/retirementpayCal.do`).
  1년 미만은 법정 퇴직금 대상이 아니라는 안내를 함께 보여 줍니다. 평균 월급 ÷ 30을 1일 평균임금으로 단순화한 **참고치**이며,
  실제 퇴직 전 3개월 임금·상여금 배분·통상임금 보정(근로기준법 제2조 제2항)은 반영하지 않습니다.
- **통상시급 자동 환산 (`PayRules.salaryHourlyRate(baseSalary, fixedAllowance)`)**: 월 소정근로 209시간(주 40시간 + 주휴 8시간 × 4.345) 기준은
  21절·18절과 같은 고용노동부 월 환산 기준입니다. 월 고정 수당을 통상임금에 포함해 `(월 기본급 + 월 고정 수당) ÷ 209`(반올림)로 환산하고,
  사용자가 통상시급을 직접 입력하면 그 값을 우선합니다.
- **연차·반차 유급 처리 (`Shift.leaveType`)**: 연차 유급 8시간·반차 유급 4시간은 소정근로시간(1일 8시간, `PayRules.DAILY_FULL_MINUTES`)을 기준으로 한
  PayCal의 단순화 규칙입니다. 시급제는 `유급 시간 × 시급`(가산 없음), 월급제는 월 기본급에 포함으로 추가 금액이 없습니다. 무급휴가는 급여 0·결근 차감 없음.
- **벤치마크 기능 목록**: 하우머치(가불·상여·연차 내역, 주휴·야간·연장·휴일수당), TICA(대타·결근·유급/무급 휴무·연차 기록),
  기그(시급·월급, 특근수당, 연차·휴무·결근, 퇴직금 계산기), 시프티(연차·반차 등 휴가 유형, 과세·비과세 항목, 기타 공제),
  카피오(월별 정산), 스텝노트(고정수당·당월수당, 반차 4시간), 위스토어(항목별 계산방법이 적힌 급여명세서, 식대 월 20만원 비과세),
  도토(알바 근무·급여 기록), PayTools(209시간 통상시급·비과세 수당), 월급계산기끝판왕(연봉·퇴직금 계산기) —
  조사 날짜·링크·반영/보류 항목은 [`docs/BENCHMARK.md`](BENCHMARK.md)에 정리했습니다.
- **계산식 한 줄 (`PayFormula`)**: 위스토어의 "항목마다 계산방법이 적힌 급여명세서" 벤치마크. `연장 2.0h × 11,962원 × 0.5`처럼
  이미 계산된 금액을 사람이 검산할 수 있게 수식 문자열만 새로 만들었습니다. 새 외부 라이브러리·새 권한 없음.


## 23. 다이얼로그 높이 예산·달력 스와이프·정직원 자동 연장·휴무·휴가·예상 급여명세서 (v0.2.6)

- **달력 좌우 스와이프 (`CalendarSwipe`)**: Android `ViewConfiguration.getScaledTouchSlop()`으로 탭과 드래그를 가르고,
  가로 이동이 세로의 1.3배를 넘을 때만 좌우 밀기로 봅니다. 48dp 이상 끌거나 120dp/s 이상의 가로 플링이면 달을 바꿉니다
  (`https://developer.android.com/reference/android/view/ViewConfiguration#getScaledTouchSlop()`,
  `https://developer.android.com/reference/android/view/MotionEvent`). 밀기가 확정되면 자식에 `ACTION_CANCEL`을 보내
  날짜 칸 클릭·길게 누르기와 겹치지 않게 합니다.
- **연도·월 선택 (`MonthPicker`)**: 플랫폼 `DatePickerDialog` 대신 기존 커스텀 `NumberPicker`(`https://developer.android.com/reference/android/widget/NumberPicker`)를
  두 개(연도 ±10년·월 1~12) 두고 `setFormatter(v -> v + suffix)`로 `2026년`·`12월`을 표시합니다. 범위 밖 선택은 범위 안으로 맞춥니다.
- **다이얼로그 높이 예산 (`DialogLayout`·`CappedScrollView`)**: `ScrollView`의 `LayoutParams`를 측정 중 바꾸지 않고
  `MeasureSpec`(`AT_MOST`)으로 최대 높이를 정합니다(`https://developer.android.com/reference/android/view/View#MeasureSpec`).
  예산은 화면 높이의 85%(기존 `NarrowLayout.dialogMaxHeightPx`)와 창 높이 중 작은 값이며, 스크롤 밖(제목·버튼·패딩)을 뺀 나머지에
  최소 72dp를 보장합니다.
- **정직원 기본 출퇴근 시간과 자동 연장 1.5배 (`RegularHours`)**: 근로기준법 제50조(근로시간)·제53조(연장근로 한도)와
  통상임금의 월 소정근로시간 209시간 환산(기존 18·21·22절과 같은 고용노동부 기준)을 PayCal의 단순화 모델로 적용했습니다.
  기본 시간 창 밖 근무는 통상시급 × 1.5, 그중 22:00~06:00(근로기준법 제56조 제3항 야간근로) 겹침은 +0.5배를 더합니다
  (`https://www.law.go.kr/lsSc.do?section=&menuId=1&subMenuId=15&tabMenuId=81&eventGubun=060101&query=근로기준법#undefined`).
  월 기본급은 근무 건수와 무관하게 고정이며, 실제 급여명세서·단체협약·취업규칙에 따라 달라질 수 있는 참고 계산입니다.
- **정기 휴무·유급 휴가 (`LeaveEntry`·`LeaveBalance`)**: 근로기준법 제55조(휴일)·제60조(연차 유급휴가)의 개념을 단순화해,
  근무지마다 연간 유급휴가 일수(기본 15일, 0.5일 단위)와 한 달 고정 휴무일 수를 두고 연차 1일·반차 0.5일·경조사·병가(차감 선택)를
  기록합니다. 유급휴가 사용은 급여 차감이 없고 무급 휴가는 급여가 없습니다. 정기 휴무 사용/남음은 사용자가 정한 월 고정 휴무일 기준입니다.
- **내 예상 급여명세서·실제 입금액 비교 (`Payslip`)**: 근로기준법 제48조(임금 명세서)에서 요구하는 지급 항목·공제 항목 구분을 참고해,
  실제 명세서를 받기 전 예상 금액을 같은 항목으로 미리 보여 주고 실제 입금액과의 차이를 비교합니다(참고용 예상치).


## 24. 특근·공휴일 급여·접이식 설정·컴팩트 버튼 (v0.2.7)

- **공휴일 급여 (`holidayPayMode`)**: 근로기준법 제55조(휴일)와 제56조(휴일근로 가산 — 8시간 이내 0.5배, 8시간 초과 1.0배)의 단순화 모델입니다.
  월급제 정직원은 기본급에 공휴일 유급이 포함된 것으로 보는 `legal`(법정 기준)이 기본이고, 사업장이 별도로 정한
  **빨간날 별도 1.5배** 같은 추가수당형은 사용자가 근무지 편집에서 `extra_15`를 직접 골랐을 때만 적용합니다(참고 계산).
  기존 v0.2.6까지는 `RegularHours` 기본 시간 창이 설정된 월급제에서 공휴일 분기를 건너뛰어 0원이 되던 버그가 있었습니다.
- **특근 수당 (`specialWorkExtra`)**: 휴무일(정기·추가 휴무일 또는 고정 휴무 초과) 근무를 별도 표시로 두고, 월급제는 통상시급 × 1.5,
  시급제는 5인 이상일 때 0.5배 가산으로 계산합니다. 실제 사업장 규정(대체휴무·포괄임금 등)에 따라 달라질 수 있는 참고 계산이며,
  같은 시간을 기본 시간 창·공휴일 가산과 중복 계산하지 않는 것을 원칙으로 합니다(`extra_15`만 명시적으로 각각 더함).
- **접이식 설정 (`SettingsGroups`)**: 외부 출처 없이 앱 내부 UI 규칙입니다. 묶음 오른쪽 요약은 저장된 테마·OCR 키 유무·마지막 백업 시각
  (`BackupStamp`)·업데이트 확인 결과(`UpdateCenter`)에서 실시간으로 만듭니다.
- **컴팩트 동작 버튼 (`compactActionButton`·`actionPair`)**: 13sp·34dp 높이·캡슐(999)·1dp 테두리·8dp 간격으로, Material 3 터치 영역
  지침(48dp)보다 작은 시각 크기를 아래 줄 배치와 간격으로 보완하는 앱 내부 규칙입니다.


## 25. 버튼·다이얼로그 글자 크기 예산·Gemini 키 정규화·백업 검증 확장 (v0.2.8)

- **버튼·다이얼로그 크기 예산 (`DialogLayout`·`Views`)**: Material Design 3 접근성 지침의 최소 터치 영역(48dp,
  `https://m3.material.io/foundations/accessible-design/accessibility-basics`)과 Android TextView 글자 크기 단위(sp,
  `https://developer.android.com/guide/topics/resources/more-resources#Dimension`)를 참고해, PayCal은 48dp 접근성 높이는
  입력칸·목록 행에만 두고 동작 버튼은 **14sp·40dp**(시각 크기)와 8dp 간격으로 줄였습니다. 다이얼로그 제목 17sp·본문 14sp·여백 20dp,
  업데이트 릴리스 요약 560자, `CappedScrollView` 최소 72dp 규칙은 기존 23절(`DialogLayout`·`CappedScrollView`)을 그대로 따릅니다.
  외부 라이브러리·권한 추가 없음.
- **Gemini API 키 헤더 (`GeminiOcr.recognizeAt`·`redact`)**: Google Gemini API 공식 문서의 키 전달 방식(`x-goog-api-key` 헤더,
  `https://ai.google.dev/gemini-api/docs/api-key`)을 따르며, 저장(`OcrPrefs.saveGeminiKey`)과 호출(`recognizeAt`) 모두
  `normalizeKey`(BOM·제로폭 문자 제거)로 같은 키를 씁니다. 오류 문구에서 키를 가리는 `redact`도 정규화 키와 원문 키를 함께 가립니다.
- **백업 검증 (`BackupValidator`)**: v0.2.6에서 추가된 `leaves`(휴무·휴가)·`deposits`(월별 실제 입금액) 배열까지 `PayStore.decode`와
  같은 규칙으로 사전 검증합니다(§23의 다이얼로그 높이 예산·휴무·휴가 기록, §24의 특근·공휴일 급여와 같은 자체 데이터 규칙).
  비절단(서로게이트 쌍) 규칙은 유니코드 UTF-16 대리 쌍(`https://www.unicode.org/glossary/#surrogate_pair`)을 따릅니다.
- **업데이트 문구 (`SettingsGroups.updateSubtitle`)**: 시맨틱 버전 비교(`AppUpdater.isNewer`)로 프리릴리스·직접 설치 버전을
  잘못 안내하지 않습니다. 외부 출처 없이 앱 내부 규칙입니다.


## 26. 시스템 글꼴 배율 상한·가로 버튼 폭·달력 칸 예산·업데이트 요약 (v0.2.9)

- **시스템 글꼴 배율 상한 (`FontScale`·`Views.textSize`)**: Android의 `TextView.setTextSize(float)`는 sp를
  `DisplayMetrics.scaledDensity`(= density × `Configuration.fontScale`)로 곱하므로, 기기 글꼴을 1.5×·2.0×로 키우면
  앱이 지정한 17sp·14sp가 그대로 두 배가 되어 다이얼로그·버튼·달력 칸 예산을 넘었습니다. v0.2.9부터는
  `TextView.setTextSize(TypedValue.COMPLEX_UNIT_PX, px)`로 픽셀을 직접 지정하고 시스템 배율을
  **다이얼로그 1.25× · 버튼/칩/달력/입력칸/피커 1.2× · 페이지 1.25×** 안으로 자릅니다(최소 1.0×).
  Android 공식 문서의 sp 단위(`https://developer.android.com/guide/topics/resources/more-resources#Dimension`)와
  `Configuration.fontScale`(`https://developer.android.com/reference/android/content/res/Configuration#fontScale`)을 따릅니다.
  플랫폼 `NumberPicker`는 `Context.createConfigurationContext(Configuration)`로 fontScale을 1.2× 안으로 자른 Context에서 만듭니다.
- **가로 태블릿 동작 버튼 줄 폭 상한 (`NarrowLayout.ACTION_ROW_MAX_DP` = 420dp · `Views.actions`)**: Material 3의
  반응형 창 크기 지침(`https://m3.material.io/foundations/layout/applying-layout/window-size-classes`)에서 넓은 화면의
  단일 열 읽기 폭을 제한하는 관행을 참고해, 폭 600dp 이상 화면에서는 버튼 줄을 420dp로 자르고 오른쪽 정렬합니다.
  외부 라이브러리·권한 추가 없음.
- **달력 칸 세로 예산 (`NarrowLayout.calendarCellFit`)**: 날짜 원 + 공휴일 이름 + 휴무·휴가 태그 + 근무 칩 + `+N` +
  하루 예상 급여 줄을 화면 크기 6종 × 글꼴 배율 4종(1.0·1.3·1.5·2.0×)에서 검사하는 앱 내부 레이아웃 규칙입니다.
  자리가 부족하면 공휴일 이름 → 휴무·휴가 태그 순으로 접어 사용자가 적은 기록을 우선 보존합니다.
- **업데이트 팝업 요약 (`UpdatePopup.summaryChars`·`AppUpdater.summarizeBody`)**: 화면 폭·높이·글꼴 배율로 스크롤 영역의
  줄 수를 계산해 휴대폰 ≤320자·태블릿 ≤480자로 자르고, Markdown 표 구분줄(`|---|---|`)·수평선(`---`)·인용 기호(`>`)·
  인라인 링크 주소를 정리합니다(CommonMark 표· thematic break 표기, `https://spec.commonmark.org/0.31.2/`). 외부 출처 없이 앱 내부 규칙입니다.
- **로직·보안 수정 (`PayStore`·`PayRules`·`ShiftSearch`·`RecentMonths`·`DocumentParser`·`AppUpdater`)**: 백업 복원의
  long→int 캐스트 넘침 방지, `Long.MIN_VALUE` 표시, 꺼진 야간 가산 미적용, 잘못된 월·시각 방어, http/https 외 리다이렉트 거절은
  모두 순수 Java 규칙으로 기존 §23~§25의 백업·계산 규칙을 그대로 따릅니다. 외부 출처·권한 추가 없음.

## 27. 교차 감사 보안·파서·진행률·태블릿 버튼·실시간 글꼴 재계산 (v0.3.0)

- **JSON 제어 문자·유니코드 이스케이프 (`AppUpdater.string`)**: RFC 8259 §7의 "문자열 안에는 이스케이프되지 않은
  제어 문자 U+0000..U+001F를 넣을 수 없다" 규칙(`https://www.rfc-editor.org/rfc/rfc8259#section-7`)을 GitHub 릴리스 JSON
  파서에도 그대로 적용했습니다. `\uXXXX`는 4자리 ASCII 16진수만 인정하는 것도 같은 절의 문법입니다.
  백업 JSON 파서(`Json`)는 v0.1.5부터 같은 규칙을 씁니다.
- **보이지 않는 열 이름 (`AppUpdater.isBlankColumn`)**: Android `MatrixCursor`의 열 이름(`https://developer.android.com/reference/android/database/MatrixCursor`)
  요구사항에 맞춰 NBSP(U+00A0)·전각 공백(U+3000)·BOM(U+FEFF)·너비 0 문자(U+200B–U+200D·U+2060)만 있는 이름도 빈 이름으로
  처리합니다(Unicode `Character.isWhitespace`/`isSpaceChar` 기준). 외부 라이브러리·권한 추가 없음.
- **PEM 개인키 블록 가림 (`GeminiOcr.PRIVATE_KEY_BLOCK`)**: RFC 7468의 PEM 표기(`-----BEGIN … PRIVATE KEY-----`,
  `-----END … PRIVATE KEY-----`, `https://www.rfc-editor.org/rfc/rfc7468`)와 OpenPGP ASCII armor의
  `-----BEGIN PGP PRIVATE KEY BLOCK-----`(`https://www.rfc-editor.org/rfc/rfc4880#section-6`)를 한 구역으로 보고
  `••••`로 가립니다. 끝이 잘린 블록은 문자열 끝까지 가립니다. 짝 없는 UTF-16 서로게이트 제거는 Unicode 대리 쌍
  정의(`https://www.unicode.org/glossary/#surrogate_pair`)를 따릅니다.
- **업데이트 진행률 (`UpdateProgress`)**: `Content-Length`(RFC 9110 §8.6, `https://www.rfc-editor.org/rfc/rfc9110#section-8.6`)로
  전체 크기를 알 때만 퍼센트를 보여 주고, `done * 100` long 넘침을 실수 비율로 피하며, 마지막 100% 콜백을
  제한 시간과 상관없이 반드시 보냅니다. 외부 출처 없이 앱 내부 규칙입니다.
- **태블릿 세로 버튼 알약 (`DialogLayout.verticalButtonWidthSpec`)**: Material 3 반응형 창 크기 지침의 좁은 단일 열 관행을 참고해
  폭 600dp 이상 화면에서는 세로 버튼을 `WRAP_CONTENT` 알약으로, 폰에서는 `MATCH_PARENT` 전체 폭으로 둡니다
  (`https://m3.material.io/foundations/layout/applying-layout/window-size-classes`). 권한 추가 없음.
- **열린 다이얼로그 글꼴 실시간 재계산 (`Views.refitTextSizes`·`MainActivity.refitActiveDialogText`)**: `Configuration.fontScale`·
  `DisplayMetrics.density` 변경 시 Activity를 다시 만들지 않고(`android:configChanges`의 `fontScale|density`,
  `https://developer.android.com/guide/topics/manifest/activity-element#config`) 열린 다이얼로그의 TextView에
  `R.id.tag_text_spec` 태그로 기억한 `(sp, 상한)`을 v0.2.9의 `FontScale` 상한(1.25×/1.2×) 그대로 다시 적용합니다.
- **계산 감사 (`PayCalculator`)**: 월 고정 식대는 소득세법 시행령 제12조(월 20만 원 비과세 한도)와 `PayStore.MAX_FIXED_ALLOWANCE`
  한도(1억 원)를, 공휴일 가산은 v0.2.7의 `holidayPayMode` 규칙을 그대로 따릅니다. 휴가와 근무가 겹친 날은 고정 휴무 참고치
  계산에서 한 번만 뺍니다.


## 28. 예상 급여명세서 PNG·월별 입금 이력·감사 수정 (v0.3.1)

- **예상 급여명세서 PNG (`PayslipImage`·`PayslipRenderer`·`PayslipProvider`)**: Android `Bitmap`/`Canvas`(https://developer.android.com/reference/android/graphics/Bitmap,
  https://developer.android.com/reference/android/graphics/Canvas)로 앱 전용 캐시 파일을 만들어 공유 시트에는
  Android 콘텐츠 제공자·URI 임시 권한(`FLAG_GRANT_READ_URI_PERMISSION`, `android:grantUriPermissions`,
  https://developer.android.com/guide/topics/providers/content-provider-basics,
  https://developer.android.com/reference/android/content/Intent#FLAG_GRANT_READ_URI_PERMISSION)으로만 한 파일을 넘깁니다.
  저장은 저장소 접근 프레임워크(SAF, `ACTION_CREATE_DOCUMENT`, https://developer.android.com/training/data-storage/shared/documents-files)를
  써서 저장소 권한을 추가하지 않습니다. 파일 열기는 `O_NOFOLLOW`·`fstat(S_ISREG)`·`dup`으로 TOCTOU를 막는 v0.2.1 `UpdateProvider` 패턴을
  그대로 따릅니다. 말줄임은 Unicode 대리 쌍(https://www.unicode.org/glossary/#surrogate_pair)을 반으로 가르지 않고,
  PNG 압축은 `Bitmap.CompressFormat.PNG`(https://developer.android.com/reference/android/graphics/Bitmap.CompressFormat)입니다.
  외부 라이브러리·권한 추가 없음.
- **월별 예상 vs 실제 입금 이력 (`DepositHistory`)**: 표시 규칙(일치/덜 들어옴/더 들어옴, 차액 = 실제 − 예상)은 v0.2.6 `Payslip`의
  입금액 비교 규칙을 그대로 쓰고, 예상 실수령액은 v0.2.3~v0.2.7의 `PayCalculator` 정산 기간(`PayCycle.rangeFor`)·추가 지급·차감 규칙을
  그대로 따릅니다. 저장·백업은 v0.2.6의 `deposits` 배열(`PayStore`·`BackupValidator`)을 바꾸지 않고 읽기만 합니다.
- **감사 수정 (`DateTimeInput`·`MoneyInput`·`ShiftSearch`·`PayStore`)**: `24:00`만 00:00으로 보는 시각 규칙은 v0.2.9 `DocumentParser`와
  같은 규칙입니다. 금액 입력은 18자리 이하만 `Long.parseLong`으로 읽고 더 긴 숫자는 `Long.MAX_VALUE`로 포화시켜 호출부 한도
  (`PayStore.MAX_ADJUSTMENT_AMOUNT` 1억 원)로 자릅니다. `ShiftSearch`의 특근 수당·공휴일 특근 제외는 v0.2.7 특근·공휴일 규칙
  (`PayRules.SPECIAL_WORK_HOURLY_RATE`·`HOLIDAY_LEGAL`)과 `PayCalculator.calculate`의 날짜별 급여 식을 그대로 맞췄습니다.
  CSV 근무기록은 `PayCalculator`와 같은 등록 근무지 근무만 적습니다(RFC 4180 CSV 인용은 v0.0.4 그대로).

## 29. 주 52시간 진행·근무지 보관·정산 기간 프리셋·반복 패턴·근무 겹침 점검 (v0.3.2)

- **주 40시간·52시간 (`WeeklyLimit`)**: 근로기준법 제53조(연장 근로의 제한 — 1주 40시간 외 12시간 한도,
  https://www.law.go.kr/법령/근로기준법/제53조)을 화면 표시 기준으로 삼습니다. 주 경계는 월요일 00:00~일요일 24:00이며,
  자정을 넘긴 근무는 실제 일한 날짜별로 나눠 셉니다. 계산은 앱 내부 순수 Java 규칙이고 외부 데이터 없음.
- **근무 겹침·짧은 휴식 점검 (`ScheduleCheck`)**: 근로기준법 제59조(연장·야간·휴일 근로의 제한 — 근로자대표와 서면 합의 시
  11시간 이상 연속 휴식, https://www.law.go.kr/법령/근로기준법/제59조)의 11시간 연속 휴식 기준을 참고한 권고 안내입니다.
  기능 발굴은 2026 교대·근무 앱 공개 비교(Shift It, Shift Pay & Rota, WorkShift 기능 소개 — 겹치는 근무·짧은 휴식·과로 경고)에서 했고,
  규칙·문구는 앱 내부에서 정했습니다.
- **급여 정산 기간 프리셋 (`PayPeriod`)**: `매월 1일~말일` / `전월 16일~당월 15일` / `사용자 지정 시작일(1~28일)`.
  기존 `PayCycle.rangeFor`(정산 월 = 기간이 시작하는 달)는 그대로 두고, 전월 16일~당월 15일만 정산 월 = 기간이 끝나는 달로 계산합니다.
  외부 출처 없는 전자세금계산서·급여 실무 관행을 단순화한 앱 내부 규칙입니다.
- **보관(archive)·`payPeriodMode` 저장**: JSON 백업에 기본값이 아니면 키를 더하는 확장 방식(키가 없으면 기본값)으로, v0.1.0 `Json`·v0.2.2 `backupSignature`·
  v0.0.4 `BackupValidator` 규칙을 그대로 따릅니다. 외부 서비스·계정 없음.
- **반복 근무 패턴 (`PatternFill`)**: RRULE의 주간 요일 반복(`FREQ=WEEKLY;BYDAY=…`, RFC 5545 §3.3.10,
  https://www.rfc-editor.org/rfc/rfc5545#section-3.3.10) 개념을 참고했고, 기간(시작일~종료일, 최대 366일) 안에서 고른 요일에만 채우는 단순 규칙으로 구현했습니다.

## 30. 실시간 수당·빠른 필터·월간 근무표 공유·교차 보안 감사 (v0.3.3)

- **출근 중 실시간 수당 (`LivePay`)**: 경과 분 = 지금 시각 − 출근 시각(음수·뒤로 간 시계 0, 24시간 상한 1440분, `Long` 뺄셈 넘침 포화),
  휴게는 경과 안에서만 빼며 시급제는 (경과 − 휴게) × 시급·60 반올림, 월급제는 v0.2.6 `RegularHours.split`(기본 출근·퇴근 시간 창 밖
  연장 1.5배 + 야간 연장 0.5배)의 같은 식을 그대로 씁니다. 갱신은 Android `Handler.postDelayed`(30초)로만 하고
  Activity가 화면에서 사라질 때(`onPause`) 콜백을 제거합니다 — 새 권한·백그라운드 서비스 없음
  (https://developer.android.com/guide/components/activities/activity-lifecycle#onpause).
- **근무 기록 빠른 필터 (`ShiftSearch`)**: 필터 정의는 앱 내부 규칙입니다 — 전체 / 연장(시급제 1일 8시간 초과, 월급제 기본 시간 밖) /
  특근(`specialWork`) / 야간(22:00~06:00 `Shift.rawNightMinutes`) / 휴무·휴가(휴가·결근 근무 + `LeaveEntry`) / 메모. 합계의 세전 추정액은
  v0.0.9·v0.2.9·v0.3.1 `ShiftSearch.estimateDayGross` 식을 그대로 씁니다.
- **월간 근무표 텍스트 공유 (`ScheduleShare`)** — 자체 벤치마크 발굴: 2026-12-27 `web_search`로 확인한 국내 근태·급여 앱 소개에서
  "근무표 다운로드"·"급여명세서 발송"·"월 근태 마감"이 반복적으로 나오는 기능이라는 점을 참고했습니다 —
  시프티 근태관리 사용 후기·주요 기능 (https://reviewinsight.blog/2025/02/06/%EC%8B%9C%ED%94%84%ED%8B%B0-%EA%B7%BC%ED%83%9C%EA%B4%80%EB%A6%AC-%EC%86%94%EB%A3%A8%EC%85%98-%EC%82%AC%EC%9A%A9-%ED%9B%84%EA%B8%B0-%EB%B0%8F-%EC%A3%BC%EC%9A%94-%EA%B8%B0%EB%8A%A5/),
  시프티 알바 근태관리 앱 선택 가이드 (https://shiftee.io/ko/blog/article/part-timer-attendance-management-and-payroll-guide),
  알바 관리프로그램 비교 — 주휴·4대보험 경계 (https://impactflow.kr/post/part-time-staff-management-program-comparison).
  그중 급여 계산기가 아닌 "메신저로 바로 보내는 근무표 글"만 작은 실용 기능으로 채택했습니다(규칙·문구는 앱 내부에서 정함).
- **RFC 8259 숫자 문법**: JSON number = [ minus ] int [ frac ] [ exp ], int = zero / ( digit1-9 *DIGIT ), frac = "." 1*DIGIT,
  exp = ("e"/"E") [ "+"/"-" ] 1*DIGIT (https://www.rfc-editor.org/rfc/rfc8259#section-6). `Json`·`AppUpdater` 두 파서가 같은 규칙으로
  `01`·`-01`·`1.`·`.5`·`1e`·`+1`을 거부합니다.
- **버전 숫자 안전 비교 (`AppUpdater.compareNumeric`)**: SemVer 2.0.0 §11.4.2 "numeric identifiers are compared numerically"
  (https://semver.org/#spec-item-11)의 숫자 식별자 비교를 `int` 범위와 무관하게 앞 0 제거·자릿수·사전순으로 구현했고,
  전각·아랍어-인도 숫자는 v0.1.7 규칙대로 ASCII 숫자로 보지 않습니다.
- **비밀 키-값 가림 (`GeminiOcr.redact`)**: 로그·오류 문구에 자격 증명을 남기지 않는다는 OWASP Logging Cheat Sheet 권고
  (https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html)에 맞춰 따옴표로 감싼 password·token·cookie·session_id 등
  키-값의 값을 `••••`로 가립니다. OpenPGP 개인키 블록 머리말 `-----BEGIN PGP PRIVATE KEY BLOCK-----`은 OpenPGP 메시지 형식
  (RFC 4880 §6.2 Armor Headers, https://www.rfc-editor.org/rfc/rfc4880#section-6.2)을 따릅니다.
- **업데이트 요약 (`SettingsGroups.updateSubtitle`)**: 캐시된 최신 버전이 현재 설치 버전보다 오래되면(직접 새 버전 설치 등)
  v0.2.8부터 쓰는 `AppUpdater.isNewer` 비교로 "최신"을 보여 주도록 회귀 테스트를 고정했습니다.


## 31. 공휴일 미리보기·고정 휴무/연차 요약·목표 실수령액 역산·4대 출력물 교차 일치 (v0.3.4)

- **다가오는 공휴일 미리보기 (`HolidayPreview`)**: 공휴일 표·짧은 이름은 v0.0.1부터 쓰는 `Holiday`(관공서의 공휴일에 관한 규정·우주항공청 월력요항,
  `Holiday.java` 머리말 근거)를 그대로 씁니다. 60일 창과 날짜 차이는 `java.time.LocalDate.plusDays`·`ChronoUnit.DAYS.between`
  (https://docs.oracle.com/javase/8/docs/api/java/time/LocalDate.html, https://docs.oracle.com/javase/8/docs/api/java/time/temporal/ChronoUnit.html)으로
  세어 12월→1월 해 넘김과 윤년 2월 29일을 정확히 셉니다.
- **고정 휴무·연차 잔여 한 줄 요약**: 정기 휴무 사용은 v0.2.6 `LeaveBalance.regularOffUsed`, 유급휴가는 `LeaveBalance.paidLeaveForYear`
  (연차 1일·반차 0.5일·경조사·병가 차감 1일, 기존 연차·반차 표시 근무 포함)를 그대로 씁니다 — 새 계산 규칙을 만들지 않았습니다.
  글자 폭·줄 수 어림(ASCII 0.62em·한글 1.0em)은 v0.3.1 `DepositHistory.cellTextWidthDp`와 같은 근사입니다.
- **4대 출력물 교차 일치(Golden)**: 화면·PNG 명세서의 지급/공제 합계는 근로기준법 시행령 제27조의2(임금명세서 교부)가 요구하는
  임금 항목별 금액·공제 항목별 금액과 차감액을 합산해 보여 준다는 원칙(https://www.law.go.kr/법령/근로기준법시행령)에 맞춰
  「지급 합 − 결근 차감 = 세전 합계, 공제 항목 합 = 공제 합계, 세전 − 공제 = 실수령」이 1원까지 맞도록 정리했습니다.
- **목표 실수령액 역산 (`NetTarget`)** — 자체 벤치마크 발굴: 2026-12-27 `web_search`로 본 알바 급여 앱 리뷰·비교에서
  「계산 옵션이 실제 명세서와 안 맞아 대조가 어렵다」, 「세금이 얼마 빠지는지 한눈에 안 보인다」는 불편이 반복됐습니다 —
  하우머치 - 알바 필수앱 불편 리뷰 분석 (https://pro-problem-human.com/app/%ED%95%98%EC%9A%B0%EB%A8%B8%EC%B9%98-%EC%95%8C%EB%B0%94-%ED%95%84%EC%88%98%EC%95%B1/),
  2026 알바 급여 계산기 추천 비교 (https://grow.utrip.kr/p/2026-%ec%95%8c%eb%b0%94-%ea%b8%89%ec%97%ac-%ea%b3%84%ec%82%b0%ea%b8%b0-%ec%b6%94%ec%b2%9c-%eb%b9%84%ea%b5%90),
  주휴수당 계산기 비교 (https://jumanni.com/%EC%A3%BC%ED%9C%B4%EC%88%98%EB%8B%B9-%EA%B3%84%EC%82%B0%EA%B8%B0-%EB%B9%84%EA%B5%90/),
  알바 급여 계산 앱·계산기 비교 (https://manezy.epicode.co.kr/compare.html).
  세전 → 실수령(공제)을 이미 계산하는 PayCal에서 그 반대 방향(목표 실수령 → 필요한 세전·통상시급)을 같은 `PayCalculator.deductionsFor`
  식으로 풀었습니다(규칙·문구는 앱 내부에서 정함). 통상시급 209시간 환산은 고용노동부 최저임금 월 환산 기준시간(209시간)을 그대로 씁니다.
- **`AppUpdater.parseReleaseJson` 뒤따르는 쓰레기 거부**: JSON text는 값 하나 뒤에 공백만 허용합니다 — RFC 8259 §2
  (https://www.rfc-editor.org/rfc/rfc8259#section-2) `JSON-text = ws value ws`. `Json.parse`와 같은 규칙으로 맞췄습니다.
- **SemVer 프리릴리스 숫자 비교**: SemVer 2.0.0 §11.4.2 "numeric identifiers are compared numerically"
  (https://semver.org/#spec-item-11) — `beta.2 < beta.10`을 회귀 테스트로 고정했습니다.
- **`GeminiOcr.redact` 접두사 비밀 키 값 가림**: OWASP Logging Cheat Sheet(자격 증명을 로그에 남기지 않는다,
  https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html)에 맞춰 `access_token=`, `client_secret=`,
  `Authorization: Bearer …` 같은 쿼리 문자열·폼 본문·로그의 키-값 값도 `••••`로 가립니다(client_id는 비밀이 아니므로 제외).
- **접근성**: 달력 탭 컴팩트 카드와 두 줄에 화면 읽기용 설명을 붙입니다 — Android 접근성 안내
  (https://developer.android.com/guide/topics/ui/accessibility/apps).


## 32. 입금 차액 문의 초안·최근 6개월 누적 요약·공제 방식별 비교·JSON 엄격 감사 (v0.3.5)

- **입금 차액 문의 초안 (`DepositInquiry`)**: 2026-12-27 `web_search`로 확인한 하우머치 리뷰·비교 글에서
  「계산 옵션이 실제 명세서와 안 맞아 대조가 어렵다」, 「급여명세서를 받으면 예상 금액과 항목별로 비교해 보세요 — 차이가 날 때 흔한 원인은
  주휴수당 포함 여부·야간/연장 가산율·4대보험 공제 시작 시점, 차액이 크면 근무일지와 급여명세서를 들고 확인해 보라」는 안내가 반복됐습니다 —
  하우머치 - 알바 필수앱 불편 리뷰 (https://mwm.ai/apps/haumeoci-alba-pilsuaeb/1480145356),
  하우머치 - 알바 필수앱 App Store 리뷰 (https://apps.apple.com/kr/app/%ED%95%98%EC%9A%B0%EB%A8%B8%EC%B9%98-%EC%95%8C%EB%B0%94-%ED%95%84%EC%88%98%EC%95%B1/id1480145356),
  하우머치 급여·4대보험 정리 (https://naw.stoen13.com/%ed%95%98%ec%9a%b0%eb%a8%b8%ec%b9%98-%ec%96%b4%ed%94%8c%ec%9d%80-%eb%8b%a4%ec%96%91%ed%95%9c-%ec%97%85%ec%a2%85%ec%97%90%ec%84%9c-%ec%9d%bc%ec%9e%90%eb%a6%ac%eb%a5%bc-%ec%b0%be%ea%b3%a0%ec%9e%90/).
  문의 문구(인사 → 예상·실제·차액 → 명세서 확인 부탁 → 기록 시간 요약 → 감사 인사)는 앱 내부에서 정했고, 금액·시간은
  `PayCalculator.Result`·`Payslip` 값만 그대로 씁니다. 문구는 기기 안에서만 만들고 복사·공유는 사용자가 누를 때만 일어납니다(새 권한 없음).
- **최근 6개월 누적 요약 (`PeriodTotals`)**: 새 계산 규칙을 만들지 않고 v0.0.1 `PayCalculator.calculate`·v0.3.2 `PayPeriod.rangeFor`·
  `PayAdjustment`를 그대로 불러 6개월을 합산합니다. 월평균을 기록이 있는 달 수로 나누는 방식은 v0.0.7 `RecentMonths`와 같습니다.
  공통 추가 지급·차감을 `공통` 줄로 분리해 「근무지별 합 + 공통 = 전체 합」이 되도록 한 것은 v0.3.4 CSV Golden 대조에서 확인한
  합계 구조(근무지별 합에 공통 추가 지급의 공제를 더하면 세전·공제·실수령이 1원까지 일치)를 이어받은 것입니다.
- **공제 방식별 실수령 비교 (`TaxCompare`)** — 자체 벤치마크 발굴: 같은 리뷰에서 「4대보험 또는 3.3%를 취향에 따라 반영할 수 있는 점이 좋다」,
  정리 글에서 「하우머치 세금 설정에서 4대보험과 3.3% 중 하나를 고를 수 있으니 계약 형태에 맞게 선택해야 한다」고 설명하는데도
  두 방식의 실수령 차이를 한눈에 보여 주는 곳이 없었습니다. 공제는 기존 `PayCalculator.deductionsFor`(3.3%: 소득세 3%+지방소득세 0.3%,
  4대보험: 2026 근로자 요율 국민연금 4.75%·건강보험 3.595%·장기요양 건강보험료의 13.14%·고용보험 0.9%, 원 단위 버림 후 10원 미만 절사)를
  그대로 씁니다. 출처: 위 하우머치 App Store 리뷰·stoen 정리(https://naw.stoen13.com/%ed%95%98%ec%9a%b0%eb%a8%b8%ec%b9%98-%ec%96%b4%ed%94%8c%ec%9d%80-%eb%8b%a4%ec%96%91%ed%95%9c-%ec%97%85%ec%a2%85%ec%97%90%ec%84%9c-%ec%9d%bc%ec%9e%90%eb%a6%ac%eb%a5%bc-%ec%b0%be%ea%b3%a0%ec%9e%90/).
- **JSON 엄격 타입·유한 숫자·쉼표 문법**: JSON text는 값 하나 뒤 공백만 허용하고(`JSON-text = ws value ws`), 객체·배열의 쉼표는 항목 사이에만
  옵니다 — RFC 8259 §2(https://www.rfc-editor.org/rfc/rfc8259#section-2)·§4(https://www.rfc-editor.org/rfc/rfc8259#section-4)·§5
  (https://www.rfc-editor.org/rfc/rfc8259#section-5). JSON 숫자는 IEEE 754 배정밀도 범위를 넘는 지수(`1e999` 등)가 Infinity로 파싱될 수 있어
  유한한 값만 받습니다 — `Double.isFinite` (https://docs.oracle.com/javase/8/docs/api/java/lang/Double.html#isFinite-double-).
  `tag_name`·자산 필드의 문자열 타입과 `prerelease`·`draft`의 불리언 타입은 GitHub Releases API 응답 형식
  (https://docs.github.com/en/rest/releases/releases)을 따릅니다.
- **`NetTarget` 10원 절사 계단**: 4대보험·3.3% 공제의 `floor10`(원 단위 버림 후 10원 미만 절사) 때문에 실수령이 세전에 대해 단조가 아니라는 점은
  v0.3.4 Golden 금액(연장 20,993·야간 6,998·휴일 25,658 등)에서 쓰는 기존 공제 규칙 그대로이며, v0.3.5에서 이분 탐색 뒤 되짚기로 최소 세전을
  보장합니다. 결근 차감을 지급분까지만 보여 주는 것은 `PayCalculator`가 세전을 0 미만으로 내리지 않는 규칙(`Math.max(0, … - absenceDeduct)`)과
  명세서 합계(지급 합 − 결근 차감 = 세전 합계, 근로기준법 시행령 제27조의2 임금명세서, https://www.law.go.kr/법령/근로기준법시행령)를 맞추기 위함입니다.


## 33. 연간 급여·세금 누적 요약·근무지별 정산 기간 합계·비밀 키 마스킹 정밀 감사 (v0.3.6)

- **연간 급여·세금 누적 요약 (`YearSummary`)**: 새 계산 규칙을 만들지 않고 v0.0.1 `PayCalculator.calculate`·v0.3.2 `PayPeriod.rangeFor`·`PayAdjustment`를 그대로 불러 1월~12월 정산 월을 합산합니다. 실제 입금 기록은 v0.3.1 `DepositHistory`와 같은 "그 달 첫 유효 입금 기록, `PayStore.MAX_ADJUSTMENT_AMOUNT` 상한" 규칙을 따릅니다. 금액·시간 문구는 v0.3.5 `PeriodTotals.Bucket`의 `hoursLine`·`extraHoursLine`·`moneyLine`을 재사용하고, CSV 셀 이스케이프·수식 주입 방지는 v0.0.3 `PayStore.csv`(RFC 4180 따옴표, `'` 접두)를 그대로 씁니다. 세금(소득세 3%+지방소득세 0.3%)·4대보험 요율은 기존 `PayCalculator.deductionsFor`(2026 근로자 요율) 그대로입니다.
- **근무지별 정산 기간 합계 (`SplitPeriodTotals`)** — 자체 벤치마크 발굴: 2026-12-27 `web_search`로 본 알바 급여·근태 앱 소개·리뷰 글에서 Tica 리뷰의 「여러 일을 하다 보면 급여 계산 기간이 조금씩 다른 경우가 있는데 총 급여는 단일 기간으로만 알 수 없어서 제 실제 한 달 급여 계산을 할 수 없다」는 불편을 참고했습니다 — Tica - 알바 급여 계산 및 시간 기록 어플 소개·베스트 리뷰 (https://dinonara.tistory.com/63), 월급·급여 계산기 어플 추천 (https://222nara.tistory.com/148). PayCal은 근무지마다 `payStartDay`·`payPeriodMode`를 저장하고 `PayPeriod.rangeFor(year, month, Workplace)`가 근무지 기준 기간을 돌려주므로, 근무지별로 자기 기간으로 `PayCalculator.calculate`를 불러 합칩니다. 공통 추가 지급·차감의 공제 방식은 `PayCalculator`가 첫 근무지(필터가 있으면 그 근무지) 공제 방식으로 `gTax`에만 공제하는 기존 규칙과 같게 맞췄습니다.
- **`GeminiOcr.redact` 언더스코어·하이픈 접두 비밀 키**: OWASP Logging Cheat Sheet(자격 증명을 로그에 남기지 않는다, https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html)에 맞춰, `\b`(Java 정규식에서 `_`도 단어 문자라 `my_password=`·`x-session-id:`를 놓친다) 대신 영숫자만 막는 lookbehind `(?<![A-Za-z0-9])`로 바꿨습니다. 영문·숫자가 바로 붙은 다른 낱말(`mytoken=`)은 v0.3.4처럼 그대로 두고, 언더스코어·하이픈으로 이어진 이름(`self_token=`, `access-token=`, `x-session-id:`)은 가립니다. 구분자 공백은 `\s`(줄바꿈 포함) 대신 가로 공백 `[ \t]`만 허용해 `token\n= 값`처럼 줄바꿈을 넘어 다음 줄을 가리지 않습니다.
- **`AppUpdater.parseReleaseJson` 빈 정규화 버전**: GitHub Releases의 `tag_name`은 문자열 하나로 버전을 나타내며(https://docs.github.com/en/rest/releases/releases), `v`·`V`만 있는 태그는 `normalizeVersion` 뒤 빈 버전이라 릴리스로 받지 않습니다.
- **결근 차감 지급분 한도(근무지별)**: `PayCalculator`가 근무지마다 `t.gross = Math.max(0, … - t.absenceDeduct)`로 세전을 0에서 자르는 기존 규칙에 맞춰, v0.3.5 `Payslip.effectiveAbsenceDeduct`의 한도를 전체 합이 아니라 근무지별 `WorkplaceTotal`에 적용하도록 고쳤습니다(근로기준법 시행령 제27조의2 임금명세서의 「지급 합 − 결근 차감 = 세전 합계」, https://www.law.go.kr/법령/근로기준법시행령).
- **1900년 경계**: `PayPeriod.rangeFor`가 연도를 1900~2999로 보정하는 규칙(`LocalDate.of`의 연도 범위, https://docs.oracle.com/javase/8/docs/api/java/time/LocalDate.html) 때문에, 1899년으로 거슬러 간 달은 계산하지 않고 빈 달로 둡니다.


## 34. 전월 대비 증감·문의 날짜 근거·시급 환산·교차 감사 (v0.3.7)

- **전월 대비 증감 한 줄 요약 (`MonthCompare`)**: 새 계산 규칙을 만들지 않고 v0.0.1 `PayCalculator.calculate`의 직전 정산 월·이번 정산 월 결과(`Result.net`·`overtimeMinutes`·`specialWorkMinutes`·`workedDays`)를 그대로 비교합니다. 기록 판정은 v0.3.5 `PeriodTotals`·v0.3.6 `YearSummary`와 같은 기준(근무 0건이어도 추가 지급·차감이 있는 달은 기록)이고, 증감률은 (이번 − 지난달) ÷ 지난달 × 100을 소수 첫째 자리로 반올림합니다. v0.0.7 `MonthComparison`(지난달 대비 배지, 근무 건수만 확인)은 그대로 두고 새 클래스로 한 줄 요약을 더했습니다.
- **`DepositInquiry` 날짜별 근거**: 문의 문구에 붙일 근거를 사용자가 `[날짜 근거 포함]` 토글로 고릅니다(기본 OFF — 문의 문구는 사용자가 보내는 글이므로 기본은 지금까지의 문구 그대로). 근거는 새 규칙이 아니라 `PayCalculator.DaySummary`의 그날 연장·야간·특근·공휴일 시간을 그대로 씁니다. 「차액이 날 때 흔한 원인은 주휴수당 포함 여부·야간/연장 가산율·4대보험 공제 시작 시점, 차액이 크면 근무일지와 급여명세서를 들고 확인해 보라」는 안내(v0.3.5 `docs/SOURCES.md` 32절의 하우머치 리뷰·앱스토어 리뷰)에 맞춰, 「언제 몇 시간 연장·야간·특근·공휴일 근무가 있었는지」를 날짜 단위로 최대 5건까지 붙일 수 있게 했습니다. 문구는 기기 안에서만 만들고 복사·공유는 사용자가 누를 때만 일어납니다(새 권한 없음).
- **시급·일급·주급·월급 환산 (`PayRate`)** — 자체 벤치마크 발굴: 2026-12-27 `web_search`로 본 알바 급여 앱 리뷰·업데이트 안내에서 「월 평균 계산: 한 달을 무조건 4주(28일)로 계산하니 실제 월급과 오차가 큽니다 — 4.34주나 4.5주 옵션」이라는 불편(하우머치 - 알바 필수앱 리뷰, https://mwm.ai/apps/haumeoci-alba-pilsuaeb/1480145356), 「시급·주휴수당·연장수당 계산이 헷갈리는 분」이라는 소개(기그 - 알바 급여계산·근무표 관리 앱, https://apps.apple.com/kr/app/%EA%B8%B0%EA%B7%B8-%EC%95%8C%EB%B0%94%EC%95%B1/id1462256084), 「급여 유형에 '일급'이 생겼습니다 — 일급 × 근무한 날 수, 주 15시간 이상 일하는 일급 계약서는 주휴수당을 따로 적고 시급으로 따져 최저시급보다 낮으면 경고」라는 업데이트 안내(알바링 - 알바관리·출퇴근관리 앱, https://apps.apple.com/kr/app/%EC%95%8C%EB%B0%94%EB%A7%81-%EC%95%8C%EB%B0%94%EA%B4%80%EB%A6%AC%E3%86%8D%EC%B6%9C%ED%87%B4%EA%B7%BC%EA%B4%80%EB%A6%AC/id6801527114)를 참고했습니다.
  PayCal은 시급·월급만 입력받고 연장·야간·휴일 가산을 계산하지만 「주휴를 포함하면 시급이 얼마인지·일급/주급/월 환산이 얼마인지」를 한 줄로 보여 주지 않았습니다. 주휴 포함 시급(시급 × 1.2)은 기존 `PayCalculator.weeklyAllowanceFor(40시간, 시급)` = 시급 × 8시간(40시간의 1/5) 규칙과 같은 값이고, 월 환산 209시간은 기존 `PayRules.MONTHLY_HOURS_209`(주 40시간 + 주휴 8시간 × 4.345주 — 고용노동부 최저임금 월 환산 기준, https://www.law.go.kr/법령/최저임금법)을 그대로 씁니다. 월급 → 통상시급은 기존 `PayRules.salaryHourlyRate`(월급 ÷ 209시간 반올림)와 같은 식입니다.
- **`GeminiOcr.redact` 이스케이프된 따옴표 값 노출**: 자격 증명을 로그에 남기지 않는다는 OWASP Logging Cheat Sheet(https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html) 원칙에 맞춰, 따옴표로 감싼 비밀 키-값의 값 안에 든 이스케이프된 따옴표(`"`)를 값의 일부로 읽도록 정규식 두 번째 갈래의 컴파일 오류(`\.` → `\\.`)를 고쳤습니다. 이스케이프된 JSON(`"password":"…"`)은 별도 패턴으로 분리해 닫는 따옴표에서 멈추게 했습니다(한 패턴에서 같이 보면 다른 필드까지 가려 버린다).
- **`YearSummary.availableYears` 정산 월의 해**: `PayPeriod.rangeFor`의 정산 월 규칙(기본 모드 = 기간이 시작하는 달, 전월 16일 프리셋 = 기간이 끝나는 달)에 맞춰 근무 날짜가 속한 정산 월의 해를 계산합니다. 1900~2999 밖은 범위에서 뺍니다(LocalDate 연도 범위, https://docs.oracle.com/javase/8/docs/api/java/time/LocalDate.html).
- **`PayCalculator.DaySummary` 시급제 연장·야간**: `PayCalculator`의 근무지 합계 `t.overtimeMinutes`(시급제 1일 8시간 초과 `dayOT` + 주 40시간 초과 `weeklyOT`, 정직원 기본 시간 창 밖 `regOutToday`)와 `t.nightMinutes`(시급제 5인 이상·야간 가산, 정직원 기본 시간 창 밖 야간)를 그날 `DaySummary`에도 같은 규칙으로 더합니다. 주 단위 연장(`weeklyOT`)은 특정 날짜에 붙지 않으므로 그날 연장에는 넣지 않습니다.
- **CSV 수식 주입·SplitPeriodTotals 이중 집계 확인**: `YearSummary.csv`의 모든 문자열 셀은 `PayStore.csv`(`startsLikeFormula` → `'` 접두, RFC 4180 따옴표, https://www.rfc-editor.org/rfc/rfc4180)를 타고, `=`, `+`, `-`, `@`, 탭, CR, 앞 공백+ 7종을 회귀 테스트로 고정했습니다. `SplitPeriodTotals`는 근무지별 몫에 그 근무지 귀속 추가 지급·차감만, 공통은 기준 근무지 기간으로 한 번만 반영합니다.


## 35. 퇴직금 계산기 풀 업그레이드 — 재직일수·최근 3개월 평균임금·퇴직소득세·시점 비교·소급분 제외 (v0.3.8)

- **재직일수·1년 미만 D-day (`Severance.serviceDays`·`dDayLine`)**: 근로자퇴직급여 보장법 제4조(퇴직급여제도 설정 — 1년 이상 계속근로)와 제8조(퇴직금 = 계속근로기간 1년에 대하여 30일분 이상의 평균임금)
  — https://www.law.go.kr/법령/근로자퇴직급여보장법. 계속근로기간은 원칙적으로 입사일부터 퇴직일까지의 기간(고용노동부 빠른인터넷상담, https://www.moel.go.kr/minwon/fastcounsel/fastcounselView.do?inetDcssMngId=202012211628148051000)이라
  `ChronoUnit.DAYS.between(입사일, 퇴직일) + 1`(https://docs.oracle.com/javase/8/docs/api/java/time/temporal/ChronoUnit.html)로 **입사일·퇴직일 양 끝을 모두 1일로 세고** 화면에도 `(입사일·퇴직일 포함)`을 표기합니다.
  예: 2025-01-01~2025-12-31 = 365일(법정 대상), 2024 윤년 1~12월 = 366일, 2025-12-30 = 364일(1년 미만 — `퇴직금 지급까지 D-1일 남음 (2025-12-31)`).
  D-day의 기준 날짜는 입사일부터 365일째 되는 날(`입사일 + 364일`)이고, 남은 일수 = 365 − 재직일수입니다.
- **최근 3개월 평균임금 (`Severance.recentThreeMonths`)**: 근로기준법 제2조 제1항 제6호(평균임금 = 산정사유가 발생한 날 이전 3개월 동안 지급된 임금 총액 ÷ 그 기간 총일수),
  제2항(평균임금이 통상임금보다 적으면 통상임금을 평균임금으로 한다) — https://www.law.go.kr/법령/근로기준법.
  고용노동부 퇴직금 계산기(https://moel.go.kr/retirementpayCal.do)와 1350 모바일 상담(2026-07-20, https://1350.moel.go.kr/rtmview.do?id=1000325154)에서
  “3개월간 총일수는 달력상 89~92일”, “정기상여금은 사유발생일 이전 12개월 지급액을 12개월로 나누어 3개월분을 포함”, “연차수당은 퇴직 전년도 미사용 연차수당의 3/12을 포함”,
  “평균임금이 통상임금보다 적으면 통상임금을 적용(통상임금 기준일은 퇴직일)”임을 확인했습니다(2026-12-28 `web_search`).
  PayCal은 퇴직일이 속한 달의 **직전 3개월**(예: 4월 퇴직 → 1·2·3월, 총 89~92일)을 달마다 기존 `PayCalculator.calculate`로 계산해 세전 합계를 합산합니다(추가 지급·차감 제외).
  실제 법정 평균임금 기간(퇴직일 전날부터 소급 3개월 — 고용노동부 예: 5/29 퇴사 → 2/28~5/28)과 날짜가 조금 다를 수 있어 화면에 합산 기간과 일수를 그대로 표시합니다.
  **상여금·연차수당 3/12 가산**은 `× 3 / 12`(원 단위 반올림 — 3/12 = 1/4)이며 고용노동부 예제(3개월 임금 7,080,000 + 상여 4,000,000×3/12 1,000,000 + 연차수당 300,000×3/12 75,000 = 8,155,000 ÷ 92 = 88,641원)를 테스트로 고정했습니다.
  1일 평균임금 = (3개월 임금 총액 + 상여금 3/12 + 연차수당 3/12) ÷ 3개월 총일수(원 단위 반올림, `BigInteger` 계산).
- **예상 퇴직금**: 1일 평균임금 × 30일 × (재직일수 ÷ 365) — 근로자퇴직급여 보장법 제8조·고용노동부 안내의 간편 계산식(https://1350.moel.go.kr/rtmview.do?id=1000325154). 원 단위 반올림.
  통상임금 참고치는 기존 `PayRate.fromMonthly(월급)`(월급 ÷ 209시간 반올림 × 8시간)과 같은 식이며 “약”으로 표시합니다(실제 통상임금은 임금 구성에 따라 달라질 수 있음).
- **예상 퇴직소득세 (`Severance.severanceTax`)** — 2026-01-01 시행 소득세법(법률 제21221호) 제48조(퇴직소득공제)·제55조 제2항(퇴직소득 산출세액 = 환산산출세액 ÷ 12 × 근속연수),
  지방세법 제103조의13(원천징수하는 소득세의 100분의 10 개인지방소득세, 2026-07-01 시행 법률 제21308호) 기준입니다.
  - 국세청 퇴직소득세 계산방법(https://www.nts.go.kr/nts/cm/cntnts/cntntsView.do?cntntsId=7880)과 2026년 기준 확인 계산기(https://semgyesan.com/retirement-tax-calc, 2026-12-20 확인)의 표를 그대로 옮겼습니다.
  - **근속연수**: 입사일부터 퇴직일까지, 1년 미만의 기간이 있으면 1년으로 올림(소득세법 제48조 제1항). 예: 3년 0일 → 3년, 3년 1일 → 4년, 6개월 → 1년.
  - **근속연수공제**: 5년 이하 `100만 원 × 연수`, 5년 초과 10년 이하 `500만 원 + 200만 원 × (연수 − 5)`, 10년 초과 20년 이하 `1,500만 원 + 250만 원 × (연수 − 10)`, 20년 초과 `4,000만 원 + 300만 원 × (연수 − 20)`. 퇴직소득금액을 넘지 않음.
  - **환산급여** = (퇴직소득금액 − 근속연수공제) × 12 ÷ 근속연수.
  - **환산급여공제**: 800만 원 이하 전액, 7,000만 원 이하 `800만 원 + 초과분 × 60%`, 1억 원 이하 `4,520만 원 + 초과분 × 55%`, 3억 원 이하 `6,170만 원 + 초과분 × 45%`, 3억 원 초과 `1억 5,170만 원 + 초과분 × 35%`.
  - **과세표준** = 환산급여 − 환산급여공제.
  - **기본세율(8단계, 소득세법 제55조 제1항)**: 1,400만 원 이하 6%(누진공제 0) · 5,000만 원 이하 15%(126만 원) · 8,800만 원 이하 24%(576만 원) · 1억 5,000만 원 이하 35%(1,544만 원) · 3억 원 이하 38%(1,994만 원) · 5억 원 이하 40%(2,594만 원) · 10억 원 이하 42%(3,594만 원) · 10억 원 초과 45%(6,594만 원).
  - **환산산출세액** = 과세표준 × 세율 − 누진공제 → **퇴직소득세** = 환산산출세액 ÷ 12 × 근속연수 → **지방소득세** = 퇴직소득세 × 10%. 단계별 원 미만 버림.
  - 검증 예시(국세청·2026 기준 계산기 표와 일치): 30,000,000원·5년 → 775,000원+77,500원 / 50,000,000원·10년 → 680,000원+68,000원 / 100,000,000원·20년 → 1,120,000원+112,000원 / 300,000,000원·30년 → 9,862,500원+986,250원.
  - **연도별 개정 가능성**: 세율·공제액은 소득세법·지방세법 개정에 따라 달라질 수 있어 `TAX_BASE_YEAR = 2026` 기준의 **참고용** 추정식으로 표시하고, 비과세 퇴직소득·퇴직연금 과세이연·근속연수 제외 기간(육아휴직 등) 등으로 실제 원천징수세액과 달라질 수 있음을 고지합니다.
- **급여소급분·일회성 정산금 제외**: 평균임금은 “산정사유가 발생한 날 이전 3개월 동안 지급된 임금의 총액” 기준(근로기준법 제2조 제1항 제6호)이므로,
  과거 근무에 대한 소급 정산금처럼 지급 시기만 이번 3개월에 걸린 일회성 금액은 원칙적으로 평균임금에서 제외합니다(사용자가 `제외할 소급·일회성 금액`에 입력해 합계에서 뺌).
- **퇴직 시점 비교·월급 인상 시뮬레이터 (`Severance.compareLeaveDates`·`raiseMonthlyWage`)**:
  - ① 입력 퇴직일 ② +3개월 뒤(`leave.plusMonths(3)`) ③ 다음 근속연수 올림 경계일(현재 근속연수 Y 기준 `입사일 + Y년 + 1일` — 그 날 퇴직하면 근속연수가 Y+1년으로 올라감)을 같은 평균 월급·상여·연차수당으로 다시 계산해 세전·퇴직소득세(지방세 포함)·실수령을 비교합니다.
  - `연장수당 시급 연동`을 끄면 `평균 월급 + 인상액`(기본급만), 켜면 최근 3개월 `PayCalculator.Result`의 시급 연동 수당(`overtimeExtra + nightExtra + holidayExtra + specialWorkExtra + weeklyAllowance`)을 월평균으로 본 연동 부분 L과 기본급 부분 B = 평균 월급 − L로 두고 `평균 월급 × (B + 인상액) ÷ B`(원 단위 반올림)로 계산합니다.
  - 경계일까지 남은 일수가 31일(`BOUNDARY_TIP_DAYS`) 이내이고 근속연수가 실제로 올라가면 근속연수공제 증가분과 줄어드는 예상 퇴직소득세를 절세 팁 한 줄로 보여 줍니다.
- **`Long` 오버플로 방어**: 모든 곱셈·나눗셈은 `BigInteger`로 계산하고 결과는 `Long.MAX_VALUE`에서 멈춥니다. 입력은 `PayStore.MAX_BASE_SALARY`(10억 원) 상한으로 자르고, 음수는 0으로 봅니다.
- **README 개편 정리**: 2026-12-28 origin/main의 README 간결 개편(`docs: clarify project overview and streamline README` 등)으로 사라진 버전별 README 절 검사는 CHANGELOG·`docs/releases/` 이력과 현재 README 공통(버전·APK·릴리스 노트·릴리스 링크·상호 전환 링크·## 절) 검사로 정리했습니다. README 버전별 이력은 [이전 README 전문](https://github.com/WaraGe/PayCal/blob/903aa4d5773907715ff3578b938faa933b95e623/README.md)·CHANGELOG·`docs/releases/`에 있습니다.


## 36. 입금 3상태 구분·근무지·정산 기간별 분할 입금 대조 (v0.3.9)

- **요구 출처**: `WaraGe/PayCal` 이슈 #1 「[다음 빌드 참고] 입금액 미입력과 실제 0원 구분 및 분할 입금 대조」. 기존 `Payslip.deltaLabel`이 `actualDeposit <= 0`이면 입력 안내만 반환해 미입력과 실제 0원을 구분하지 못했고, 입금이 여러 번 들어오는 경우를 합쳐서 대조하지 못했습니다.
- **우선 항목 — 3상태 (`Payslip.deltaLabel(expected, actual, confirmedNoDeposit)`·`DepositLedger`)**: 미입력(안내만, 차이를 확정하지 않음) · 입금 없음 확인(0원)(사용자가 `[입금 없음 확인 (0원)]`을 눌러 명시적으로 확인한 경우만 예상액 전액 차이로 표시) · 입금 기록(합계 − 예상액의 일치/덜 들어옴/더 들어옴). 옛 버전에서 저장된 `amount == 0` 값은 `noDeposit == false`라 확인 전까지 미입력으로 둡니다. 「예상 차이를 미지급 확정으로 표현하지 않는다」는 이슈의 요구에 맞춰 문의 초안도 "입금 내역이 확인되지 않아 … 확인해 주실 수 있을까요?"라는 확인 요청으로 적습니다.
- **후속 항목 — 분할 입금 (`DepositLedger`)**: 입금일 + 금액을 여러 건 저장하고 합계와 차이를 계산합니다. 비교 대상 서비스로 이슈에 언급된 하우머치(알바 달력·여러 알바·수당 관리, https://play.google.com/store/apps/details?id=fac.doodle.howmuch)와 달리 PayCal은 명세서 OCR·차액 문의와 연결해 「입금이 없거나 여러 번 들어오는 경우」를 표현하는 데 집중합니다.
  - 완료 판단 기준 예시(예상 100만 원): 미입력 → 안내만 / 입금 없음 확인(0원) → 100만 원 차이 / `60만 + 40만` → 차이 없음 / `110만` → 10만 원 초과.
  - **분리 저장·조회**: 기록마다 `(month, workplaceId, periodStartDay, periodMode)` 범위를 저장하고 같은 범위의 기록만 합칩니다. 같은 달이라도 다른 근무지·다른 정산 시작일·다른 정산 기간 프리셋(`PayPeriod.MODE_PREV16`) 기록과 섞지 않습니다. 옛 버전의 월별 기록(범위 없음)은 그 달에 새 형식 기록이 하나도 없을 때만 첫 기록을 그대로 보여 주고(하위 호환), 새 기록을 저장하면 그 달 옛 기록은 새 기록으로 옮겨집니다.
  - **일관 반영**: 화면(`실제 입금액 비교` 카드) · 문의 초안(`DepositInquiry`) · 명세서 이미지(`PayslipRenderer` → `PayslipImage.actualRows(Summary)`) · 명세서 텍스트(`Payslip.text(…, Summary)`) · CSV/텍스트 내보내기(`PayStore.exportCsv`/`exportSummaryText` 4인자) · 월별 입금 이력(`DepositHistory`) · 연간 요약(`YearSummary`).
  - **저장·검증**: JSON 백업 `deposits`의 새 범위 필드(`id`, `date`, `workplaceId`, `periodStartDay`, `periodMode`, `noDeposit`)와 옛 형식(`month`, `amount`만) 공존. `BackupValidator`가 입금일·근무지·정산 시작일(1~28)·중복 id를 점검합니다.

## 37. 분할 입금·퇴직금 심층 감사 수정과 주차별 예상 급여(주급) (v0.4.0)

- **입금 이력 1900년 경계 (`DepositHistory.of`)**: `PayPeriod.rangeFor`는 연도를 1900~2999로 보정합니다(`LocalDate.of`의 연도 범위, https://docs.oracle.com/javase/8/docs/api/java/time/LocalDate.html). v0.3.6에서 PeriodTotals·RecentMonths를 고친 것과 같은 규칙으로, 1900-01보다 앞선 달(`anchor.minusMonths(i)`)은 계산하지 않고 건너뜁니다. 예전에는 `1900년 2월` 기준 12개월 이력의 `1899-12` 행이 1900-12의 근무·예상 급여(61,920원)를 그대로 보여 주었습니다.
- **손상 백업 입금 형식 판정 (`PayStore.decode` ↔ `BackupValidator`)**: `BackupValidator`는 `deposits` 항목에 `workplaceId`·`periodStartDay`·`periodMode`·`id`·`noDeposit`·`date` 키가 하나라도 있으면 새 형식(scoped)으로 봅니다. `PayStore.decode`도 값(`date` 정리 결과·`noDeposit` 불리언)이 아니라 **키가 있는지**로 같은 판정을 합니다 — `"date":"bad"` 기록이 같은 달 옛 기록으로 합쳐지거나 `"noDeposit":false` 기록이 옛 형식으로 내려가는 검증기·복원 불일치를 없앴습니다. 옛 형식(`month`·`amount`만)은 같은 달 첫 기록만 남기는 v0.2.6~v0.3.8 규칙 그대로입니다.
- **비밀 값 따옴표 마스킹 (`GeminiOcr.redact`)**: 자격 증명을 로그에 남기지 않는다는 OWASP Logging Cheat Sheet(https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html) 원칙에 맞춰, 키 이름 뒤 값을 가릴 때 **따옴표로 감싼 값**은 닫는 따옴표(이스케이프 `\"`는 값의 일부, 닫는 따옴표가 없으면 줄 끝)까지 통째로 `••••`로 바꿉니다(`password="hunter two"` → `password="••••"`). v0.3.9까지는 공백·`&`·`;`·`,`·닫는 괄호·따옴표 전까지를 값으로 보아 첫 공백 뒤(` two"`)가 노출됐습니다. 작은따옴표·서로 다른 따옴표 JSON/JS 키-값(`'password': 'ab cd'`, `"password": 'abcd'`)은 `ALT_QUOTED_SECRET_KEY_VALUE` 패턴으로 가립니다. 구분자 공백은 가로 공백만 허용해 줄바꿈을 넘지 않는다는 v0.3.6 규칙은 그대로입니다.
- **연간 요약 입금 없음 확인 분류·CSV (`YearSummary`)**: 입금 대조 요약(`DepositLedger.Summary.tone`)과 같은 차이 부호 규칙으로 입금 없음 확인 달을 분류하며(예상 0원이면 `일치`), 월별 CSV에 `입금 상태` 칸(`입금 기록 (N건)` / `입금 없음 확인(0원)` / `미입력`)을 더하고 입금 없음 확인 달도 실제 입금 `0`·차이 `-예상`을 적습니다. 셀 이스케이프·수식 주입 방지는 기존 `PayStore.csv`(RFC 4180, https://www.rfc-editor.org/rfc/rfc4180)를 그대로 탑니다.
- **연간 요약 해 범위 입금 필터 (`YearSummary.availableYears`)**: v0.3.9에서 입금 기록에 범위 `(month, workplaceId, periodStartDay, periodMode)`가 생긴 만큼, 해 범위에도 현재 근무지 필터의 범위(`filter == null ? "" : filter`)에 드는 새 형식 입금만 넣습니다(옛 기록은 그 달에 새 형식 기록이 없으면 어느 범위에나 보이므로 포함). 다른 근무지 범위 입금이 기록 없는 해로 넘어가게 하지 않습니다.
- **손상 입금일 라벨 (`DepositLedger.recordRowLabel`)**: `Payslip.cleanDate`가 정리한 10자 ISO 날짜만 `(MM-DD)`로 붙입니다 — `date="2026"`에서 `substring(5)`가 `StringIndexOutOfBoundsException`을 내 명세서 PNG 전체가 실패하던 문제를 막았습니다.
- **자체 벤치마크 발굴 — 주차별 예상 급여(`WeeklyPay`)**: 2026-12-28 `web_search`로 본 하우머치 앱 업데이트 안내의 「주급 정산에서 주휴수당이 빠지던 문제를 수정했어요」·「시급, 일급, 아르바이트, 프리랜서를 위한 건 별 근무까지 모두 지원해요」, Supershift의 「하루에 여러 교대 근무」·「리포트 & 기록: 수입, 근무 수당, 근무 유형별 시간, 초과 근무, 근무 횟수」를 참고했습니다 — 하우머치 - 알바 필수앱 Google Play (https://play.google.com/store/apps/details?hl=ko&id=fac.doodle.howmuch), Supershift - 교대달력 Google Play (https://play.google.com/store/apps/details?hl=ko&id=app.supershift), 하우머치 - 알바 필수앱 App Store 버전 기록 (https://apps.apple.com/kr/app/%ED%95%98%EC%9A%B0%EB%A8%B8%EC%B9%98-%EC%95%8C%EB%B0%94-%ED%95%84%EC%88%98%EC%95%B1/id1480145356).
  PayCal은 월간 정산과 주별 주휴 판정(`WeeklyAudit`)은 있었지만 주차별 예상 급여(주급)를 보여 주지 않았습니다. 새 계산 규칙 없이 `PayCalculator.Result`의 주차(`weeks.start`·`end`·`allowance` — `PayCycle.allowanceWeeksIn`의 월~일 온전한 주)와 날짜별 요약(`days.pay`·`minutes`·연장·야간·특근·공휴일 시간)을 그대로 모읍니다. 날짜별 예상 급여 합 + 주휴수당 = 주급이며, 식대·월 고정 수당·추가 지급·차감·결근 차감·공제는 제외합니다(화면 캡션에 명시). 정산 기간 끝의 부분 주(그 주 일요일이 다음 정산 기간에 속하는 날짜)는 `이어지는 부분 주` 한 줄로 묶고 주휴수당은 다음 기간에 반영됨을 표시합니다. 주휴수당 산정은 기존 주 15시간·개근·40시간 상한 규칙(`PayCalculator.weeklyAllowanceFor`) 그대로입니다.


## 38. 리퀴드 글래스 플로팅 탭 바·모노크롬 UI/UX 전면 개편 (v0.4.1)

- **요구 출처**: 사용자 피드백 "uiux가 전체적으로 너무 후져보여 특히 paycal" + 사용자가 건넨 `@leem0gi` 인스타그램 릴스 UI/UX 레퍼런스(동심원 모서리·타이포 위계·여백·단일 강조색·클린 달력·그림자 2단계) + `Kashifstar151/rn-liquid-glass-bottom-tabs`(https://github.com/Kashifstar151/rn-liquid-glass-bottom-tabs, npm https://www.npmjs.com/package/rn-liquid-glass-bottom-tabs, MIT)의 드래그·물방울 알약·잡기 확대·3단계 폴백 원리.
- **네이티브 구현 (`LiquidGlassTabBar`·`TabBarMath`·`UiTokens`, 새 의존성·권한 없음)**: React Native 라이브러리를 가져오지 않고 순수 Android Java `LinearLayout` 커스텀 뷰로 다시 구현했습니다. `rn-liquid-glass-bottom-tabs`의 "Drag-to-select — swipe across tabs; the droplet pill follows your finger and snaps to the nearest tab on release"·"Ripple animation — tabs flex and scale as the droplet passes over them"·"Magnify on grab — pill grows symmetrically the moment you start dragging"·"3-tier fallback"을 각각 `TabBarMath.dragPosition`·`elasticScale`·`grabScale(true)=1.05`·`UiTokens.glassTier`(API 31+ RenderEffect → 반투명 단색 → 불투명 폴백)로 옮겼습니다. 그라데이션 셰이더 대신 낮은 알파 단색 레이어 `UiTokens.glassFillColor`와 1dp 헤어라인을 씁니다.
- **동심원 모서리 공식**: 바깥 모서리 = 안쪽 모서리 + 패딩(Concentric Border Radius) — https://koko83.tistory.com/1374 (2026-05-28), https://lawsofux.com/ — `UiTokens.concentric(outer, padding) = max(0, outer − padding)`으로 탭 알약 28−4=24dp, 세그먼트 20−4=16dp, 카드 24−12=12dp, 버튼 16−4=12dp를 계산합니다.
- **숫자 고정폭(tabular-nums)**: 같은 글의 `font-variant-numeric: tabular-nums` 원칙을 Android `TextView.setFontFeatureSettings("tnum")`으로 적용했습니다(`Views.tabular`·`Views.heroNumber`).
- **토스 디자인 시스템·핀테크 모노크롬**: Toss Design System Mobile(https://tossmini-docs.toss.im/tds-mobile/)과 Supershift(https://play.google.com/store/apps/details?hl=ko&id=app.supershift)의 핀테크 화면처럼 큰 히어로 숫자·차분한 회색 보조 라벨·단일 강조색·1dp 헤어라인·2단계 그림자(0dp 플랫 / 4dp 플로팅)를 `UiTokens` 토큰으로 고정했습니다. 순수 화이트/블랙 캔버스(`#FFFFFF`/`#000000`)와 표면 단차(`#F5F6F8`/`#141414`), 헤어라인(`#E8EAED`/`#262626`)은 기존 "단색 무채색 배경" 원칙을 이어 갑니다.
- **검증**: `tests/dev/warage/paycal/PayCalTest.java`의 `v041UiOverhaul`에서 UiTokens·동심원·TabBarMath(드래그·스냅·탄성·360dp 슬롯 79dp)·LiquidGlassTabBar 소스의 `onTouchEvent`/3단계 폴백/그라데이션 없음·클린 달력·tabular 금액 줄·버전·6개 언어 README를 검사합니다.


## 39. 화면 구조 전면 리디자인·선명한 크리스탈 유리 탭바·여백 5대 공식 (v0.4.2)

- **요구 출처**: 사용자 실기기 피드백 — `"paycal 하단 메뉴바 눌리면 흐려지는데 이게 리퀴드 크리스탈 적용된걸까?"`, `"블러 빼고 선명한 반투명 유리 + 쨍한 선택 알약 깃허브랑 유사하게 해줘. 아이폰 유리 특유의 반짝이는 테두리/렌즈 느낌으로 가고싶은거야"`, 이어 `"cts도 흰색으로 표현되는데 그냥 반투명으로 가자 전체다"`, `"전부다 맘에 안드는데.. paycal이 뭔가 제일 맘에 안들긴함. 다 바꾸면 좋겠어 솔직히"`.
- **참고 구현**: `PadCTS v1.2.5`의 `LiquidGlassDrawable.java`·`LiquidGlassTabBar.java` — 블러 없이 알파 `LinearGradient` 스펙큘러 림(1.5dp)과 상단 렌즈 하이라이트만으로 iPhone `UIGlassEffect` 감각을 내는 방식. v0.4.2는 알약까지 반투명 유리로 바꾸고 불투명 반전 채움(`0xF2E7EBF0`·`0xE614202C`)을 제거했습니다.
- **여백 5대 공식 (`@leem0gi` 릴스 2탄)**: ① 8·16·24dp만 ② 같은 묶음 8dp · 묶음 사이 24dp ③ 왼쪽 시작선 하나 ④ 버튼 터치 영역 최소 48×48dp ⑤ 인접 버튼 사이 최소 8dp — `UiTokens.SPACE_8_DP`·`SPACE_16_DP`·`SPACE_24_DP`·`MIN_TOUCH_DP`·`CONTROL_GAP_DP`와 `isSpacingScale`·`meetsTouchTarget`으로 고정했습니다.
- **토스·애플 금융 앱 첫 화면 구조**: 카드 박스·설명문 제거, 순수 배경 위 히어로 숫자(38sp Bold·tnum·−0.02em), 핵심 CTA 1개, 1dp 구분선 목록, `?` 도움말 접이식 안내. `UiTokens.HERO_SP` 32→38sp(36~40 범위), `Views.heroNumber` 재사용.
- **추가 참고 기준 (reference-skills 5종, 2026-12-28)**: `ponytail`(호출처 확인·근본 원인 한 곳 수정 — `NarrowLayout` 폭 예산을 `UiTokens`·`DialogLayout` 상수 직접 참조로 고침), `security-audit-skill`(변형 경로 점검 — 블러 스냅샷·`RenderEffect` 경로 전부 제거), `impeccable`(AI 티 제거 — 영문 오버라인·설명문·중첩 박스·격자선 제거), `taste-skill`(결과 옆에 단위·조건, CTA를 바꾸는 값 가까이), `ECC`(계획→테스트→구현→검증→기록). 시스템 `skills/`에는 외부 저장소를 설치하지 않았고 `reference-skills/README.md`에 체크리스트를 둡니다.
- **검증**: `PayCalTest.v041UiOverhaul` 갱신 + `v042CrystalAndSpacing` — 크리스탈 알파 범위·합성 대비(선택 ≥7:1, 비선택 ≥4.5:1)·블러 호출 0·스펙큘러 림/렌즈 셰이더의 `STYLE_CAPSULE` 한정·1.07배·48dp 터치·8/16/24 여백·단일 시작선·6개 언어 README·CHANGELOG·릴리스 노트를 검사합니다.


## 40. 홈 = 꽉 찬 메인 캘린더 · 선택한 날 원탭 기록 바 (v0.4.3)

- **요구 출처**: 2026-12-28 실기기 피드백 — `"음 조금 더 다듬어야할거같은데 뭔가 빠진느낌이야. 달력 느낌은 좋은데 무ㅑㅓㄴ가 좀 더 부족해 이건 달력인 캘린더 (홈)이 메인이니깐 여기를 좀 더 강조시켜서 변경을 해야할거같고 더 변경해야할점을 찾아야할거같아."`, `"paycal은 그대로 진행하고"`.
- **벤치마크(설계 목표)**: 알바·교대 달력 앱의 살아 있는 메인 달력 — 하우머치(알바 달력·여러 알바·수당 관리, https://play.google.com/store/apps/details?id=fac.doodle.howmuch), Supershift(교대달력·초과 근무·근무 유형, https://play.google.com/store/apps/details?id=app.supershift), TimeTree(공유 캘린더의 날짜 칸 태그·일정 리듬). 공통점: ① 상단에 월 이동·오늘·간결한 월 요약, ② 화면 대부분을 차지하는 달력 칸에 짧은 근무 시간/상태 태그와 금액 같은 숫자, ③ 달력 바로 아래에서 고른 날짜를 바로 기록·편집. PayCal은 이 세 가지를 기존 데이터 규칙(`Shift`·`LeaveEntry`·`PayCalculator`) 그대로 위에서 해결합니다.
- **`HomeCalendar`(순수 Java, 새 파일)**: `payBand`(월 띠 문구 `2,619,527원 · 근무 18일 · 연장 50h`), `timeTag`(`16-22`·`9:30-18`·`22-2`), `overtimeTag`(`연+2`·`연+1.5`), `leaveTag`/`cellTag`/`extraTag`(휴무·휴무+·연차·반차·유급·무급·공휴일·연+2·특근), `dayView`(선택한 날 제목·설명·금액·접근성 문장), `addNormal`/`addOvertime`/`addOff`/`quickWorkplaceId`/`defaultShift`(원탭 기록). 원탭 규칙은 기존 `openShiftEditor`와 동치: 정직원 기본 출퇴근 시간(예: 16:00~22:00) → 같은 근무지 최근 근무 시간 → 09:00~15:00, 휴무일 출근은 특근(`Shift.specialWork`)으로 표시, 이미 근무·휴가·휴무가 있으면 덮어쓰지 않음, 연장 `OVERTIME_STEP_MINUTES = 120`분·`Shift.MAX_SPAN_MINUTES = 1440`분(24시간) 상한.
- **달력 칸(`MainActivity.buildDayCell`·`NarrowLayout.CalendarCellFit`)**: 줄 우선순위 — 날짜 원(오늘 2dp 링·선택일 반전 원 + `op_choice_fill` 하이라이트) → 주 태그(상태 점 4dp + 짧은 태그) → 예상 금액(`PayRules.manwon`, `Views.tabular` tabular-nums) → 연장·특근 태그(`연+2`·`특근`). 글꼴 배율은 `FontScale.CONTROL_MAX`(1.2×) 상한, 줄 높이 예산은 `ceil(sp × scale × 1.1) + 1dp`. 세로 예산: `CALENDAR_CHROME_DP = 410`(시스템 48 + 상단바 48 + 페이지 위 8 + 헤더 48+8 + 요약 띠 48+8 + 원탭 바 106+8 + 하단 독 56+16+8), 최소 주 행 44dp(`CALENDAR_MIN_ROW_DP`) — 짧은 화면은 그리드 최소 높이(`calendarMinGridHeightDp`)를 보장하고 페이지가 스크롤됩니다. 선택일 하이라이트(`op_choice_fill`) 위 대비는 라이트·다크 모두 `op_text`·`op_text_secondary`·`cal_sunday` ≥ 4.5:1(WCAG AA)을 테스트로 고정했습니다.
- **원탭 기록 바 UI**: 선택한 날 요약 두 줄(제목·설명·예상 금액) + 버튼 4개 `[정상]` `[연장 +]` `[휴무]` `[상세]` — 각 높이 48dp(`UiTokens.MIN_TOUCH_DP`)·간격 8dp(`UiTokens.CONTROL_GAP_DP`)·13sp medium, 360dp에서 버튼 한 칸 68dp(`NarrowLayout.quickButtonWidthDp(360) = 68`). `[정상]`만 단색 채움(`op_primary`), 나머지는 `op_choice_fill` + 1dp 헤어라인. 각 버튼에 접근성 설명. 날짜 탭은 선택만 하고 바로 아래 바를 갱신, 전체 편집(`showDayDialog`)은 `[상세]` 버튼으로 엽니다(길게 누르기 빠른 복사·스와이프 월 이동 유지).
- **월 예상 실수령액 띠**: `op_surface` 단색 표면 위 18sp 볼드 금액(tabular-nums) + 12sp 「근무 N일 · 연장 Nh」, 48dp 터치 영역, 누르면 `selectTab(TAB_PAY)`로 급여·통계 탭 이동. 접근성 설명은 `이번 달 예상 실수령액 {payBand}, 눌러서 급여·통계 보기`.
- **reference-skills 5종 점검(`/workspace/reference-skills/README.md`)**: `ponytail` — 호출처를 확인하고 공유 상수 한 곳에서 수정: `NarrowLayout.DOCK_HEIGHT_DP`(64→`UiTokens.TAB_HEIGHT_DP` 56)·`DOCK_MARGIN_DP`(14→`UiTokens.TAB_MARGIN_BOTTOM_DP` 16)·`PAGE_BOTTOM_DP`(→`UiTokens.PAGE_BOTTOM_DP` 136)로 실제 `Views.NAV_BAR_*`와 어긋나던 값을 바로잡았고(`footerToDockGapDp() = 64`), 달력 칸 문구·원탭 로직을 `HomeCalendar` 한 곳에 모았습니다. `security-audit-skill` — 원탭 기록이 기존 편집 창의 변형 진입점(보관 근무지 거부·휴가 덮어쓰기 방지·24시간 상한)을 빠뜨리지 않음을 테스트로 재확인. `impeccable` — 카드 안의 카드·격자선·장식 그라데이션 없이 유지. `taste-skill` — 버튼이 바꾸는 값(선택한 날 요약·금액)을 버튼 바로 위에 둠. `ECC` — plan→test→implement→review→verify→remember→improve 순환을 이 절과 CHANGELOG·릴리스 노트에 기록.
- **검증**: `PayCalTest.v043HomeCalendar`(payBand·timeTag·overtimeTag·leaveTag·cellTag·extraTag·dayView·addNormal/addOvertime/addOff·quickWorkplaceId·defaultShift·UI 소스 계약·NarrowLayout 일관성·선택일 대비) + `v042CrystalAndSpacing` 갱신 + v0.4.2 회귀 2,724개 유지(전체 2,763/2,763 PASS). 크리스탈 유리 탭바(서리 블러 0%·스펙큘러 림·렌즈·1.07배·스프링·햅틱)는 그대로입니다.


## 41. 원탭 기록 되돌리기(Undo)·월 이동 선택일 유지·reference-skills 심층 감사 (v0.4.4)

- **요구 출처**: 성욱님의 매 버전 버그 감사·수정 + 유사 급여/근무 앱 UI/UX 벤치마크 + 다음 버전 후보 정리 원칙, 브리프의 예시(원탭 기록 Undo, 달력 월 스와이프 선택일, TalkBack 라벨·큰 글꼴 안전성), `reference-skills/README.md` 5종 체크리스트(금액·날짜·퇴직금·DepositLedger·GeminiOcr 마스킹·AppUpdater 리다이렉트 호스트 검증·LiquidGlassTabBar 틱 햅틱·경계 안전성).
- **벤치마크(2026-12-29 `web_search`) — 근무 달력 앱의 「바로 되돌리기」**:
  - Shifty — Shift Work Calendar for Rotating Rosters (https://shifty.ldcoda.com/): «Change a day in two taps … Tap a day, then tap its new shift, Off or Leave, with Undo right there», «For a run of days … one Undo puts them all back», «The month takes the same space whether it has four, five or six weeks, so nothing jumps as you swipe between months». PayCal은 v0.4.3에서 달력 높이가 주 수와 무관하게 같은 공간을 씁니다(가중치 행·최소 행 44dp). v0.4.4는 원탭 기록 직후 Undo 막대와 「월을 밀어도 보던 날의 일 유지」를 더했습니다.
  - CareShiftER Help and User Guide (https://lucentixlabs.com/careshifter-help): «Undo appears after supported schedule changes … Use it before another change replaces the action. Undo is not retained after closing and reopening the app». PayCal도 다른 조작으로 `render()`하면 되돌리기 기회가 끝나며 재시작 뒤에는 남지 않습니다.
  - ShiftPay — Shift Work Calendar (https://apps.apple.com/np/app/shiftpay-shift-work-calendar/id6843669076): «Each day fills in as your finger passes, with a light tap of haptics … and undo up to 20 steps». Turnly (https://turnly.mainshai.com/en/): «undo your last stroke». 123Shift (https://123shift.app/): «Paint mode … then undo or redo». iTroy0/ShiftCalendar (https://github.com/iTroy0/ShiftCalendar): «Quick editing: tap a day to open it, or long-press to drop in the shift you used last» — PayCal의 최근 근무 시간 재사용 기본값과 맞닿습니다.
  - 하우머치 (https://play.google.com/store/apps/details?hl=ko&id=fac.doodle.howmuch, https://apps.apple.com/kr/app/id1480145356): «근무를 추가해도 달력에 바로 반영되지 않던 문제»·«근무 추가·수정이 달력에 바로 반영» — PayCal 원탭 기록은 `saveData()`·`render()`로 그 자리에서 달력에 반영합니다.
- **`HomeCalendar` (순수 Java) 추가**: `Undo`(label·addedShiftId·addedLeaveId·changedShiftId·prevEndMin·prevBreakMinutes·prevSpecialWork·markedShiftIds·canUndo), `undo(PayData, Undo)` — 추가한 근무·휴무는 지우고, `[연장 +]`로 바꾼 근무는 이전 종료·휴게·특근으로 되살리고, `[휴무]`가 특근으로 바꾼 근무만 되돌립니다(원래 특근이던 근무는 유지). `monthDayAfterSwipe(selectedDate, newYear, newMonth)` — 월 이동 뒤 보던 「일」 유지·말일 클램프(1/31→2/28, 윤년 2/29).
- **UI**: `MainActivity.showUndoBar`(탭 바 바로 위 80dp 위 · 48dp 터치 [되돌리기] · 5초 `UNDO_SHOW_MS`), `applyUndo` → `HomeCalendar.undo` → `saveData()`·`render()`·토스트, `render()`에서 `clearUndoBar()`로 기회 종료. 달력 칸 TalkBack `copyHint`는 근무가 있는 날만.
- **reference-skills 5종 심층 감사 결과**:
  - `security-audit-skill`(진입점·변형): ① `GeminiOcr.PREFIX_SECRET_VALUE` — 따옴표 키+따옴표 없는 값(`"password": hunter2`, `'token': abcdef`, `"x-api-key": sk-…`, `"Authorization": Bearer …`)이 그대로 노출되던 변형 경로를 닫았습니다(닫는 따옴표 선택 · 따옴표 없는 값에서 `{` `}` 제외). ② `AppUpdater` — `safeRedirectUrl`이 임의 http/https 호스트를 허용하고 `fetchLatestApi`가 `setInstanceFollowRedirects(true)`로 자동 리다이렉트를 따르던 문제를 `isTrustedUpdateHost`(github.com·api.github.com·codeload.github.com·*.githubusercontent.com, https만)·`isLoopbackHost`(엄격한 127.0.0.0/8)·`isAllowedUpdateUrl`·수동 5홉 리다이렉트·`fetchLatestTag` Location 호스트 검증으로 고쳤습니다. ③ `LiquidGlassTabBar` — 비드래그 `ACTION_UP`이 바 밖·슬롭 밖 좌표로 탭을 바꾸던 경계, `ACTION_POINTER_UP` 다중 손가락, 넓은 화면 1.07배 알약 자름(`TabBarMath.scaleRectInside`), `elasticScale` NaN을 고쳤습니다.
  - `ponytail`(근본 원인 한 곳 수정·테스트): `HomeCalendar.defaultShift`가 시작=종료(0분)인 손상된 최근 근무에 `+1440`을 적용해 24시간 기본 틀을 만들던 버그와 24시간 초과 종료 시각을 그 한 곳에서 고치고 회귀 추가. `DepositLedger`·`Severance`·`PayRules`·`DateTimeInput`·`Payslip.cleanDate`는 이상 없음을 테스트로 고정.
  - `impeccable`/`taste-skill`: 되돌리기 막대는 탭 바 바로 위(결과를 바꾼 버튼 가까이)에 단색 `op_primary` 표면·48dp 터치·8·16dp 여백으로만 두었고 새 그라데이션·장식 없음.
  - `ECC`: plan → test(`v044Audit` 설계) → implement → review(감사) → verify(2,800/2,800 PASS) → remember(CHANGELOG·릴리스 노트·이 절) → improve(v0.4.5 후보 3건).
- **검증**: `PayCalTest.v044Audit` — Undo 동작·정보(추가·연장 수정·휴무·원래 특근 유지·null/실패), `monthDayAfterSwipe`, TalkBack 문구, GeminiOcr 6종 가림·거짓 양성 3종, AppUpdater 호스트 규칙·`safeRedirectUrl`·`downloadBytes` 거절·수동 리다이렉트/`fetchLatestTag` 거부(로컬 HTTP 서버), `isTapWithin`·`scaleRectInside`·NaN·탭 바/drawable 소스 계약, `defaultShift` 0분·24시간 초과.


## 42. 날짜·시간 직접 입력(휠 + 키패드)·범위 밖 값 오류 차단·홈 월 요약 1줄 (v0.4.5)

- **요구 출처**: 성욱님 지시(2026-12-29) — "paycal은 날짜랑 시간 눌릴때 선택 가능하셔나 한칸씩 위아래로 선택 가능한 섹션 추가했지? 전부다 그 기능이 들어가야한다?", "눌려서 숫자편집도 가능하게해야해", "예를들면 13월이나 32일 이상눌리면 잘못됬다고 알려줘야하고." + 매 버전 버그 감사·수정·벤치마크·다음 후보 원칙, `reference-skills/README.md` 5종 체크리스트, PadCTS v1.2.8·PadGuard v0.2.5 교차 패치 항목.
- **벤치마크(2026-12-29 `web_search`)**:
  - Material Design 3 — Time pickers guidelines/accessibility (https://m3.material.io/components/time-pickers/guidelines, https://m3.material.io/components/time-pickers/accessibility): «A scroll time picker can be used inline … Scroll time pickers can toggle to input time pickers», «The scroll time picker supports both scrolling and direct input», «Errors should appear below the time picker, and highlight the invalid field with an error color scheme», «Material requires time pickers to allow direct time entry through text input in addition to the scroll and dial selector». PayCal v0.4.5은 시·분 휠(위아래 스크롤)과 숫자 탭 키패드 직접 입력을 함께 두고, 오류를 휠 아래 인라인으로 보여 주며 [확인]을 막습니다.
  - Material Design 3 — Date pickers accessibility/guidelines (https://m3.material.io/components/date-pickers/accessibility, https://m3.material.io/components/date-pickers/guidelines): «People should be able to: Enter dates manually by inputting text, without using the picker; Use multiple input methods», «Modal date inputs allow the manual entry of dates using the numbers on a keyboard», «Interactive targets for all elements meet Material's 48x48dp minimum touch target requirement». PayCal v0.4.5 날짜 피커는 달력 + 연·월·일 숫자 휠 + 숫자 탭 키패드 세 입력 방법을 같은 선택 상태로 묶고 [확인]·[오늘] 버튼을 48dp 터치 영역으로 유지합니다.
  - Material Design 3 — Scroll fields guidelines (https://m3.material.io/components/scroll-fields/guidelines): «For accessibility, scroll fields should have an option to swap to text input for keyboard users», «Any errors should appear below the scroll fields, and should highlight the incorrect value». PayCal의 NumberPicker 내부 EditText 검증(`WheelField`·`bindWheel`)과 인라인 오류 줄이 이 원칙을 따릅니다.
  - 알바로그 — N잡 알바비 계산기, 근무 기록 달력 관리 앱(App Store, https://apps.apple.com/kr/app/%EC%95%8C%EB%B0%94%EB%A1%9C%EA%B7%B8-n%EC%9E%A1-%EC%95%8C%EB%B0%94%EB%B9%84-%EA%B3%84%EC%82%B0%EA%B8%B0-%EA%B7%BC%EB%AC%B4-%EA%B8%B0%EB%A1%9D-%EB%8B%AC%EB%A0%A5-%EA%B4%80%EB%A6%AC/id6749270177): «근무한 날을 달력에 기록 — 날짜를 선택해 근무시간을 입력하고», «출퇴근 입력시간 기본값을 설정할 수 있도록 개선», «출퇴근 시간 입력시 5분단위에서 1분단위로 변경». PayCal은 1분 단위 시각을 휠·키패드로 직접 입력하고 잘못된 값을 거부합니다.
  - WorkPay(https://apps.apple.com/us/app/id6759448153?l=ko)·알바수첩(https://rexyrex.github.io/apps/alba_pay/): «휴게시간이 법정 기준보다 짧으면 저장하기 전에 알려 줘요», «달력에서 날짜를 눌러 바로 넣고». PayCal의 휴게시간 범위 오류 인라인 안내·달력 날짜 탭과 맞닿습니다.
- **입력 검증 규칙(`NumberInput`·`DateTimeInput`, 순수 Java)**: `NumberInput.parse/state/isValid/clamp/step/stepFromText/decimalState/errorText/requiredText` — ASCII 정수만 엄격 판정, EMPTY/VALID/INVALID/RANGE 상태, 조용한 클램프 대신 명시적 오류 문장. `DateTimeInput.dateError/dateTextError/parseDateText/timeError/timeTextError/parseTimeText` — 1900~2999년·1~12월·1~31일·0~23시·0~59분 범위와 `LocalDate.of`로 존재하지 않는 날짜(평년 2/29·2/30·4/31 등)를 거부. 단위/회귀 테스트: `13월`, `0월`, `32일`, `0일`, `2025-02-29` 거부, `2024-02-29` 허용, `2026-04-31` 거부, `24시`·`25시`·`60분` 거부, `00:00`·`23:59` 허용.
- **UI**: `MainActivity.WheelField`·`bindWheel`·`setWheelValue`(NumberPicker 내부 EditText의 실제 입력 글자를 읽어 검증하고 포커스 아웃 시 조용히 되돌리지 않음), 날짜 피커의 연·월·일 휠 + 기존 달력, 시간 피커의 시·분 휠 + [00][15][30][45] 칩, 연·월 피커의 검증, `PickerConfirm`으로 [확인] 차단. 나머지 숫자 칸은 `NumberCheck`/`DecimalCheck`·`attachNumberCheck`/`attachDecimalCheck`·`requireNumber`/`requireDecimal`로 통일.
- **홈 월 띠 1줄 요약(`HomeCalendar.monthStrip`)**: 기존 `MonthCompare`(전월 대비)·`GoalProgress`(목표 달성률)·`PaydayCountdown`(급여일 D-day)을 재사용해 `전월 +124,500원 (+6.4%) · 목표 72% · 급여일 D-5`처럼 한 줄로 잇습니다. 새 계산 규칙 없음, 띠 높이 예산 48dp 유지.
- **교차 패치(PadCTS v1.2.8·PadGuard v0.2.5)**: `UiTokens.scaleAlpha` + `LiquidGlassDrawable.setAlpha` 알파 배수(유리 반투명 알파 보존, 림·렌즈 그라데이션도 배수), `AppUpdater.summarizeBody` 제어/ANSI/FORMAT 문자 정제, `parseReleaseJson`의 `html_url` 검증(`github.com`·`api.github.com` https만), `isSafeWebUrl`·`hasUnsafeUrlChars` 백슬래시/제어/user-info 거절, `UpdateCenter.latestUrl` 재검증, `Views.clamped`/`clampedFrame`·`NarrowLayout.contentLeftDp`로 가로모드 상단 바 960dp 정렬.
- **검증**: `PayCalTest.v045InputAudit` 41개 — NumberInput·DateTimeInput 경계(위 목록 전부), 전체 2,841/2,841 PASS, `monthStrip` 조합, `UiTokens.scaleAlpha`, `AppUpdater` 정제·`html_url`·백슬래시 URL, `contentLeftDp`(1280→184·800→24·360→16), 피커·숫자 칸 소스 계약.

## 43. 금액 입력칸 전수 검증·입력 초안 보존·교차 패치 (v0.4.6)

- **요구 출처**: v0.4.5 보고의 v0.4.6 후보 ①(금액 입력칸 상한 초과 안내 — "MoneyInput이 상한 초과 시 조용히 상한값으로 저장하는 것을 최대 100,000,000원까지 입력할 수 있습니다 인라인 오류로 차단"), 교차 패치 항목(PadCTS v1.3.0·PadFont v1.3.0·NextStop v0.1.22·SmoothOS v0.3.9 — crossedBoundary 같은 칸 오인 햅틱 수정·NumberInput.Draft 초안 보존·AppUpdater 태그 Location protocol-relative 거절·수동 5홉·업데이트 카드 릴리스 노트 요약·APK 크기 MB·대기 APK 메타), 홈 360dp 좁은 화면 글자 잘림 점검·5초 되돌리기 연속 입력 경합 검증, `reference-skills/README.md` 5종 체크리스트.
- **벤치마크/원칙(2026-12-29)**: `ponytail`(공유 코드 한 곳에서 근본 원인 수정 — 금액 클램프를 모든 호출부가 쓰는 `MoneyInput`/`MoneyCheck` 한 곳으로, 비자명 로직에 회귀 테스트), `security-audit-skill`(변형 경로 — 태그 Location protocol-relative/다른 저장소/`..` 경로까지 재검증), `impeccable`·`taste-skill`(칸 폭에 맞춘 결과·단위 표시, 새 장식 없음), `ECC`(plan → test → implement → review → verify → remember → improve).
- **금액 검증 규칙(`MoneyInput`, 순수 Java)**: `state(raw, min, max)`(EMPTY/VALID/INVALID/RANGE), `isValid`, `value`, `invalidText`, `requiredText`, `negativeText`, `rangeText`("최대 100,000,000원까지 입력할 수 있습니다"), `belowMinText`, `errorText`, `Draft.of/dirty/draftText`. ASCII 숫자와 천 단위 쉼표·끝의 「원」만 받고, 문자·소수점·전각/아랍어 숫자는 INVALID, 음수·상한 초과·하한 미만·18자리 초과는 RANGE. 기존 `parse`·`clamp`·`parseClamped`는 백업·옛 경로 호환용으로 유지.
- **입력 초안(`NumberInput.Draft`·`MoneyInput.Draft`)**: 원문을 제어 문자 없이 최대 글자 수까지 보관하고 검증 결과(state·message·valid)를 함께 든다. `MainActivity.calcIntDrafts`·`calcMoneyDrafts`·`calcDraftsRestored`(계산기 11칸), `activeDialogFormDraft`·`formDraftToRestore`(추가 지급·차감 `adj`, 근무지 `wp`, 스캔 확인 `scan` 폼), `onSaveInstanceState`의 `calcDrafts`·`formDraft`, `restoreOpenDialogs`·`reopenFormFromDraft`·`takeFormDraft`로 다시 그리기·onPause·재생성·테마/언어 전환 뒤에도 입력 중 글자와 인라인 오류를 복원한다(저장 전에는 값으로 적용하지 않음).
- **교차 패치**: `TabBarMath.crossedBoundary`(floor 변경 시에만 경계 — 같은 칸 이동은 −1)·`BOUNDARY_HAPTIC_MIN_MS=45`·`LiquidGlassTabBar` 드래그 경계 햅틱·NaN 좌표 방어, `AppUpdater.isAllowedTagLocation`·`hasSafePath`(protocol-relative `//evil`·다른 저장소·`..` 거절)·`fetchLatestTag` 수동 5홉(`MAX_REDIRECT_HOPS`)·`summarizeLine`·`formatBytes`(십진 KB/MB/GB/TB), `UpdateCenter.latestApkSize`·`PendingMeta`·`pendingMeta`(버전명·버전 코드·최소 SDK·용량), `HomeCalendar.fitCellText`·`cellPayLabel`, `NarrowLayout.calendarCellTextMaxChars`, `HomeCalendar.Undo` 결과 상태 불일치 거절.
- **검증**: `PayCalTest.v046Audit` — MoneyInput 상태·문구·초안(상한·음수·비숫자·쉼표·원·경계), NumberInput.Draft, crossedBoundary(같은 칸 −1·경계 통과·NaN), AppUpdater 태그 Location 거절·5홉·safeRedirectUrl protocol-relative, summarizeLine·formatBytes(9.93 MB·이진 단위 없음), UpdateCenter/카드 소스 계약, cellPayLabel·fitCellText·360dp 글자 예산, Undo 경합 거절, Draft 보존·금액 검증 적용 소스 계약. 2,874/2,874 PASS.


## 44. 금액 보정 스텝·단축 금액 칩·업데이트 릴리스 링크·지난주 복사·D-day 탭 이동 (v0.4.7)

- **요구 출처**: v0.4.6 보고의 v0.4.7 후보 ①(금액 칸 보정 `[−][+]` 스텝 + `＋5만`·`＋10만` 단축 금액 칩), ②(업데이트 카드 릴리스 링크·대기 APK 설치 요약·`formatBytes` 999,999 B→`1.00 MB` 반올림 경계 — PadCTS v1.3.1 교차 패치), ③(홈 「지난주 복사」·D-day 탭 이동), 교차 패치 점검(AppUpdater API 확인 첫 URL 포함 전 홉 수동 5홉 리다이렉트·`isAllowedCheckUrl` 경로 제한·`tagFromLatestPageBody` 저장소 스코프), `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 금액 보정 규칙은 모든 칸이 쓰는 `MoneyInput.step` 한 곳에 두고 `MoneyCheck`의 기존 검증 경로(범위 초과·음수 인라인 오류 + 저장 차단)를 그대로 타게 했으며, 새 추상화·그라데이션·장식 없이 기존 `choiceChip`/`chipRow`/`scrollRow` 토큰만 썼다. 보안은 변형 경로(다른 저장소 GitHub API 경로·다른 저장소 200 본문 태그 링크·protocol-relative Location·loopback 테스트 서버 정책 분리)를 테스트로 재확인했다.
- **금액 보정 스텝(`MoneyInput`, 순수 Java)**: `step(raw, delta)` — 유효 금액에 delta를 더한 새 ASCII 숫자 글자(빈 칸·비숫자는 0원, long 범위 포화), `stepBase(raw)` — 음수·상한 초과 글자도 적은 수는 그대로 읽고 overflow만 포화, `stepLabel(delta)`(`−1만`·`+5만`·`+10만`·`+1,000`), `stepDescription(delta)`(`금액 1만 원 더하기`), `STEPS_SALARY`(−10만·−1만·+1만·+5만·+10만), `STEPS_HOURLY`(−100·+100·+500·+1,000), `STEP_MAN`·`STEP_FIVE_MAN`·`STEP_TEN_MAN`·`STEP_HUNDRED`·`STEP_FIVE_HUNDRED`·`STEP_THOUSAND`.
- **UI**: `MainActivity.attachMoneySteps(parent, edit, steps)` — `attachMoneyCheck` 바로 위에 48dp `choiceChip` 줄(가로 스크롤)을 붙이고, 누르면 `edit.setText(MoneyInput.step(...))` + 커서 끝으로. 금액 칸 21곳 전수 배선, 시급 4곳은 `STEPS_HOURLY`.
- **업데이트 카드(`AppUpdater`, `MainActivity`)**: `shortSha(sha)`(앞 12자 + `…`), `signerSummaryText(state)`(서명 일치·불일치·확인 불가), `releasePageUrl(checkedHtmlUrl)`(검증된 html_url 또는 고정 `RELEASES_LATEST`), `isAllowedReleasePageUrl(url)`(이 저장소 `https://github.com/WaraGe/PayCal/releases/...`만), `openReleasePage(url)`(`isAllowedReleasePageUrl` + `ACTION_VIEW`, 실패 시 클립보드 복사). `formatBytes`는 반올림해 `1000.00`이 되는 경계를 다음 단위로 올린다(999,999 B→1.00 MB·999,999,999 B→1.00 GB·999,999,999,999 B→1.00 TB).
- **교차 패치(PadCTS v1.3.1·PadFont v1.3.0·PadRemote v0.1.20)**: `isAllowedCheckUrl`이 `api.github.com/repos/WaraGe/PayCal`·`github.com/WaraGe/PayCal` 경로만 허용(다른 저장소·dot segment·2048자 초과·공백/제어/FORMAT 거절), `fetchLatestApi(apiUrl, apiAllowed)`가 첫 URL과 모든 홉을 정책으로 검증(`fetchLatest()`는 `isAllowedCheckUrl`, 테스트 이음새는 loopback 허용 정책), `tagFromLatestPageBody(body, truncatedAtEnd)`·`isValidVersion(version)`·`readHtmlTagScoped(in, maxBytes)`로 200 HTML 폴백이 이 저장소 태그만 읽는다.
- **홈**: 「지난주 복사」 48dp 전폭 버튼(`copyLastWeekToSelected` → `ShiftPlanner.copySameWeekdayLastWeek`), 월 띠의 급여일 D-day 배지(`PaydayCountdown.nearest().badgeLabel()` → 누르면 `selectTab(TAB_PAY)`).
- **검증**: `PayCalTest.v047Audit` — MoneyInput.step(더하기·빼기·음수·상한 초과·overflow 포화·라벨·설명·상수·배선 21곳), formatBytes 경계 999,999 B→1.00 MB·999,999,999 B→1.00 GB·999,999,999,999 B→1.00 TB, shortSha·signerSummaryText·releasePageUrl·isAllowedReleasePageUrl·isAllowedCheckUrl 경로·isValidVersion·tagFromLatestPageBody 저장소 스코프·잘림, 로컬 HTTP 서버(운영 정책 loopback 거절·다른 저장소 API 리다이렉트 거절·다른 저장소 200 본문 거절·다른 저장소 링크 뒤 이 저장소 태그 채택), 지난주 복사 1건·중복 0건, PaydayCountdown D-12·monthStrip, 홈 소스 계약, 문서·버전(README 6개 언어).

## 45. 「지난주 복사」 되돌리기·업데이트 카드 마무리·다운로드 홉 정책·「-0」 거부 (v0.4.8)

- **요구 출처**: v0.4.7 보고의 v0.4.8 후보 ①(실기기 감각은 범위 밖), ②(업데이트 카드 릴리스 링크 공유·체인지로그 보기 — `[주소 복사]`·`[공유]`, 대기 APK SHA-256 전문 접이식), ③(홈 「지난주 복사」 직후 [되돌리기] 막대 연결)과 성욱님의 교차 패치·심층 감사 지시.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 공유 규칙을 한 곳(`ShiftPlanner.copyDayIds`·`HomeCalendar.copyLastWeekUndo`·`AppUpdater.isAllowedDownloadUrl`·`TabBarMath.boundaryHapticDue`·`NumberInput`/`MoneyInput`)에서 고치고, 비자명 로직(복사 되돌리기 경합·다운로드 홉·부호 붙은 0·초안 길이)에 회귀 테스트를 붙였습니다.
- **홈 복사 되돌리기(`ShiftPlanner`, `HomeCalendar`, 순수 Java)**: `copySameWeekdayLastWeekIds`·`copyDayIds`(새 근무 id 목록, 기존 건수 메서드는 목록 크기), `Undo.addedShifts`·`AddedShift` 스냅샷(시작·종료·휴게·특근·결근), `copyLastWeekUndo(data, copiedIds)`(`label = "지난주 복사"`, `doneText = "지난주 복사를 되돌렸습니다"`), `undo`는 하나라도 바뀌었으면 아무것도 지우지 않고 거절, 복사본이 이미 사라졌으면 남은 것만 삭제. `MainActivity.copyLastWeekToSelected`·날짜 상세 「지난주 복사 (같은 요일)」 버튼이 `render()` 뒤 `showUndoBar`(5초 `UNDO_SHOW_MS = 5000L`, 48dp [되돌리기])를 띄웁니다.
- **업데이트 카드(`AppUpdater`, `UpdateCenter`, `MainActivity`)**: `shortFingerprint`(앞 8…뒤 6 hex, 64자 hex 아니면 빈 문자열)·`UpdateCenter.installedSignerFingerprint/pendingSignerFingerprint`(서명 인증서 `getApkContentsSigners` 지문) → `설치 서명 키:`·`대기 APK 서명 키:` 캡션. `NOTES_SUMMARY_CHARS = 140`·`NOTES_FULL_MAX_CHARS = 4000`·`NOTES_FULL_MAX_LINES = 200`·`notesCollapsible`·`notesFull`(서로게이트 안전, `…`) → [더 보기]/[접기] 토글(`ui` prefs `update_notes_open`). 대기 APK SHA-256 전문은 `shortSha` 요약과 [SHA-256 전문 보기]/[SHA-256 접기](`ui` prefs `update_sha_open`). [릴리스 페이지 열기] 옆 [주소 복사]·[공유] 버튼은 `isAllowedReleasePageUrl` 재검증 뒤 클립보드·`shareText`로 넘깁니다.
- **교차 패치(PadCTS v1.3.2·PadGuard v0.2.7·NextStop v0.1.23·SmoothOS v0.4.2)**: `AppUpdater.isAllowedDownloadUrl(url)`(trim 일치·2,048자·`hasUrlSafeChars`·`hasSafePath`·user-info 거절·443 포트·https — `github.com/WaraGe/PayCal/releases/download/…`, `api.github.com/repos/WaraGe/PayCal…`, `*.githubusercontent.com` 리터럴 경로, loopback http/https는 테스트 이음새), `downloadBytes(url, listener)` → `downloadBytes(url, listener, AppUpdater::isAllowedDownloadUrl)`, 테스트 이음새 `downloadBytes(url, Predicate)`·3인자 본체 — 첫 URL·모든 홉 연결 전 정책 검사, 원문 `Location` 글자 검사 후 `new URL(u, rawLoc)`로 해석, `MAX_REDIRECT_HOPS = 5`. `TabBarMath.boundaryHapticDue`(45ms, 시계 역행 거절)·`crossedBoundary` 무한대 −1, `LiquidGlassTabBar` `wasDragging` 이중 `CLOCK_TICK` 방지·무한대 좌표 무시. `NumberInput.parse`는 `-0`·`-000`·`+0`을 INVALID, `MoneyInput.scan`은 `rejectSignedZero`로 `-0`·`-000원`을 INVALID, 두 `draftText`는 앞뒤 공백 trim 뒤 길이 상한(18·21자).
- **검증**: `PayCalTest.v048Audit` — 복사 id 목록·copyLastWeekUndo·일괄 되돌리기·경합 거절·일부 삭제·null, 홈/대화상자 배선, notesCollapsible/notesFull(140자·4,000자·200줄·서로게이트), shortFingerprint, UpdateCenter 지문·카드 소스 계약(더 보기/접기·주소 복사·공유·SHA-256 접이식), isAllowedDownloadUrl 허용·거절(다른 저장소·경로·http·dot segment·% 인코딩·user-info·포트·임의 도메인·2,048자 경계)·946자 서명 주소, 로컬 가짜 HTTP 서버 홉 정책(200·상대 리다이렉트·차단 홉 미연결·다른 호스트·file:·4리다이렉트 성공·5리다이렉트/순환 실패·loopback 이음새), boundaryHapticDue·crossedBoundary 무한대·wasDragging 소스 계약, NumberInput/MoneyInput `-0`·draftText trim, 문서·버전·README 6개 언어.

## 46. 업데이트 확인 기록·체인지로그 보기·버튼 2줄 분리·홈 반복 기록 묶음·호스트 축소 교차 패치 (v0.4.9)

- **요구 출처**: v0.4.8 보고의 v0.4.9 후보 ①(업데이트 확인 기록 3줄 + `[체인지로그 보기]` 다이얼로그), ②(업데이트 카드 버튼 2줄 분리 — 태블릿 420dp 3분할 줄바꿈 방지, PadCTS v1.3.4 교차 패치), ③(홈 반복 기록 묶음 — 「지난주 복사」+요일 반복 칩 한 줄·되돌리기 뒤 [다시 복사] 재시도), 교차 패치(PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24)와 `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 확인 이력·오류 정제·호스트 정책·마커 정제·Undo 검사를 공유 코드 한 곳(`UpdateHistory`·`AppUpdater`·`UpdateCenter`·`HomeCalendar`)에서 고치고, 비자명 로직(이력 파싱·호스트 정확 일치·선형 마커·시계 역행·겹친 Undo 경합)마다 회귀 테스트를 추가했습니다. 새 그라데이션·장식·불투명 알약 없이 기존 `choiceChip`·`scrollRow`·`showGlassDialog`·`Views.actions` 토큰만 씁니다.
- **확인 기록(`UpdateHistory.java`, 순수 Java)**: `MAX_RECORDS = 3`·`MAX_ERROR_CHARS = 120`·`MAX_RAW_CHARS = 4096`. `append`(최신 맨 앞·3건 상한·`at <= 0` 버림), `parse`(손상·비배열·4KB 초과·형식 불일치·`at <= 0` 거절), `sanitizeError`(`AppUpdater.cleanText` 후 줄바꿈→공백·연속 공백 하나·서로게이트 안전 120자 `…`), `Record.hasError`. `UpdateCenter.KEY_CHECK_HISTORY = "check_history"`, `checkHistory(Context)`, `startCheck` 세 경로(실패 응답·성공·catch) 모두 `UpdateHistory.append`를 같은 시각으로 저장하고 예외 경로는 `KEY_LAST_CHECK = failedAt`·`KEY_LAST_OK = false`·`KEY_LAST_ERROR`를 남깁니다.
- **UPDATE 카드(`MainActivity`)**: `확인 기록 (최근 N건)` + `• 성공/실패 · 시각 [— 사유]` 3줄. `[체인지로그 보기]`가 `AppUpdater.notesFull`(4,000자·200줄) 전문을 `showGlassDialog`(높이 85% 상한)로 열고 긴 노트 [더 보기]/[접기]와 같은 버튼 줄에 둡니다. `[릴리스 페이지 열기]` 단독 줄 + `[주소 복사]`·`[공유]` 둘째 줄(두 줄 모두 `isAllowedReleasePageUrl` 재검증).
- **홈 반복 기록 묶음(`ShiftPlanner`, `HomeCalendar`, `MainActivity`)**: `WEEKDAY_CHIPS_KO = {"월"…"일"}`, `weekdayTarget(source, weekdayMon0)`(같은 주 월~일 날짜·같은 날/잘못된 요일 `null`), `copyToWeekdayIds`(기존 `copyDayIds` 규칙). `HomeCalendar.copyWeekdayUndo`·`copyLastWeekUndo(data, copiedIds, dateIso)`·`Undo.retryDate`·`retryWeekday`·`hasCopyRetry`. 홈 선택일 패널의 「지난주 복사」 옆 가로 스크롤 요일 칩(48dp 최소 폭·contentDescription), `copySelectedToWeekday`, `showActionBar`(showUndoBar의 [되돌리기]·되돌리기 뒤 [다시 복사] 공용 5초 막대), `retryCopy`.
- **교차 패치(PadCTS v1.3.4·PadFont v1.3.2·NextStop v0.1.24)**: `AppUpdater.DOWNLOAD_URL_MAX = 2048`, `isAllowedDownloadUrl`·`isTrustedUpdateHost`의 와일드카드 `*.githubusercontent.com` 제거 → `objects.githubusercontent.com`·`release-assets.githubusercontent.com` 정확 일치(raw/user-images/gist 등 거절, 실제 302 서명 `Location` 약 945자 통과), `stripLeadingMarker` 선형 `>`/`#` 걷어내기, `TabBarMath.boundaryHapticDue` 시계 역행 선검사, `UpdateCenter.installedSignerFingerprint` 프로세스 캐시·`pendingSha` `isSha256Hex` 소문자 검증. 감사 수정: `HomeCalendar.undo`가 겹친 Undo의 경합 보호를 모두 변경 전에 검사.
- **검증**: `PayCalTest.v049Audit` — UpdateHistory 왕복·3건 상한·정제(제어/FORMAT/줄바꿈/120자/서로게이트)·손상·`at<=0`, UpdateCenter 3경로 이력·예외 실패 기록·지문 캐시·pendingSha 검증, 카드 기록 3줄·체인지로그·버튼 2줄 분리 소스 계약, DOWNLOAD_URL_MAX·정확 호스트 허용/거절·945자 서명 주소·2,049자 거절, summarizeBody 20만 `#` 선형(1.5초 안)·혼합 마커, boundaryHapticDue `Long.MIN_VALUE`·경계, weekdayTarget·copyToWeekdayIds·copyWeekdayUndo·retry 메타·홈 UI 소스 계약, 겹친 Undo 경합 사전 검증·정상 되돌리기, 문서·버전·README 6개 언어·용량 표기. 전체 2,980/2,980 PASS.


## 47. 홈 화면 위젯·오늘 원탭 기록·「월~금」 한 번에 복사·교차 패치 (v0.5.0)

- **요구 출처**: v0.4.9 보고의 v0.5.0 후보 ①②(홈 화면 위젯 + 오늘 [정상]·[휴무] 원탭 기록, 요일 반복 칩 「월~금」 한 번에 복사·이미 입력된 날 건너뜀·카운트 안내·5초 되돌리기), 교차 패치(PadCTS v1.3.5·SmoothOS v0.4.4·PadRemote v0.1.23 — `AppUpdater.isValidAssetSize`/`cleanAssetSize`, `copyToClipboard` null/빈 문자열 선거부와 반환값 토스트, `update_notes_open`/`update_sha_open` pref 위생), `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 위젯 계산·원탭 규칙을 순수 Java `PayWidget` 한 곳에 모으고, 자산 크기 규칙은 `AppUpdater.isValidAssetSize`·`cleanAssetSize` 한 곳에서 검증하며, 요일 묶음 복사는 기존 `copyDayIds`·`hasShift`를 재사용했습니다. 감사는 새 위젯 경로(보관 근무지·이미 기록된 날·중복 탭·시계 역행·열린 화면과의 경합)와 기존 변형 경로(잘못된 요일 재시도·자산 size 0/음수/1e300·복사 실패 스탬프·이전 버전 펼침 상태)를 코드·테스트로 재확인했습니다. 새 그라데이션·장식·불투명 알약 없이 기존 `op_*` 단색 토큰과 48dp 터치만 씁니다.
- **위젯(`PayWidget.java`, 순수 Java)**: `model(data, today, lastStatus, lastStatusAt, nowMs)` — 이번 달 `PayCalculator.calculate`(이번 달 `PayAdjustment` 포함) 실수령액, `PaydayCountdown.nearest(payDay)`, 오늘 상태(정상·특무·휴무·휴가·결근·없음), 안내 문장(이미 기록됨/기록하세요), TalkBack 문장. `STATUS_SHOW_MS = 300_000`(마지막 탭 안내 5분), `sanitizeStatus`(`AppUpdater.cleanText` + 줄바꿈 공백 + 연속 공백 하나 + `STATUS_MAX_CHARS = 80` 서로게이트 안전 `…`). `handleTap(data, today, kind, workplaceId, nowMs, lastTapMs)` — `KIND_NORMAL`/`KIND_OFF`, `blockedByCooldown`(5초 `DUP_TAP_MS = 5000`, `now < last`·0·음수·`Long.MIN_VALUE` 안전), `HomeCalendar.quickWorkplaceId`로 비보관 기본 근무지 선택, `HomeCalendar.addNormal`/`addOff` 그대로 사용. `ACTION_NORMAL`/`ACTION_OFF`/`ACTION_DATA_CHANGED`/`ACTION_OPEN`, `KEY_LAST_TAP_MS`/`KEY_STATUS_TEXT`/`KEY_STATUS_AT`/`KEY_ACTIVE_WORKPLACE`/`KEY_WIDGET_DIRTY`, `PREFS_WIDGET = "paycal_widget"`.
- **위젯 안드로이드(`PayCalWidget.java`·`WidgetActionReceiver.java`·`res/layout/widget_paycal.xml`·`res/xml/paycal_widget_info.xml`·`res/drawable/widget_*`)**: `AppWidgetProvider` + `RemoteViews`, `PendingIntent.getActivity(MainActivity)`와 `PendingIntent.getBroadcast(WidgetActionReceiver)` + `FLAG_IMMUTABLE` — 새 권한 0개. `WidgetActionReceiver`는 `exported=false`, 두 액션만 처리해 `PayStore.save`·`paycal_widget` prefs·`widget_data_dirty`·패키지 한정 `WIDGET_DATA_CHANGED` 브로드캐스트·`PayCalWidget.updateAll`. 4×2(250×110dp, 최소 180×100dp), 30분 갱신(1800000ms), `home_screen`. 버튼 `wrap_content + minHeight 48dp`, TalkBack `contentDescription`. 위젯 배경은 단색 `op_background`(라이트 `#FFFFFF`/다크 `#000000`), 1dp `op_outline`, 20dp 모서리 — 그라데이션 0%.
- **MainActivity 연동**: `onResume`에서 내부 브로드캐스트 등록(`Context.RECEIVER_NOT_EXPORTED`, API 33+)·`onPause`에서 해제, `reloadIfWidgetChanged()`( `SafePrefs.getBoolean(appPrefs().getAll(), KEY_WIDGET_DIRTY, false)` → `PayStore.load(storage())` → `render()`, 입력 다이얼로그가 열려 있으면 미루고 `flushDeferredUpdateDialog()`에서 반영), `saveData()`·`onResume`에서 `PayCalWidget.updateAll(this)`, `saveData()`에서 `active_workplace_id` 기억·`state == null` 때 복원, `PayStore.PREFS_APP = "paycal"` 단일 상수.
- **요일 반복 칩 확장(`ShiftPlanner`, `HomeCalendar`, `MainActivity`)**: `MON_FRI_MASK = 31`, `maskDayCount`, `WeekdayCopyResult`(addedIds·filledDates·skippedDates), `copyToWeekdaysIds(data, source, mask)`(같은 요일 제외, 이미 근무·휴무·휴가 있는 날은 덮어쓰지 않고 건너뜀, 기존 `copyDayIds` 규칙), `hasRecordOn`. `HomeCalendar.copyWeekdaysUndo`·`Undo.retryMask`·`RETRY_WEEKDAYS = -2`. 홈 선택일 패널 `[월~금]` 칩(48dp·contentDescription), `copySelectedToWeekdays` 카운트 안내(`이번 주 N일에 근무 N건을 복사했습니다 · 이미 기록된 N일은 건너뜀`)·5초 [되돌리기], `retryCopy(dateIso, weekday, mask)`가 `RETRY_WEEKDAYS`도 처리.
- **교차 패치**: `AppUpdater.MAX_ASSET_BYTES = MAX_APK_BYTES`(20,971,520 B), `isValidAssetSize(size)`(1~상한만), `cleanAssetSize(size)`(무효는 0) — `parseReleaseJson`이 size 0·음수·상한 초과·`1e300`(Long.MAX_VALUE 둔갑) 자산을 버리고, `UpdateCenter.latestApkSize`·`startCheck`는 `isValidAssetSize`/`cleanAssetSize` 통과 값만 씁니다. `MainActivity.copyToClipboard`을 `boolean` 반환으로 바꿔 `text == null || text.isEmpty()` 선거부, 클립보드 없음·예외도 false, `toastCopied(copied, 성공 문구)`로 성공/실패 토스트 구분(실패: "복사할 내용이 없거나 클립보드에 복사하지 못했습니다"). 업데이트 카드 pref 위생 — `update_notes_version`·`update_sha_apk` 키로 버전·대기 APK가 바뀌거나 새 버전/대기 SHA가 없으면 `update_notes_open`·`update_sha_open`을 지웁니다.
- **감사 수정**: ① `HomeCalendar.copyWeekdayUndo` 잘못된 요일(-1·7 등) → 예전에는 `retryWeekday = -1`이라 [다시 복사]가 지난주 복사를 실행 → 이제 `retryDate`를 비워 재시도 불가. ② 위젯 기록과 열려 있던 화면의 데이터 경합 → `widget_data_dirty` + 패키지 한정 내부 브로드캐스트 재읽기, 다이얼로그 중 미룸. ③ 자산 size 0·음수·거대값 통과 → `isValidAssetSize`/`cleanAssetSize`. ④ JSON 백업 복사 실패에도 성공 토스트·`rememberBackupStamp`가 남던 문제 → 복사 성공일 때만. ⑤ 이전 버전의 `update_notes_open`이 새 노트에서도 펼쳐지던 문제 → 버전 키로 정리. ⑥ 위젯 5초 방어의 `Long.MIN_VALUE` 오버플로 → `now < last` 선검사.
- **검증**: `PayCalTest.v050Audit` — PayWidget 모델(금액·D-day·오늘 정상/특근/여러 건/휴무/휴가/결근/없음/null 안전), 상태 안내 TTL·`sanitizeStatus`(제어/FORMAT/줄바꿈/80자/서로게이트), `handleTap`(정상·5초 중복·이미 기록·휴무·특무 표시·잘못된 입력·보관 근무지·기본 근무지 선택), `blockedByCooldown` 경계·시계 역행·`Long.MIN_VALUE`, 저장 왕복, `MON_FRI_MASK`·`copyToWeekdaysIds`(수요일 기존 근무 건너뜀·두 번째 호출 모두 건너뜀·휴무 있는 월요일 건너뜀·토요일 원본 5일·다중 근무·빈 원본), `copyWeekdaysUndo`(되돌리기·mask 정리)·잘못된 요일 재시도 불가, 홈 월~금 UI 소스 계약, `isValidAssetSize`/`cleanAssetSize`·`parseReleaseJson` 자산 size 거부(0·음수·상한 초과·1e300·size 없음), `copyToClipboard` 반환값·`toastCopied`·JSON 백업 스탬프 감사, pref 위생 소스 계약, 위젯 매니페스트·XML·레이아웃·drawable·provider/receiver·MainActivity 경합 방지 소스 계약, 문서·버전·README 6개 언어·용량 표기. 전체 3,035/3,035 PASS.

## 48. 위젯 크기별 레이아웃·확인 기록 지우기·진단 복사·GitHub 릴리스 경로 자산 바인딩 (v0.5.1)

- **요구 출처**: v0.5.0 보고의 v0.5.1 후보 ①(위젯 크기별 레이아웃 — 좁은 위젯은 예상 실수령액·급여일 D-day만, 넓은 위젯은 [정상]·[휴무] 원탭 버튼까지, 새 권한 0개)과 ③(업데이트 확인 기록 3줄 지우기 + 오류 사유·소요 시간(ms) 포함 [진단 복사], 복사 실패 시 실패 토스트 구분), 교차 패치(SmoothOS v0.4.5 — GitHub 릴리스 경로 자산 바인딩), `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 크기 판정은 순수 Java `PayWidget.compactForWidth` 한 곳, 경합 합치기는 `PayWidget.mergeExternal` 한 곳, 확인 기록 한 줄·진단 문구는 `UpdateHistory.line`·`diagnostics` 한 곳, 릴리스 경로 규칙은 `AppUpdater.releaseDownloadPath` 한 곳에 두었습니다. 기존 `Views.actions`/`Views.button`·`showGlassDialog`·`op_*` 단색 토큰과 48dp 터치만 썼고 새 그라데이션·장식·불투명 알약은 없습니다. 감사는 위젯/앱 데이터 경합(다이얼로그 중 위젯 기록 덮어쓰기), 「월~금」 복사 되돌리기 경계(잘못된 날짜·같은 요일만 켜진 mask·손상된 Undo 종류), 큰 글꼴 1.15×의 180dp 위젯·360dp/600dp 버튼 폭 예산, TalkBack(숨긴 위젯 줄·버튼 PendingIntent)을 코드·테스트로 재확인했습니다.
- **위젯 크기별 레이아웃(`PayWidget.java`·`PayCalWidget.java`·`res/layout/widget_paycal.xml`, 순수 Java + Android)**: `COMPACT_WIDTH_DP = 220`, `compactForWidth(minWidthDp)`(0 이하·폭 모름은 넓게), `Model.a11yCompact`(금액·D-day만). `PayCalWidget.onAppWidgetOptionsChanged` → `updateOne(context, mgr, id, newOptions)`, `minWidthDp(Bundle)`(`AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH`), `updateAll`은 위젯마다 `mgr.getAppWidgetOptions(id)`로 compact 판정 후 `mgr.updateAppWidget(id, buildViews(app, model, compact))`. `buildViews(c, model, compact)`는 좁은 위젯에서 `widget_today`·`widget_buttons`·`widget_status`를 `View.GONE`, 버튼 PendingIntent 생략, `setContentDescription(R.id.widget_summary, compact ? model.a11yCompact : model.a11y)`. 레이아웃은 D-day를 제목 줄 오른쪽으로 옮겨 `widget_amount`(19sp)가 전체 폭, 버튼 줄 `widget_buttons` id 추가. 매니페스트 권한 2개 그대로(새 권한 0), `WidgetActionReceiver`(exported=false) 변경 없음.
- **확인 기록 지우기·진단 복사(`UpdateHistory.java`·`UpdateCenter.java`·`MainActivity.java`, 순수 Java + Android)**: `Record.elapsedMs`·`MAX_ELAPSED_MS = 3_600_000`·`cleanElapsed`·`append(raw, ok, atMs, error, elapsedMs)`·`parse` `"ms"`(숫자만, 범위 밖 0)·`MAX_LINE_CHARS = 200`·`MAX_REPORT_CHARS = 2000`·`cleanLine`·`line(rec, time)`·`diagnostics(appVersion, lastLine, latestLine, apkSizeLine, pendingLine, installedFp, historyLines)`·`clipReport`. `UpdateCenter.KEY_LAST_ELAPSED = "last_elapsed_ms"`, `lastElapsedMs`(검증 값만), `clearCheckHistory`(`check_history`만 제거), `startCheck`가 `startedAt`/`elapsed`/`failedElapsed`를 재어 세 경로 모두 `KEY_LAST_ELAPSED`·`UpdateHistory.append(…, elapsed)`에 저장. UPDATE 카드에 `[기록 지우기]`(기록 있을 때만)·`[진단 복사]`(항상) 줄, `clearUpdateHistory`, `copyUpdateDiagnostics`(`copyToClipboard` 반환값 → `toastCopied(copied, "업데이트 진단 정보를 복사했습니다")` 실패 토스트 구분, 진단 버튼 contentDescription).
- **교차 패치(SmoothOS v0.4.5)**: `AppUpdater.releaseDownloadPath(path)` — `/WaraGe/PayCal/releases/download/<tag>/<asset>` 정확히 2구간, `v<버전>`(소문자 v·`isValidVersion`) + `PayCal-<버전>.apk` 또는 `PayCal-<버전>.apk.sha256`만. 다른 태그·다른 자산·버전 불일치·추가 구간·대문자 V·`..`·`PayCal-<버전>.sha256` 거절. `isAllowedDownloadUrl`의 github.com 분기가 `return releaseDownloadPath(path);`를 사용(서명 302 호스트 `objects`·`release-assets.githubusercontent.com` 유지).
- **감사 수정**: ① `MainActivity.saveData`가 `PayStore.save` 전에 `mergePendingWidgetChanges()` → `PayWidget.mergeExternal(data, PayStore.load(storage()))`로 다이얼로그 중 위젯이 더한 근무·휴무·[휴무] 특근 표시를 합침(편집된 시각이 다른 근무는 건드리지 않음). ② `HomeCalendar.copyWeekdayUndo`·`copyWeekdaysUndo`가 `isoDate`·`maskHasOtherWeekday`로 잘못된 날짜·같은 요일만 켜진 mask의 재시도를 끔. ③ `hasCopyRetry`가 재시도 종류(-1·0..6·-2는 mask≠0)까지 확인하고 `retryCopy`는 알 수 없는 종류를 안내 토스트로 끝냄. ④ 좁은 위젯 TalkBack `a11yCompact`·숨긴 버튼 PendingIntent 생략. ⑤ D-day를 제목 줄로 옮겨 180dp(안쪽 156dp)에서 1.15× 금액(≈127dp)·제목+D-day(≈152dp)가 들어감.
- **검증**: `PayCalTest.v051Audit` — `compactForWidth` 경계, `a11yCompact`·빈 모델·null, 레이아웃 id 순서, `PayCalWidget` 크기 분기·buildViews 계약(권한 2개), 180dp 폭 예산 1.15×, UpdateHistory 소요 시간 왕복·범위 밖 ms 0·line·diagnostics(헤더/줄/기록 3줄/빈 줄 생략/정제)·clipReport, UpdateCenter 세 경로·clearCheckHistory·lastElapsedMs, UPDATE 카드 버튼·복사 실패 토스트·600dp 2버튼 폭 예산, releaseDownloadPath·isAllowedDownloadUrl 허용/거절·fallbackRelease, copyWeekdayUndo/copyWeekdaysUndo 경계·maskHasOtherWeekday·손상 Undo·월 경계 12/31→1/1 복사·되돌리기, mergeExternal 4종·saveData 순서, retryCopy 방어, 문서·버전·README 6개 언어·용량 표기.

## 49. 위젯 갱신 시각·전월 대비 한 줄·확인 기록 필터·진단 공유·api.github.com releases 제한 (v0.5.2)

- **요구 출처**: v0.5.1 보고의 v0.5.2 후보 ②(위젯 갱신 시각·넓은 위젯 전월 대비 1줄), ③(진단 공유·확인 기록 성공/실패 필터), 교차 패치(SmoothOS v0.4.6·PadRemote v0.1.24·PadCTS v1.3.6·PadFont v1.3.5 — `api.github.com` 다운로드 경로 `releases` 한정, 타입 안전 pref 읽기), 심층 감사(큰 글꼴 1.15×·360/600dp 예산·TalkBack·경합·손상 값).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 전월 대비 문구는 `MonthCompare.shortLine` 한 곳에서만 만들고(위젯·홈 월 띠 공유), 위젯 갱신 시각은 `PayWidget.updatedLabel` 순수 함수로 만든다. 다운로드 URL 정책은 `AppUpdater.isAllowedDownloadUrl` 한 곳, 설정 읽기는 `SafePrefs`(`getAll()` + `instanceof`) 한 곳, 진단 본문은 `UpdateHistory.diagnostics` 한 곳으로 모은다. 레이아웃은 순수 단색 표면·0% 그라데이션·48dp 터치를 유지한다.
- **위젯 갱신 시각·전월 대비(`PayWidget.java`, 순수 Java)**: `Model.updated`·`Model.compare`, `updatedLabel(today, nowMs, zone)`(`M/d HH:mm 갱신`, `nowMs` 0 이하·2100년 이후는 날짜만), 6인자 `model(..., ZoneId)` 본체(5인자는 `ZoneId.systemDefault()`로 위임). 바로 전 달을 같은 `PayCalculator`·`PayAdjustment.monthKey`로 계산해 `MonthCompare.widgetLine(prevResult, r)`로 `전월 +124,500원 (+6.4%)`·`전월 실수령 같음 · 연장 +2시간`·`전월과 같음`·`지난달 기록 없음`을 만든다. `a11yCompact`에 갱신 시각, `a11y`에 전월 대비 한 줄을 포함한다.
- **`MonthCompare.java`(순수 Java)**: `SHORT_SAME = "전월과 같음"`, `shortLine(Summary)`(직전 기록 없으면 빈 문자열·모든 증감 0이면 `전월과 같음`·실수령 증감 있으면 금액+증감률·실수령 같고 다른 증감만 있으면 첫 항목 하나), `widgetLine(...)`(빈 값이면 `NO_RECORD` `지난달 기록 없음`). `HomeCalendar.monthStrip`이 `shortLine`을 쓰도록 통일.
- **위젯 레이아웃·제공자(`res/layout/widget_paycal.xml`·`res/values/strings.xml`·`PayCalWidget.java`)**: `widget_compare`(11sp, 넓은 위젯 전용)·`widget_updated`(10sp, 두 레이아웃 모두), `singleLine`+`ellipsize=end`, 기본 문자열 `widget_compare_default`·`widget_updated_default`. `buildViews`가 좁은 위젯에서 `widget_compare` GONE·빈 문구 줄 GONE. `loadModel`은 `wPrefs.getAll()` 1회 스냅샷으로 `status`·`statusAt`을 읽고, `updateOne`은 `newOptions.containsKey(OPTION_APPWIDGET_MIN_WIDTH)`일 때만 새 옵션을 쓰고 아니면 `mgr.getAppWidgetOptions(appWidgetId)`로 폴백한다. 새 권한 0개(2개 유지).
- **확인 기록 필터·진단 공유(`UpdateHistory.java`·`MainActivity.java`)**: `FILTER_ALL`/`FILTER_OK`/`FILTER_FAIL`·`filterCount`/`filterKeyAt`/`normalizeFilter`/`filterLabel`/`filter`/`countFilter`, `MAX_AT_MS = 4_102_444_800_000`(2100-01-01T00:00:00Z) 상한(`parse`·`append`), `shareFallbackMessage(copied)`. UPDATE 카드의 `전체 N · 성공 N · 실패 N` `choiceChip`(선택 상태 contentDescription), 필터 결과가 없으면 `• 실패 기록이 없습니다`, `updateHistoryFilter`를 `onSaveInstanceState`로 유지, `clearUpdateHistory`가 필터를 전체로 되돌림. `buildUpdateDiagnostics()` 본문을 `[진단 복사]`(`copyToClipboard`+`toastCopied`)와 `[진단 공유]`(`Intent.ACTION_SEND` `text/plain` + `createChooser`, `RuntimeException`이면 클립보드 폴백+안내 토스트)가 공유한다.
- **교차 패치(SmoothOS v0.4.6·PadRemote v0.1.24·PadCTS v1.3.6·PadFont v1.3.5)**: `AppUpdater.isAllowedDownloadUrl`의 `api.github.com` 분기가 `/repos/WaraGe/PayCal/releases` 또는 `/repos/WaraGe/PayCal/releases/...`만 허용(다른 API 경로 거절). `MainActivity.buildUpdateCard`의 직접 `uiPrefs.getBoolean` 두 곳을 `SafePrefs.getBoolean(uiPrefs.getAll(), …)`로 교체 — 타입이 어긋난 설정 값에서도 `ClassCastException` 없음.
- **감사 수정**: ① 직접 `uiPrefs.getBoolean`의 `ClassCastException` → `SafePrefs` ② `PayCalWidget.updateOne` 빈 옵션(최소 폭 키 없음)이 작은 위젯을 넓은 레이아웃으로 그림 → 폴백 ③ `PayCalWidget.loadModel` 이중 `getAll()` 스냅샷 경합 → 1회 스냅샷 ④ `PayWidget.sanitizeStatus`의 O(n²) 공백 접기 → 선형 루프+80자 조기 중단 ⑤ `UpdateHistory.parse`·`append`가 2100년 이후·1e300 시각을 받아들임 → `MAX_AT_MS` 상한 ⑥ `clearUpdateHistory` 뒤 남은 필터가 다음 기록을 숨김 → 필터 초기화.
- **검증**: `PayCalTest.v052Audit` — `updatedLabel`(KST 18:45·자정·0 이하·2100년 이후·null 시간대), `MonthCompare.shortLine`/`widgetLine`(증감·같음·기록 없음·실수령 같고 연장만·null), `PayWidget.model` 전월 대비·갱신 시각·a11y 문장, `sanitizeStatus` 적대적 공백/제어/FORMAT/서로게이트, `UpdateHistory` 필터·`MAX_AT_MS`·`shareFallbackMessage`, `SafePrefs` 타입 불일치, `AppUpdater` api.github.com releases 경로 허용/거절, 위젯 레이아웃 폭 예산(220~250dp·180dp 1.15×), 600dp 3버튼 줄·360dp 필터 칩 예산, 소스 계약, 문서·버전.

## 50. 위젯 5초 되돌리기·전월 대비 단색 강조·진단 기기 줄·digest 엄격 검증 (v0.5.3)

- **요구 출처**: v0.5.2 보고의 v0.5.3 후보 ①(위젯 [정상]·[휴무] 직후 5초 안 상태 줄 탭으로 되돌리기 — `WidgetActionReceiver` 되돌리기 액션, 새 권한 0개), ③(진단 본문에 Android 버전·versionCode·언어 한 줄, 위젯 전월 대비 증감 부호에 따른 단색 강조), 교차 패치(PadFont v1.3.6·PadRemote v0.1.25·NextStop v0.1.27 — `digest` SHA-256 엄격 검증, JSON 중첩 깊이 64, `startCheck` 실패 경로 prefs 쓰기 `RuntimeException` 가드), `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 되돌리기 규칙은 `PayWidget.handleUndo`·`undoAvailable`·`encodeUndo`/`decodeUndo` 한 곳, 증감 방향은 `MonthCompare.Summary.direction` 한 곳, digest 규칙은 `AppUpdater.sha256Digest` 한 곳에 두었습니다. 화면 경합은 새 규칙을 만들지 않고 기존 `HomeCalendar.undo`의 경합 보호를 그대로 재사용했습니다. 새 그라데이션·장식·불투명 알약 없이 기존 `op_*` 단색 토큰과 48dp 버튼만 씁니다.
- **위젯 되돌리기(`PayWidget.java`·`PayCalWidget.java`·`WidgetActionReceiver.java`, 순수 Java + Android)**: `ACTION_UNDO = "dev.warage.paycal.action.WIDGET_UNDO"`, `UNDO_WINDOW_MS = 5000`, `UNDO_TIP = "탭하여 되돌리기"`, `KEY_UNDO`/`KEY_UNDO_AT`/`KEY_UNDO_DATE`/`KEY_PENDING_UNDO`/`MAX_PENDING_UNDO = 4`, `UNDO_DONE`/`UNDO_EXPIRED`/`UNDO_NONE`/`UNDO_CONFLICT`. `TapResult.undo`, `UndoResult`, `undoAvailable(undoAtMs, nowMs, undoDate, today)`, `handleUndo(data, today, undoPayload, undoAtMs, undoDate, nowMs)`, `encodeUndo`(JSON: addedShift·addedLeave·changedShift·marked·prevEnd·prevBreak·prevSpecial·hasNew·newStart·newEnd·newBreak·newSpecial), `decodeUndo`(타입·범위·id·2KB 검증), `pendingUndos`/`appendPendingUndo`. `PayWidget.model(..., ZoneId, boolean undoReady)`가 `Model.canUndo`를 켜고 상태 줄에 `탭하여 되돌리기 · `를 붙입니다(5·6인자 model은 그대로). `PayCalWidget.loadModel`은 한 번의 `wPrefs.getAll()` 스냅샷에서 되돌리기 상태를 읽고, `buildViews`는 `model.canUndo`일 때만 `widget_status`에 `ACTION_UNDO` PendingIntent(요청 코드 4)를 겁니다. `WidgetActionReceiver`는 `recordTap`에서 바뀐 탭에만 `KEY_LAST_TAP_MS`와 Undo 스냅샷을 쓰고, `applyUndo`에서 `HomeCalendar.undo`로 되돌려 저장·dirty 표시·중복 탭 시계 해제·`pending_undo` 추가·내부 브로드캐스트를 합니다.
- **전월 대비 색 강조·진단 기기 줄(`MonthCompare.java`·`PayCalWidget.java`·`UpdateHistory.java`·`UpdateCenter.java`·`MainActivity.java`)**: `Summary.direction()`(+1/-1/0), `PayWidget.Model.compareSign`, `PayCalWidget.buildViews`의 `rv.setTextColor(R.id.widget_compare, c.getColor(op_success|op_danger|op_text_secondary))`. `UpdateHistory.environmentLine(androidRelease, versionCode, language)`(`Android 15 · versionCode 53 · ko-KR`), 8인자 `diagnostics(appVersion, envLine, …)`(`기기:` 줄을 `앱:` 바로 아래), 7인자 호환. `UpdateCenter.currentVersionCode(Context)`(API 33+ `PackageInfoFlags`, `getLongVersionCode`). `MainActivity.buildUpdateDiagnostics`가 `Build.VERSION.RELEASE`·`UpdateCenter.currentVersionCode(this)`·`Locale.getDefault().toLanguageTag()`를 넘깁니다.
- **교차 패치(`AppUpdater.java`·`UpdateCenter.java`·`Json.java`)**: `AppUpdater.sha256Digest(String)` — `sha256:<64 hex>`·맨 64-hex만 소문자 64-hex로, `sha512:`/`md5:`/길이·문자 오류는 null. `parseReleaseJson`은 자산 `digest`를 이 값만 저장(아니면 `""`), `expectedSha`도 이 헬퍼만 사용. `Json.Parser.MAX_DEPTH = 64`와 `AppUpdater.JsonParser.MAX_JSON_DEPTH = 64`(65단계부터 예외, `StackOverflowError` 방지). `UpdateCenter.startCheck`의 `!r.ok` 실패 쓰기와 `catch (Throwable)` 실패 쓰기 모두 `RuntimeException` 가드 — `CHECK.complete()`가 항상 실행되어 확인 슬롯이 영구히 잠기지 않습니다.
- **감사 수정**: ① `MainActivity.mergePendingWidgetChanges`가 `pending_undo`를 `HomeCalendar.undo`로 먼저 적용한 뒤 지우고 `mergeExternal`로 합침(옛 화면 사본의 되돌리기 부활 방지), `reloadIfWidgetChanged`가 전체 재읽기 때 `pending_undo` 제거. ② `WidgetActionReceiver`가 `res.changed`인 탭에만 `KEY_LAST_TAP_MS` 기록(거절·실패 탭이 다음 정상 탭을 막지 않게). ③ undo 성공 시 `KEY_LAST_TAP_MS = 0`으로 같은 버튼을 바로 다시 누를 수 있게. ④ `PayWidget.decodeUndo`가 손상·조작된 스냅샷(비객체·타입 불일치·소수·범위 밖·이상한 id·2KB 초과)을 거절. ⑤ `AppUpdater.sha256Digest`로 비-SHA-256 digest를 한 곳에서 거부.
- **검증**: `PayCalTest.v053Audit` — `direction()`(증감·같음·기록 없음·실수령 같고 연장/특근/근무일만), `PayWidget.model` compareSign·canUndo·되돌리기 안내 접두사·TTL 경계, `handleTap` TapResult.undo·`encodeUndo`/`decodeUndo` 왕복·손상 10종·`handleUndo`(정상/휴무/경계 5000ms/시계 역행/날짜 넘김/충돌/두 번), `pendingUndos`·`appendPendingUndo`(상한 4·손상), `sha256Digest` 허용/거절·`parseReleaseJson`·`expectedSha` 회귀, `Json.parse`·`parseReleaseJson` 64/65/10만 중첩, `UpdateCenter.startCheck` 가드 소스 계약, `UpdateHistory.environmentLine`·8인자 diagnostics, 대비(라이트 5.34/6.54·다크 11.53/9.20)와 1.15× 폭 예산, 위젯 레이아웃·제공자·리시버·MainActivity 소스 계약, 문서·버전·README 6개 언어·용량 표기. 전체 합계는 완료 보고에 기록.

## 51. 확인 기록 접이식·실패 상세 다이얼로그·업데이트 확인 16초 시간 예산 (v0.5.4)

- **요구 출처**: v0.5.3 보고의 v0.5.4 후보 ①(확인 기록 3줄을 최근 1줄 + `[자세히 보기]` 접이식으로, 실패 줄 탭 시 오류 사유 전문과 실패별 다음 행동 안내를 앱 내 다이얼로그로 — 오프라인·HTTP 403·시간 초과), 교차 패치(SmoothOS v0.4.8의 `UpdateCheck.TOTAL_MS` 16초 예산·홉별 남은 예산·콜백 슬롯, PadFont v1.3.7·PadCTS v1.3.8의 실패 분류·다음 행동·`AccordionPrefs`·guarded `getAll()` 스냅샷·마지막 확인 실패 뒤 묵은 "최신" 표시 방지), 체크섬 `.sha256` 자산과 API `digest` 둘 다 존재 시 불일치 거부 확인, `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 접이식 규칙은 `UpdateHistory.visibleRecords`/`collapsible`/`toggleLabel` 한 곳, 실패 분류·다음 행동·상세 문구는 `UpdateHistory.failureKind`/`nextAction`/`detailMessage` 한 곳, 시간 예산은 `UpdateCheck` 한 곳, 아코디언 허용 목록은 `AccordionPrefs.KEYS` 한 곳에 두었습니다. 접이식 펼침 상태는 기존 `open.<key>` 규칙(`open.update_history`)을 그대로 따라 허용 목록과 pref 정리가 한 목록을 씁니다. 새 권한·새 외부 의존성 0개, 단색 배경·불투명 다이얼로그 유지.
- **확인 기록 접이식·상세(`UpdateHistory.java`·`Views.java`·`MainActivity.java`, 순수 Java + Android)**: `Record.detail`(전문, `MAX_DETAIL_CHARS = 400`, JSON `detail`, 옛 기록은 `error`로 채움)·`sanitizeDetail`·`cleanAndClip` 공통부, `visibleRecords(shown, expanded)`(접힘 1줄·펼침 최대 3건)·`collapsible`(2건 이상)·`toggleLabel`(`자세히 보기`/`접기`), `failureKind`(HTTP 상태→오프라인→시간 초과, 403 우선)·`httpStatus`·`isOffline`/`isHostOnlyOffline`·`failureLabel`·`nextAction(rawError/Record)`·`detailTitle`·`detailMessage(rec, time)`·`detailA11y(rec, time)`. `Views.historyTap(row, a11y, onClick)`가 실패 줄 캡션에 48dp 최소 터치·리플·`›` 표시·TalkBack 설명을 붙이고, `MainActivity.showCheckDetail`이 `showGlassDialog`(확인 버튼 하나)로 엽니다. `buildUpdateCard`는 `open.update_history`(`AccordionPrefs.openPref(UpdateHistory.PREF_KEY)`)로 펼침을 기억하고 기록이 비면 pref를 제거합니다.
- **업데이트 확인 16초 시간 예산(`UpdateCheck.java`·`AppUpdater.java`, 순수 Java)**: `UpdateCheck.TOTAL_MS = 16000`·`MAX_QUEUED_CALLBACKS = 1`·`deadline(startNanos)`(넘침 `Long.MAX_VALUE`)·`remainingMs`·`expired`·`hopTimeoutMs(configured, remaining)`(0이면 연결 전 중단 — `setConnectTimeout(0)` 무한 대기 금지). `AppUpdater.fetchLatest()` → `fetchLatestFromUrls(api, web, allowed, deadlineNanos)` → `fetchLatestApi(apiUrl, apiAllowed, deadlineNanos)`·`fetchLatestTag(url, deadlineNanos)`가 홉마다 `min(TIMEOUT_MS, 남은 예산)`을 connect/read에 주고 본문 읽기 전 read 제한 시간을 다시 맞추며, `readText(in, deadlineNanos)`·`readHtmlTagWithin(in, maxBytes, deadlineNanos)`이 읽기 사이 마감을 확인합니다. 기존 공개/패키지 시그니처(`fetchLatestFromUrls(3인자)`·`fetchLatestApi(2인자)`·`fetchLatestTag(1인자)`·`readHtmlTag(1,2인자)`)는 새 마감으로 위임해 호환됩니다.
- **아코디언 고아 pref 정리(`AccordionPrefs.java`·`Views.java`·`MainActivity.java`, 순수 Java + Android)**: `KEYS` = `weekly_pay`·`tax_compare`·`deposit_history`·`pay_extras`·`split_period_totals`·`period_totals_workplaces`·`year_summary_detail`·`update_history`, `OPEN_PREFIX = "open."`·`HELP_PREFIX = "help."`, `isKnownKey`/`isKnownPref`/`openPref`·`staleKeys(Map)`(허용 목록 밖 `open.*` + 모든 `help.*` + Boolean이 아닌 값, 정렬, 다른 키 보존)·`bool(Map, pref, fallback)`. `MainActivity.cleanOrphanAccordionPrefs()`가 `onCreate`에서 `cleanupStaleApks` 뒤 1회(`RuntimeException` 가드). `Views.prefSnapshot(prefs)`(getAll 예외 시 빈 맵)·`Views.disclosure`가 `AccordionPrefs.bool(prefSnapshot(prefs), pref, openByDefault)`로 읽습니다.
- **체크섬 불일치 거부 확인·감사 수정**: `.sha256`과 API `digest` 둘 다 있으면 `reconcileSha`가 다를 때 null → `downloadAndVerify`가 `update_sha_failed`로 정지(v0.5.4 회귀 테스트로 고정). ① `buildUpdateCard`가 `lastCheckOk`를 먼저 봐 실패 뒤 묵은 `latest`로 "최신 버전입니다"를 보이지 않음(정제 사유, 빈 값 `알 수 없는 오류`) ② `SettingsGroups.updateFailedSubtitle`로 묶음 요약 `v0.5.4 · 확인 실패` ③ 기록이 비면 `open.update_history` 제거 ④ 홉×8초 반복으로 최악 약 80초까지 걸리던 확인을 16초 예산으로 고정 ⑤ 예산 0일 때 `hopTimeoutMs` 0 → 연결 전 `timeout`.
- **검증**: `PayCalTest.v054Audit` — `visibleRecords`/`collapsible`/`toggleLabel` 경계, `sanitizeDetail`(400자·서로게이트·제어/FORMAT), `detail` JSON 왕복·옛 기록 호환, `failureKind`/`failureLabel`/`nextAction`/`detailTitle`/`detailMessage`/`detailA11y`(오프라인·HTTP 403·HTTP 403+timed out 우선·시간 초과·HTTP 503·TLS·빈 값), `UpdateCheck` 경계(16,000ms·deadline 넘침·remainingMs 0/음수/무제한·hopTimeoutMs 0/설정값/남은 예산), 응답 없는 로컬 서버와 drip 서버로 확인 소요 시간 상한·`timeout` 오류, `reconcileSha` 불일치 거부·`expectedSha` 일치, `AccordionPrefs` 허용/고아/손상/`help.*`/정렬/보존·호출 지점 7곳 키 대조, `Views.historyTap`·`Views.disclosure`·`MainActivity` 소스 계약, `lastCheckOk` 분기·`updateFailedSubtitle`, 폭 예산(360dp 카드 안쪽 296dp에서 `[자세히 보기]`/`[접기]` 1.15×), 6개 언어 README·문서 버전.

## 52. 확인 기록 건수 배지·최근 성공률·원탭 [다시 확인]·교차 패치 (v0.5.5)

- **요구 출처**: v0.5.4 보고의 v0.5.5 후보 ①(확인 기록 필터 칩 건수 배지·최근 성공률 한 줄·실패 시 원탭 `[다시 확인]`과 다음 행동 안내 — NextStop v0.1.29·PadCTS v1.3.10·PadGuard v0.3.2 패리티), 교차 패치(SmoothOS v0.4.9·PadCTS v1.3.10·NextStop v0.1.29 — `httpStatus` 단어 경계·HTTP 우선 분류·`isHostOnlyOffline` 구분자-only·`UpdateCheck.hopTimeout` 몫·나머지 올림 오버플로), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 건수·성공률·TalkBack 문구는 `UpdateHistory.count`/`chipLabel`/`chipDesc`/`summaryLine`/`newestFailure` 한 곳, 다음 행동 안내는 기존 `nextAction` 한 곳, 시간 예산은 `UpdateCheck` 한 곳에 두었습니다. 새 화면 장식·그라데이션·불투명 알약 없이 기존 `choiceChip`·`Views.caption`·`Views.callout`·`Views.actions`·48dp 터치·`op_*` 단색 토큰만 썼고, 새 권한·새 외부 의존성 0개입니다.
- **확인 기록 강화(`UpdateHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `count(records, filter)`(null 목록·null 기록 안전, `countFilter` 위임), `chipLabel(filter, records)`(`전체 3`·`성공 2`·`실패 1`), `chipDesc(filter, records, selected)`(`전체 3 필터, 선택됨`), `summaryLine(history)`(`최근 3건 중 성공 2건 (67%)` — 최신 순 최대 `MAX_RECORDS` 3건, 반올림, 빈 기록은 빈 문자열), `newestFailure(records)`. `buildUpdateCard`는 `checkHistory`가 비면 `updateHistoryFilter`를 `FILTER_ALL`로 되돌리고, 필터 칩에 `chip.setSelected(active)` + `setContentDescription(UpdateHistory.chipDesc(...))`를 주며, `histHead` 아래 `summaryLine` caption을 둡니다. 필터 결과(`shownHistory`)에 실패가 있으면 `Views.callout(card, WARNING, "다음 행동", nextAction)` + 별도 `Views.actions` 줄의 `[다시 확인]` 버튼(`!updateBusy && !updateChecking`일 때만 활성, 아니면 alpha 0.45, contentDescription "업데이트 확인을 다시 시도")을 둡니다. 마지막 확인은 실패인데 보이는 실패가 없으면 `lastError`로 다음 행동을 한 번 더 계산합니다.
- **교차 패치(`UpdateHistory.java`·`UpdateCheck.java`, 순수 Java)**: `httpStatus`는 `http ` 앞이 단어 문자(`a-z`·`0-9`·`_`)면 상태 코드가 아닙니다(`myhttp 500` 거부). `failureKind`는 HTTP 상태(403 → `KIND_HTTP_403`, 그 밖의 400~599 → `KIND_OTHER`)를 오프라인·시간 초과보다 먼저 봅니다. `isHostOnlyOffline`은 실제 GitHub 호스트가 없으면(`anyHost=false`) 구분자-only 문자열을 오프라인으로 보지 않습니다(`;`·`|`도 구분자). `UpdateCheck.NO_DEADLINE = Long.MAX_VALUE`, `hopTimeout(wait, deadlineNanos, nowNanos)`는 `leftNanos / 1_000_000 + (leftNanos % 1_000_000 != 0 ? 1 : 0)` 올림에 `Math.max(1, Math.min(wait, leftMs))`를 적용하고 뺄셈 오버플로 시 예산이 남은 것으로 봅니다.
- **감사 수정**: ① `UpdateCenter.startCheck`가 `adoptable=false`인 조용한 확인으로는 진행 중인 수동 확인의 콜백을 가로채지 않음 ② `CHECK_NET.execute`/`NET.execute` 거절·`MAIN.post` 실패 시 슬롯(`CHECK.reset()`/`DOWNLOAD.reset()`)을 되돌리고 확인은 `cb.onChecked(false, null, false, err)`로 실패 전달 ③ `UpdateCenter.available`·`setWaitingInstallPermission`·`snoozeVersion`·`setPopupEnabled`·`pendingApk` 정리 쓰기 2곳을 `RuntimeException` 가드 + 성공 확인 기록 쓰기 실패가 성공 결과를 뒤집지 않음 ④ `checkHistory`가 비면 남은 필터를 전체로 ⑤ `MainActivity.updateErrorText`가 확인·다운로드 실패 안내 문구를 `sanitizeError`로 정제(빈 값 "알 수 없는 오류") ⑥ `onCreate`의 `adoptCheck`/`adoptDownload` 반환값이 false면 busy 플래그 되돌림.
- **검증**: `PayCalTest.v055Audit` — `count`/`chipLabel`/`chipDesc`/`summaryLine`/`newestFailure` 경계(null·빈 목록·null 항목·4건 상한·33%/67%/50%/100%/0%), `httpStatus` 단어 경계(`myhttp 500`·`myhttp 403`·`redirect HTTP 404`·`HTTP 200/999/4030`), HTTP 우선 분류(`HTTP 500 / timed out` → 그 밖·`HTTP 403 / timed out` → HTTP 403·`myhttp 500 / timed out` → 시간 초과), `isHostOnlyOffline` 구분자-only(`/`,` , `/ , /`, `; |`)·호스트-only 오프라인·URL 비오프라인, `UpdateCheck.hopTimeout` 오버플로(`Long.MAX_VALUE-1`)·1ns→1ms·1,000,001ns→2ms·만료 0·`NO_DEADLINE`, 360dp/1.15× 칩 3개·성공률 caption·`[다시 확인]` 폭 예산, `UpdateCenter`/`MainActivity` 소스 계약(adopt 가드·슬롯 해제·prefs 가드·필터 초기화·callout·[다시 확인]·정제·race), 문서·버전·README 6개 언어·용량 표기.

## 53. 업데이트 다운로드 재시도·.part 안전 정리·진단 요약·소요 ms (v0.5.6)

- **요구 출처**: v0.5.5 다음 후보 2(다운로드 재시도 + `.part` 정리 + 전체 시간 예산 — NextStop v0.1.30·PadFont v1.3.8 참고), 후보 3(확인 기록 요약을 진단에 반영 + 소요 ms — PadCTS v1.3.10 패리티), 교차 패치(NextStop v0.1.30·PadGuard v0.3.3·SmoothOS v0.5.0 — `UpdateCheck` 시계 뺄셈 오버플로·`downloadAttempt` `Error` 뒤 `.part` 정리·`openFollowingRedirects` 소켓 누수), `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 다운로드 재시도 규칙은 `AppUpdater.downloadWithRetries`/`isRetryableDownloadError`/`isSpaceFailure` 한 곳, 시간 예산은 `UpdateCheck` + `AppUpdater.DOWNLOAD_TOTAL_MS` 한 곳, 확인 요약은 `UpdateHistory.historySummary` 한 곳에 두었습니다. 새 권한·새 외부 의존성 0개, 새 화면 장식 없이 기존 `Views.callout`·`Views.caption` 토큰만 썼습니다.
- **다운로드 재시도 코어(`AppUpdater.java`, 순수 Java)**: `DOWNLOAD_MAX_TRIES = 3` · `DOWNLOAD_RETRY_BASE_MS = 800L` · `DOWNLOAD_TOTAL_MS = 180_000` · `MAX_APK_BYTES = 64 MB` · `DownloadResult(ok, bytes, attempts, error, isSpace())` · `Sleeper` · `PartOpener` · `downloadRetryPauseMs`(800/1,600/…, 60초 상한) · `isSpaceFailure` · `isRetryableDownloadError` · `downloadDeadline(startNanos)`(덧셈 클램프) · `downloadWithRetries(url, dir, fileName, expectedSha256, expectedSize, listener, maxTries, sleeper, opener, deadlineNanos)` · `downloadAttempt(...)` · `downloadVerified(...)` · `deletePart(File)` · `openFollowingRedirects(url, deadlineNanos)`. `.part`는 `StandardOpenOption.CREATE_NEW` 배타 생성 후 `isSymlink`/`isRegularNoFollow` 재확인, 선언 `Content-Length` 64 MB 초과는 읽기 전 거부, 자산 크기 불일치 거부, `short read N/M`, `fileMatchesSha256`·`apkFileIntact` 통과 뒤 rename·`cleanupStaleApks`, `stored` + `finally`로 `Error` 뒤에도 `.part` 정리.
- **Android 배선(`UpdateCenter.java`·`MainActivity.java`)**: `downloadAndVerify`는 `reconcileSha`로 기대 SHA-256을 먼저 정하고 `AppUpdater.downloadVerified(apk.url, UpdateProvider.updatesDir(app), fileName, expected, expectedSize, progress)`를 호출합니다(`SHA-256 mismatch` → `update_sha_failed`). 대기 APK prefs 쓰기는 `RuntimeException` 가드(`pending prefs write failed`), ENOSPC 안내는 `AppUpdater.isSpaceFailure(detail)` → `저장 공간이 부족합니다 — 불필요한 파일을 정리한 뒤 다시 시도하세요`. 확인 소요 ms는 `System.nanoTime()` → `UpdateHistory.elapsedSince`.
- **진단 요약·소요 ms(`UpdateHistory.java`, 순수 Java)**: `historySummary(List<Record>)` = `chipLabel(전체) · chipLabel(성공) · chipLabel(실패) · summaryLine`(최신 3건만), 9인자 `diagnostics(..., historySummary)`가 `확인 요약: …` 줄을 `설치 서명 키` 뒤·`확인 기록` 앞에 추가(8인자 호환, 빈 요약 생략), `elapsedSince(startNanos, endNanos)`(역행·넘침·1시간 초과 0), `parse`는 `ms`·`at`을 JSON 정수(`Long`)만 인정.
- **교차 패치·감사 수정**: `UpdateCheck.remainingMs`의 `deadline > now` 넘침 가드, `hopTimeout`·`expired` 나노초 비교(1ns 전은 아님), `downloadAttempt` `Error` 정리, `openFollowingRedirects` `handedOff` finally `disconnect`, 다운로드 성공 뒤 prefs 쓰기 예외 분리, 벽시계 → 단조 시계 소요 ms, drip 다운로드 전체 시간 예산.
- **검증**: `PayCalTest.v056Audit` — 재시도 상수·쉼·ENOSPC/재시도 분류·`downloadDeadline` 경계, 로컬 가짜 HTTP 서버(일시 503 재시도 성공·계속 503 3회·404 1회·short read 3회·Content-Length 64 MB+1 사전 거부·ENOSPC opener 즉시 중단·`Error` 뒤 `.part` 정리·체크섬 불일치·자산 크기 불일치·지난 예산 요청 0회·`.part` 심볼릭 링크 방어), `historySummary`·9인자 `diagnostics`·`elapsedSince`·정수 `ms`/`at`, `UpdateCheck` 오버플로·나노초 `expired`, 360dp/1.15× ENOSPC 안내 폭 예산, `UpdateCenter`/`MainActivity` 소스 계약, 문서·버전·README 6개 언어·용량 표기.

## 54. 재시도 진행 안내·다운로드 취소·위젯 되돌리기 만료·진단 공유 템플릿·토큰 마스킹 (v0.5.7)

- **요구 출처**: v0.5.6 다음 후보 1(다운로드 재시도 진행 안내 + 취소 — PadFont v1.3.9 패리티), 후보 2(위젯 되돌리기 안내 만료 처리 + 상태 줄 48dp — v0.5.3부터 이월), 교차 패치(SmoothOS v0.5.1 · PadCTS v1.3.11 · PadFont v1.3.9 — `[진단 공유]` 제목·본문 머리말·공유 앱 없음 안내, `UpdateHistory.maskTokens` 멱등성, `(16초 예산)` 타임아웃 라벨), `reference-skills/README.md` 5종 체크리스트.
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 재시도 안내·취소는 `AppUpdater.downloadWithRetries`/`RetryListener`와 `UpdateCenter.cancelDownload` 한 곳, 위젯 만료 판정은 `PayWidget.undoRefreshDelayMs`/`shouldClearUndo` 한 곳, 마스킹은 `UpdateHistory.maskTokens` 한 곳, 공유 템플릿은 `diagShareSubject`/`diagShareBody` 한 곳에 두었습니다. 새 권한·새 외부 의존성 0개(권한 2개 유지, 정밀 알림 권한 없이 Handler + 불정밀 AlarmManager.set), 단색 배경·48dp 터치 유지.
- **다운로드 재시도 안내 + 취소(`AppUpdater.java`·`UpdateCenter.java`·`UpdateProgress.java`·`MainActivity.java`)**: `RetryListener.onRetry(retry, totalRetries)`·`downloadVerified(..., RetryListener)`·`downloadWithRetries(..., RetryListener)` — 쉼 직전 `onRetry(attempt, tries - 1)`, 시도 시작·리다이렉트 홉·본문 읽기 루프의 `isInterrupted()` 확인, `InterruptedException`이면 플래그 복원 후 `interrupted`. `UpdateProgress.retryLine` = `다시 시도 1/2 — 연결이 끊겨 다시 내려받는 중…`. `UpdateCenter.downloadThread`·`downloadCancelRequested`·`cancelDownload()`(`isDelivering` 거절·interrupt), 워커 `finally`의 `Thread.interrupted()`·참조 해제. `MainActivity`의 `[다운로드 취소]`(취소 중 비활성·alpha 0.45·contentDescription)·`downloadCallback().onRetry`·`업데이트 다운로드를 취소했습니다` 안내·`updateDownloading`.
- **위젯 되돌리기 만료 + 48dp(`PayWidget.java`·`PayCalWidget.java`·`WidgetActionReceiver.java`·`res/layout/widget_paycal.xml`)**: `ACTION_UNDO_CHECK`, `undoRefreshDelayMs(undoAtMs, nowMs)`(0~5000, 시계 역행 5000), `shouldClearUndo(payload, undoAtMs, nowMs, undoDate, today)`(빈 스냅샷 false·시각 없는 손상 true·역행/now 0 false), `PayCalWidget.scheduleUndoRefresh`(메인 Handler `delay + 40ms` 최대 5040ms + 불정밀 `AlarmManager.set(RTC, now + delay + 100ms)`), `expireUndoIfDue`(KEY_UNDO·KEY_UNDO_AT·KEY_UNDO_DATE 초기화), `updateAll`·`updateOne`이 예약, `WidgetActionReceiver`가 `ACTION_UNDO_CHECK`를 받아 만료 처리 후 재그리기(데이터 변경 브로드캐스트 없음). `widget_status`에 `minHeight="48dp"`·`center_vertical`(48dp 터치 3곳).
- **진단 공유 템플릿·토큰 마스킹·예산 라벨(`UpdateHistory.java`·`MainActivity.java`, 순수 Java)**: `diagShareSubject(version)` = `PayCal v0.5.7 진단`(정제·24자 상한·빈 버전 `?`), `diagShareBody(version, report, filter, records)` = `PayCal v0.5.7 업데이트 진단 · 필터 선택: … · 최근 성공률` + 빈 줄 + 보고서(빈 보고서는 빈 문자열), `filterStateLine`, `safeShareVersion`, `shareFallbackMessage(true)` = `공유 앱이 없어 복사했습니다`. `maskTokens(raw)` — `GITHUB_TOKEN`(ghp_/gho_/ghu_/ghs_/ghr_/github_pat_)·`AUTH_HEADER`(Authorization/Proxy-Authorization/X-Api-Key/X-Auth-Token)·`BEARER`·`URL_USERINFO`·`QUERY_PARAM`(sensitiveParamName: token/secret/signature/credential/password/passwd/auth/apikey/api_key/*_key/*_sig/key/sig/pwd/sas/sid)만 `***`, 멱등, `cleanAndClip`에 적용. `timeoutBudgetLabel()` = `시간 초과 (UpdateCheck.TOTAL_MS / 1000초 예산)`, `reasonLabel(rawError)`(시간 초과 → 예산 라벨, 그 밖은 sanitizeError)이 `line`·`failureLabel`·카드·진단 lastLine에 적용.
- **감사 수정**: ① `UpdateProgress.megabytes` 1024×1024 → 십진 1,000,000 B(카드 `formatBytes`와 단위 일치) ② `downloadWithRetries` 예산 부족 시 마지막 오류 대신 `download timeout` ③ 위젯 5초 만료 자동 재그리기 ④ 오류 사유 토큰 마스킹 ⑤ `shouldClearUndo` 시계 역행 보호 ⑥ 워커 finally interrupt 플래그 초기화 ⑦ `(16초 예산)` 라벨.
- **검증**: `PayCalTest.v057Audit` — `retryLine` 경계, `isInterruptError`, `RetryListener` 실동작(일시 503 → (1,2)·800ms·2번째 성공), 재시도 대기 중 interrupt 취소(즉시 깸·`interrupted`·이전 APK 보존·`.part` 없음·같은 풀 다음 작업 플래그 clear), 본문 읽기 중 취소, 예산 부족 `download timeout`, `.part` 심볼릭 링크 victim 보존, `undoRefreshDelayMs`·`shouldClearUndo` 경계, 만료 모델(`canUndo=false`·tip 제거), 위젯 소스 계약·레이아웃 48dp 3곳·권한 2개, `maskTokens` 12종·멱등·적용 경로 4곳, `timeoutBudgetLabel`·`reasonLabel`·`line`·`detailTitle`, `diagShareSubject`·`diagShareBody`·`filterStateLine`·`shareFallbackMessage`, `UpdateProgress` 십진 MB, 360dp/1.15× 폭 예산, 문서·버전·README 6개 언어·용량 표기.

## 55. 실패 여러 건 인라인 안내·취소 중 상태 형식화·진행률 동결·교차 패치·심층 감사 (v0.5.8)

- **요구 출처**: v0.5.7 보고의 v0.5.8 후보 1(실패 여러 건 인라인 안내 — 각 실패 줄 아래 분류별 다음 행동 caption), 후보 2(취소 중 상태 형식화·진행률 동결·취소 소요 ms 진단), 교차 패치(PadFont v1.3.10 · PadCTS v1.3.13 · SmoothOS v0.5.2 — `UpdateHistory.maskTokens`의 `AUTH_HEADER` 최소 길이 `{1,}`, 빈 기록 렌더가 복원한 필터를 지우지 않기, `storeVerifiedApk`/`.part` 정리에서 무관한 `*.part` 보존·`Error` 뒤 `.part` 미잔존·pending prefs `try/catch (RuntimeException)`), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 실패 분류별 다음 행동은 `UpdateHistory.inlineAction`/`inlineCaption` 한 곳, 인라인 표시 조건은 `failureCount`/`showInlineActions` 한 곳, 취소 상태·결과 판정은 `UpdateProgress.cancelLine`/`cancelDoneLine`/`cancelTooLateLine`/`cancelOutcome`/`busyLineFor` 한 곳, 취소 시각·소요 ms는 `UpdateCenter.cancelDownload`→`recordCancelElapsed` 한 곳에 두었습니다. 새 화면 장식·그라데이션·불투명 알약 없이 기존 `Views.caption`·`op_text`·48dp 버튼·`choiceChip`만 썼고, 새 권한·새 외부 의존성 0개입니다.
- **실패 여러 건 인라인 안내(`UpdateHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `NEXT_OTHER` = `일시적인 오류일 수 있어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주세요.`(그 밖 — HTTP 5xx·TLS·응답 형식·사유 없음), `inlineAction(String)`·`inlineAction(Record)`·`inlineCaption(Record)`(`다음 행동: …`), `failureCount(List<Record>)`·`showInlineActions(List<Record>)`(실패 2건 이상). `detailMessage`는 `inlineAction(rec)`로 모든 실패에 `다음 행동` 절을 넣고, `detailA11y`도 모든 실패에 `탭하여 오류 사유와 다음 행동을 자세히 봅니다`를 씁니다. `nextAction`의 기존 의미(오프라인·HTTP 403·시간 초과만)는 호환 유지. `buildUpdateCard`는 `inlineActions`일 때 `if (!rec.ok)` 안에서 `Views.caption(card, inlineCaption(rec))`을 `op_text` 색·12dp 들여쓰기·줄바꿈 허용으로 붙입니다(360dp 1.15×에서 네 분류 모두 3줄 이내).
- **취소 중 상태 형식화·진행률 동결(`UpdateProgress.java`·`UpdateCenter.java`·`MainActivity.java`, 순수 Java + Android)**: `CANCEL_TEXT`/`cancelLine()` = `취소하는 중…`, `cancelDoneLine(ms)` = `업데이트 다운로드를 취소했습니다 (124ms)`(0·음수·1시간 초과는 괄호 없음), `cancelTooLateLine()` = `다운로드가 이미 끝나 취소하지 못했습니다 — 받은 업데이트는 [업데이트 설치]에서 설치할 수 있습니다`, `cancelOutcome(cancelRequested, ok, interrupted)` = `CANCEL_NONE`/`CANCEL_DONE`/`CANCEL_TOO_LATE`, `busyLineFor(canceling, done, total)`. `UpdateCenter`에 `downloadCanceling`·`cancelRequestedNanos`·`KEY_LAST_CANCEL_MS`·`recordCancelElapsed(app, startNanos, endNanos)`(`UpdateHistory.elapsedSince` → prefs guard)·`lastCancelMs(c)` 추가, `isDownloadCancelling()`이 `downloadCanceling`을 반환. `cancelDownload()`는 `cancelRequestedNanos = System.nanoTime()` 후 interrupt, 워커 `finally`는 `detail`이 `interrupted`일 때 `recordCancelElapsed` 후 `downloadCanceling=false`. `MainActivity`는 진행률 콜백·`onRetry`에서 `updateCancelRequested`이면 무시하고, `histCanceling = updateDownloading && (updateCancelRequested || UpdateCenter.isDownloadCancelling())`이면 busy 줄·버튼을 `취소하는 중…`·비활성 alpha 0.45·contentDescription `업데이트 다운로드 취소하는 중`으로 유지합니다. 재생성 adopt는 `updateCancelRequested = UpdateCenter.isDownloadCancelling()`으로 상태 복원, `cancelUpdateDownload`는 `requested=false`면 플래그를 되돌리고, `handleUpdateDownloadResult`는 `CANCEL_DONE`→`cancelDoneLine(lastCancelMs)`, `CANCEL_TOO_LATE`→설치 화면 미오픈, `interrupted`가 아닌 실패만 오류 안내입니다. `buildUpdateDiagnostics`가 `UpdateHistory.cancelElapsedText(lastCancelMs)`를 10인자 `diagnostics`에 넘겨 `다운로드 취소: 124ms` 줄을 `받아 둔 업데이트` 뒤·`설치 서명 키` 앞에 넣습니다.
- **교차 패치(`UpdateHistory.java`·`MainActivity.java`·`AppUpdater.java`)**: `AUTH_HEADER` 값 최소 길이 `{4,}` → `{1,}`(4자 미만 `X-Api-Key: ab`·`X-Auth-Token: z`도 `***`, `***` 멱등). 빈 기록 렌더가 `updateHistoryFilter`를 `FILTER_ALL`로 되돌리던 줄 제거 — 명시적 `[기록 지우기]`(`clearUpdateHistory`)만 되돌리고 저장·복원 유지. `storeVerifiedApk`/`cleanupStaleApks`는 `PayCal-` 접두사만 정리해 무관한 `other.part`(오래된 것 포함)·`other.apk`·`.apk.sha256` 보존, `Error`에도 `tmp.delete()`/`deletePart`, `clearCheckHistory`·`recordCancelElapsed`·pending prefs 쓰기 `try/catch (RuntimeException)`.
- **심층 감사 수정**: ① 4자 미만 헤더 토큰 노출 → `{1,}` ② 취소 뒤 진행률·재시도 콜백이 `취소하는 중…` 덮음 → 동결 ③ 취소를 눌렀으나 이미 끝난 경우 설치 화면 자동 오픈 → `CANCEL_TOO_LATE` ④ 재생성 시 취소 중 상태 상실 → `downloadCanceling` 복원 ⑤ 빈 기록 렌더가 필터 pref 삭제 → 제거 ⑥ 진행 스로틀 벽시계(`System.currentTimeMillis`) → 단조 시계(`nanoTime`) 두 루프 ⑦ `clearCheckHistory` prefs 가드 누락 → 보강 ⑧ 취소 중 TalkBack 설명·그 밖 실패 상세 다음 행동 누락 → 정리.
- **검증**: `PayCalTest.v058Audit` — `failureCount`/`showInlineActions`/`inlineAction`/`inlineCaption`/`detailMessage`/`detailA11y` 경계, 인라인 caption 360dp·1.15× 3줄 예산, `cancelLine`/`cancelDoneLine`/`cancelTooLateLine`/`cancelOutcome` 진리표/`busyLineFor`/`cancelElapsedText`/10인자 `diagnostics`, 짧은 `AUTH_HEADER` 마스킹·멱등성, `storeVerifiedApk` 무관 `other.part` 보존·`Error` 뒤 `.part` 부재, 진행 스로틀 nanoTime 소스 계약, 취소 동결·재생성·TalkBack·`clearCheckHistory` 가드 소스 계약, 문서·버전·6개 언어 README·용량 표기. 전체 합계는 완료 보고에 기록.

## 56. 도움말 ⓘ 아이콘·아코디언 헤더 전체 탭·진행률 스냅샷·다운로드 기록 3건·`Bearer ***` 정규화·심층 감사 (v0.5.9)

- **요구 출처**: 2026-12-29 실기기 UI 지시 2건(① 섹션·아코디언 헤더의 맨 글자 `?` → 둥근 `ⓘ` 정보 아이콘, 펼치기 전에도 설명 확인 · ② `> 버튼 하단을 눌리면 여기도 펼쳐져야지 왜 글쪽을 눌려야만 펼쳐지냐` — 화살표·헤더 전체 탭 시 펼치기), v0.5.8 보고의 v0.5.9 후보 1·2(`UpdateCenter` 불변 진행률 스냅샷으로 재생성 뒤 진행률·재시도 번호 이어 표시 — PadCTS v1.3.13 · PadFont v1.3.11 패리티, 최근 다운로드 결과 3건 구조화 기록·진단 포함), 교차 패치(PadCTS v1.3.14 · PadFont v1.3.11 — `Authorization: Bearer ghp_…` 이중 마스킹 `Bearer ******` → `Bearer ***` 정규화), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 아이콘은 `res/drawable/op_ic_info_outline.xml`·`op_ic_close.xml` 두 선형 벡터 한 곳, 도움말 토글은 `MainActivity.section()` 한 곳, 아코디언 헤더 탭은 `Views.disclosure` 한 곳, 진행률 스냅샷은 `UpdateCenter.DownloadProgress`·`UpdateProgress.progressLine` 한 곳, 다운로드 기록은 `DownloadHistory` 한 곳, 마스킹 정규형은 `UpdateHistory.AUTH_HEADER`/`BEARER` 한 곳에 두었습니다. 그라데이션·블러·불투명 알약 없이 기존 `op_*` 단색 토큰·48dp 터치·`Views.caption`·`Views.button`만 썼고, 새 권한·새 외부 의존성 0개입니다.
- **UI 지시 ① — ⓘ 정보 아이콘(`MainActivity.java`·`res/drawable/op_ic_info_outline.xml`·`op_ic_close.xml`, Android)**: `section()`의 `TextView help` + `help.setText("?")`를 `ImageView help` + `R.drawable.op_ic_info_outline`(24dp 뷰포트, 1.6dp 원형 링 + 둥근 세로줄 + 점, 투명 채움, 단색)으로 교체. `setPadding(12,12,12,12)`·`dp(UiTokens.MIN_TOUCH_DP)` 48dp 터치 상자, `op_text_secondary` 틴트·ripple·`setClickable/focusable(true)`, 열면 `op_ic_close`(×)·`op_text` 틴트·`setSelected(true)`, `contentDescription`/`tooltipText` `제목 + " 도움말 보기"` ↔ `" 도움말 접기"` 유지.
- **UI 지시 ② — 헤더 전체 행 탭(`Views.java`·`MainActivity.java`, Android)**: `Views.disclosure`의 헤더 `row`에 `setClickable(true)`·`setFocusable(true)`·`minimumHeight 48dp`. 셰브런은 `setClickable(false)`·`setFocusable(false)`·`IMPORTANT_FOR_ACCESSIBILITY_NO`이고 48dp `FrameLayout arrowBox` 안 24dp 아이콘을 `Gravity.CENTER`로 두어 화살표와 그 아래를 눌러도 행이 클릭을 받습니다. 제목·빈 공간·화살표·하단 어디든 같은 토글이고 `ⓘ` 도움말 버튼만 자기 클릭을 유지. `settingsGroupRow`·`calendarMonthTitleButton`·`buildMonthBand` 셰브런에도 비클릭·비포커스·TalkBack 제외를 추가했습니다.
- **진행률·재시도 스냅샷(`UpdateCenter.java`·`UpdateProgress.java`·`MainActivity.java`, 순수 Java + Android)**: `UpdateCenter.DownloadProgress(done,total,retry,retryMax)` 불변 클래스와 `volatile downloadProgress`, `resetDownloadProgress()`(downloadAndVerify 시작), `noteDownloadProgress(done,total)`(worker progress 래퍼), `noteDownloadRetry(retry,total)`(worker retry 리스너), `downloadProgressText()`, `DownloadCallback.onDownloadProgress(bytesRead,totalBytes)` 기본 메서드 + `deliverProgress()`로 현재 adopt된 화면에 메인 스레드 배달. `UpdateProgress.progressLine(canceling, retry, totalRetries, done, total)` = 취소 중 `취소하는 중…` / 재시도 중 `다시 시도 r/total · 업데이트 내려받는 중… …` / 기본 `업데이트 내려받는 중… …` / 전체 크기 모름 시 받은 용량만, `DOWNLOADING_TEXT` = `업데이트 내려받는 중…`. `MainActivity`의 adopt 복원·진행 콜백·`onRetry`·`onDownloadProgress`가 모두 이 스냅샷을 읽습니다.
- **다운로드 결과 3건(`DownloadHistory.java`·`UpdateCenter.java`·`UpdateHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `DownloadHistory.Record(result,atMs,file,detail)` · 결과 코드 `ok`·`canceled`·`space`·`sha`·`failed` · `resultCode(ok, reasonKey, detail)`(인터럽트→canceled, `update_sha_failed`→sha, ENOSPC→space, 그 밖→failed) · `parse`/`append`(최신 3건 JSON, `MAX_RAW_CHARS` 4096, `at` JSON 정수(Long)만·0 초과 `MAX_TIME_MS` 이하만, 모르는 코드·타입 불일치 거부) · `line`(`성공 · 시각 · 파일`, `취소 · 시각`, `실패 · 시각 · 사유`) · `cleanFile` 80자·`cleanDetail` 원문 2,048자→200자, 모두 `UpdateHistory.sanitizeError`/`sanitizeDetail`(토큰 마스킹 포함). `UpdateCenter.KEY_DOWNLOAD_HISTORY`·`downloadHistory(c)`·`clearDownloadHistory(c)`(RuntimeException 가드)·`recordDownloadOutcome(app, ok, file, reasonKey, detail)`(워커가 deliver 직전 한 번 기록, executor 거절 catch에서도 기록). `UpdateHistory.diagnostics(…, cancelElapsed, downloadLines)` 11인자 — `다운로드 기록 (최근 N건):` 제목과 `• ` 줄을 `다운로드 취소` 뒤·`설치 서명 키` 앞에 넣음(10인자와 동일 출력 호환, MAX_REPORT_CHARS 유지). `buildUpdateCard`는 `다운로드 기록 (최근 N건)` caption + 줄 + `[다운로드 기록 지우기]`, `buildUpdateDiagnostics`는 `dlLines`를 11번째로 넘김.
- **교차 패치·실제 버그(`UpdateHistory.java`)**: `AUTH_HEADER` = `(?:(bearer|token|basic)\s+)?(?:[A-Za-z0-9._~+/=-]+\*{3,}|[A-Za-z0-9._~+/=-]{1,}|\*{3,})`, `BEARER` = `(bearer)\s+(?:[class]{8,}\*{3,}|[class]{8,}|[class]+\*{3,}|\*{3,})`. `Authorization: Bearer ghp_…`가 `Bearer ******`로 이중 마스킹되던 버그와 `Bearer ghp_***`/`Bearer ******` 비정규형을 정규형 `Bearer ***`로 모으고 멱등성을 유지합니다.
- **검증**: `PayCalTest.v059Audit` — ⓘ/× drawable 내용·48dp·`help.setText("?")` 부재·TalkBack, `Views.disclosure` 행 클릭/셰브런 비클릭/48dp 상자/단일 리스너·`settingsGroupRow` 셰브런 계약, `progressLine` 경계·`DownloadProgress` 불변/`volatile`/`deliverProgress` 소스 계약, `DownloadHistory` append 4→3·round-trip·line·resultCode·손상/타입/NaN·토큰 마스킹·상한·비우기 가드, 11인자 `diagnostics` 위치·상한·10인자 호환, `maskTokens` 이중 마스킹 수정·멱등성·기존 계약, 360dp·600dp 1.15× 폭 예산, 문서·버전·6개 언어 README·용량 표기. 기존 3,396 유지 + 22개 = **3,418/3,418 PASS**.

## 57. 도움말 열림 상태 기억·다운로드 기록 상세 다이얼로그·단색 가로 진행 막대·늦은 취소/워커 경합 감사 (v0.6.0)

- **요구 출처**: v0.5.9 보고의 v0.6.0 후보 1(ⓘ 도움말 열림 상태 기억 + `help.*` 허용 목록 정리), 후보 2(다운로드 기록 실패·취소 줄 탭 상세 다이얼로그 — 시각·결과·파일·정제된 사유 전문·분류별 다음 행동·`[다시 받기]` — SmoothOS v0.5.4 패리티), 후보 3(`UpdateProgress.barState` 결정적 0~100 단색 가로 진행 막대 — 총량 미정 시 indeterminate·취소/완료/실패 숨김), 교차 패치(SmoothOS v0.5.4 · PadCTS v1.3.14 · PadFont v1.3.12 — 늦은 취소 시 설치 화면 미오픈(`CANCEL_TOO_LATE`)·오래된 워커 `finally` 경합(`downloadWorker == Thread.currentThread()`)), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 도움말 pref 허용 목록은 `AccordionPrefs` 한 곳, 도움말 복원·저장은 `MainActivity.section()` 한 곳, 다운로드 기록 상세 문구는 `DownloadHistory` 한 곳, 막대 상태는 `UpdateProgress.barState` 한 곳에 두었습니다. 그라데이션·블러·불필요한 장식 없이 기존 `op_*` 단색 토큰·`Views.SliderTrack`·48dp 터치·`Views.historyTap`·`showGlassDialog`만 썼고, 새 권한·새 외부 의존성 0개입니다.
- **도움말 상태 기억(`AccordionPrefs.java`·`MainActivity.java`, 순수 Java + Android)**: `HELP_KEYS` 25개 = `section(page, "<오버라인>", ...)` 25곳을 `normalizeKey`(영숫자만 소문자, 나머지 묶음은 밑줄 하나)로 다듬은 키. `helpPref(key)`·`isKnownHelpKey`·`isKnownHelpPref`, `staleKeys`는 `help.*` 중 허용 목록 밖·Boolean 아닌 값만 고아로 정리(허용 Boolean 보존). `section()`은 `AccordionPrefs.bool(Views.prefSnapshot(helpPrefs), helpPref, false)`로 초기 상태를 복원해 `detail` 표시·`op_ic_close`/`op_ic_info_outline`·`op_text`/`op_text_secondary` 틴트·`setSelected`·contentDescription/tooltip을 맞추고 클릭 시 `putBoolean(helpPref, show)`.
- **다운로드 기록 상세 다이얼로그(`DownloadHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `tappable(rec)`(실패·취소만) · `resultDetail(rec)` · `nextAction(rec)`(NEXT_CANCELED·NEXT_SPACE·NEXT_SHA·NEXT_OFFLINE·NEXT_HTTP_403·NEXT_TIMEOUT·NEXT_OTHER — 모두 `[다시 받기]` 안내) · `detailTitle(rec)` · `detailMessage(rec, timeText)`(시각·결과·파일·`사유` 전문·`다음 행동`, 취소의 `interrupted`는 `사용자가 [다운로드 취소]로 중단했습니다`) · `reasonText(rec)` · `detailA11y(rec, timeText)`. `buildUpdateCard`는 실패·취소 줄만 `Views.historyTap(dlRow, DownloadHistory.detailA11y(...), () -> showDownloadDetail(dlDetailRec))`로 48dp·리플·TalkBack 탭을 붙이고, `showDownloadDetail`은 `showGlassDialog(제목, 본문, "다시 받기", "닫기", this::retryUpdateDownload, null, false)`. `retryUpdateDownload()`는 `updateBusy || updateChecking` 가드 뒤 최신 릴리스를 확인해 새 버전이 있으면 `startUpdateDownload(release)`.
- **가로 진행 막대(`UpdateProgress.java`·`UpdateCenter.java`·`MainActivity.java`, 순수 Java + Android)**: `BAR_INDETERMINATE = -1`·`BAR_HIDDEN = -2`, `barState(active, canceling, done, total)`(비활성·취소 → HIDDEN, `total<=0` → INDETERMINATE, 그 밖 `percent` 0~100). `UpdateCenter.downloadProgressBarState(active)`. `MainActivity`의 `updateBarView`·`addUpdateProgressBar`(`progressBarStyleHorizontal` + `Views.SliderTrack` 8dp·단색·`IMPORTANT_FOR_ACCESSIBILITY_NO`)·`applyUpdateProgressBarState`(HIDDEN→GONE·INDETERMINATE→setIndeterminate(true)·결정적 → setIndeterminate(false)+setProgress)·`refreshUpdateProgressBar()`(진행·재시도·`onDownloadProgress` 콜백 3곳).
- **교차 패치·실제 버그(`MainActivity.java`·`UpdateCenter.java`)**: ① `cancelUpdateDownload`의 `requested=false`(이미 검증 끝·결과 배달 대기)에서 취소 요청을 되돌리지 않고 유지해 `CANCEL_TOO_LATE`(설치 화면 미오픈)로 처리 — 예전에는 곧바로 설치 화면이 열렸습니다. ② `downloadThread` → `downloadWorker`, worker `finally`는 `downloadWorker == self`일 때만 참조를 해제하고 취소 플래그는 `deliver()`의 `DOWNLOAD.take()` 직후 지워 오래된 워커의 `finally`가 새 다운로드의 상태를 지우거나 재생성된 화면이 늦은 취소 상태를 잃지 않게 했습니다.
- **검증**: `PayCalTest.v060Audit` — `HELP_KEYS` 25개 대조·`normalizeKey`·`helpPref`·`isKnownHelpPref`·`staleKeys` 보존/고아/손상·`section()` 소스 계약, `DownloadHistory` `tappable`/`resultDetail`/`nextAction`/`detailTitle`/`detailMessage`/`reasonText`/`detailA11y`, `MainActivity` 기록 줄 탭·`showDownloadDetail`·`retryUpdateDownload` 계약, `barState` 경계·`downloadProgressBarState`·막대 UI 계약, 늦은 취소·워커 `finally` 경합 계약, 360dp·600dp 1.15× 폭 예산, 문서·버전·6개 언어 README·용량 표기.

## 58. 다운로드 통계 한 줄·실패 상세 복사·SHA 앞부분 요약·대기 APK 파일 지우기·도움말 모두 접기·CANCEL_LOCK/DOWNLOAD_HISTORY_LOCK·심층 감사 (v0.6.1)

- **요구 출처**: v0.6.0 보고의 v0.6.1 후보 1(다운로드 기록 상세에 대기 APK 정보 + `[파일 지우기]`), 후보 3(설정 탭 `[도움말 모두 접기]`/초기화 — `help.*` 25개 허용 목록·고아 정리와 함께), 교차 패치(PadCTS v1.3.16 — 다운로드 성공률·평균 소요 ms `statsLine`·진단 블록, 실패 상세 `[복사]`/롱프레스 복사, `CANCEL_LOCK`·`DOWNLOAD_HISTORY_LOCK`·단일 `finishedAt`; SmoothOS v0.5.5 — `SHA 기대 01234567… · 실제 fedcba98…` 앞부분 요약, 오래된 워커 `finally` 경합 점검), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 기록 통계·요약 문구는 `DownloadHistory` 한 곳(순수 Java), 진단 줄은 `UpdateHistory.diagnostics` 12인자 오버로드, 다이얼로그 중립 버튼은 `showGlassDialog` 9인자 오버로드 한 곳, 취소·기록 잠금은 `UpdateCenter`의 `CANCEL_LOCK`·`DOWNLOAD_HISTORY_LOCK` 두 곳, SHA 불일치 두 해시는 `AppUpdater.Sha256MismatchException` 한 곳. 기존 11인자 `diagnostics`·3인자 `historyTap`·7인자 `showGlassDialog`·4인자 `DownloadHistory.Record`·5인자 `append` 호환 유지.
- **다운로드 기록 상세 대기 APK + `[파일 지우기]`(`DownloadHistory.java`·`UpdateCenter.java`·`MainActivity.java`, 순수 Java + Android)**: `DownloadHistory.pendingSummary`(이름·십진 용량·`shortSha` 요약, 토큰 정제), `detailMessage` 5인자 오버로드(대기 APK 블록 + `소요 시간 · N ms`), `detailOpenable(rec, hasPendingApk)`(실패·취소 또는 대기 APK가 있는 성공), `rowA11y`. `UpdateCenter.pendingSizeBytes`·`deletePendingApk`(다운로드 중 거짓, 심볼릭 링크만 삭제, 진짜 디렉터리 보존, pending prefs 제거 + `cleanupStaleApks`). `MainActivity.buildUpdateCard`가 `pendingApkNow`를 한 번만 읽고, `showDownloadDetail(rec, pendingName)`이 실패·취소 `[복사]·[닫기]·[다시 받기]`, 대기 APK 성공 `[복사]·[닫기]·[파일 지우기]` 3버튼 열을 띄웁니다.
- **도움말 모두 접기(`AccordionPrefs.java`·`MainActivity.java`, 순수 Java + Android)**: `openHelpKeys(all)`·`countOpenHelp(all)`·`helpResetKeys(all)`(모든 `help.*` 키 + `staleKeys`의 고아·손상 `open.*`, 허용 `open.<키>`·`lang` 보존). `buildSettingsPage` 헤더 아래 caption + 버튼(열린 도움말 없으면 비활성·alpha 0.45·TalkBack), `collapseAllHelp()`(RuntimeException 가드·토스트·`render()`).
- **다운로드 통계 한 줄·진단 블록(`DownloadHistory.java`·`UpdateHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `Record.elapsedMs`(0~1시간 밖 0)·`statsLine(records)` = `최근 3건 중 성공 1건 (33%) · 평균 447 ms`(성공은 `ok`만, 평균은 소요 시간이 있는 기록만, 없으면 성공률 문장만), `UpdateHistory.diagnostics` 12인자 오버로드의 `다운로드 통계:` 줄(다운로드 기록 블록 뒤·설치 서명 키 앞), `buildUpdateCard` caption·`buildUpdateDiagnostics` `dlStats`.
- **실패 상세 복사·SHA 앞부분 요약(`Views.java`·`MainActivity.java`·`AppUpdater.java`·`UpdateCenter.java`·`DownloadHistory.java`, 순수 Java + Android)**: `Views.historyTap(..., onLongClick)` 오버로드(`setLongClickable`·`true`), `showGlassDialog` 9인자 오버로드(`extraLabel`/`onExtra` — 3버튼이면 버튼 열), `copyDownloadDetail`. `AppUpdater.Sha256MismatchException`·`fileSha256Hex`·`DownloadResult.shaExpected/shaActual`·`downloadVerified` 하위 예외, `UpdateCenter` 캡처(불일치 예외 + API digest vs `.sha256` 불일치). `DownloadHistory.cleanSha`(hex 소문자 16자)·`shaPrefix`(앞 8자+…)·`shaSummaryLine`·`shaLine`, JSON `ms`·`shaWant`·`shaGot` 저장·파싱(`toJson` 한 곳).
- **`CANCEL_LOCK`·`DOWNLOAD_HISTORY_LOCK`·단일 `finishedAt`·심층 감사(`UpdateCenter.java`·`AppUpdater.java`)**: ① 시작 직후 플래그 초기화가 취소 요청을 지우던 경합 → `begin()`+초기화+`cancelDownload()` `CANCEL_LOCK` ② `[다운로드 기록 지우기]`와 append 경합 → `DOWNLOAD_HISTORY_LOCK`(2곳) ③ SHA-256 불일치가 기대/실제 해시를 잃던 문제 → `.part` 삭제 전 `fileSha256Hex`로 계산한 `Sha256MismatchException` ④ 완료 시각을 두 번 읽던 여지 → `elapsedSince(nanoTime)` + 한 번의 `finishedAt`. `deliver()`의 `complete()`·`take()`+플래그 해제, 큐 거절 reset도 `CANCEL_LOCK` 안. `finally`는 `downloadWorker == self`일 때만 참조 해제(v0.6.0 유지).
- **검증**: `PayCalTest.v061Audit` — `pendingSummary`·`detailMessage`(대기 APK·소요 시간·SHA 줄)·`detailOpenable`·`rowA11y`, `AccordionPrefs.openHelpKeys`/`countOpenHelp`/`helpResetKeys` 경계·보존, `statsLine`(혼합 33%·447 ms, 100%, 0%, 소요 없음, null, 3건 상한), `diagnostics` 12인자 줄 위치·11인자 호환, `cleanSha`/`shaPrefix`/`shaSummaryLine`/append·parse 왕복, 로컬 HTTP 서버 실동작(`Sha256MismatchException` 기대/실제·`.part`/dest 없음·올바른 SHA 성공), `UpdateCenter` `CANCEL_LOCK`·`DOWNLOAD_HISTORY_LOCK`·`finishedAt`·`deletePendingApk` 소스 계약, `Views.historyTap`·`showGlassDialog` 9인자·`MainActivity` 상세/설정 소스 계약, 360dp·600dp 1.15× 폭 예산, 문서·버전·6개 언어 README. 3,357 유지 + 21개 = **3,378/3,378 PASS**.

## 59. 대기 APK 블록 [파일 지우기]·평균 속도 남은 시간(ETA)·chunked KB/MB·TalkBack 버킷·digest-disagree 라벨·wholeElapsed·심층 감사 (v0.6.2)

- **요구 출처**: v0.6.1 보고의 v0.6.2 후보 2(받아 둔 업데이트 카드에 [파일 지우기] 버튼 — 대기 APK 블록에서 바로 정리, 지운 뒤 설치 요약·SHA-256 접이식 상태 정리), 후보 1(평균 속도 기반 남은 시간 문구 `남은 시간 약 N초` — 단조 시계·360dp 1줄 예산·재시도/크기 모름 중 생략), 교차 패치(SmoothOS v0.5.6 · PadCTS v1.3.17 · PadGuard v0.3.8 — `digest-disagree` vs `sha256 mismatch` 별도 라벨, `Content-Length` 없는 chunked 다운로드 십진 `MB`/`KB` 수신 크기 + TalkBack 버킷 전달 점검, `DownloadHistory.wholeElapsed` 정수 리터럴 검증(`1e3` 거부)과 빈 시각 줄 차단, `op_ic_info_outline.xml` 원형 `ⓘ`/`×`·아코디언 헤더 48dp 터치 유지, 실제 GitHub 302 `Location`(~947자) 통과 라이브 검증 유지), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 진행 문구·ETA·버킷·크기는 `UpdateProgress` 한 곳(순수 Java), 진행 스냅샷·기준 시계·해시 읽기는 `UpdateCenter` 한 곳, 다운로드 기록 라벨·요약은 `DownloadHistory` 한 곳, 화면은 `MainActivity`의 기존 `Views.button`·`Views.caption`·라이브 리전만 썼습니다. 그라데이션·블러·불투명 알약 없이 기존 `op_*` 단색 토큰·48dp 터치를 유지했고, 새 권한·새 외부 의존성 0개입니다. 기존 5인자 `progressLine`·4인자 `pendingSha`·`DownloadHistory.Record`/`append`/`parse` 호환 유지.
- **대기 APK 블록 [파일 지우기] (`MainActivity.java`·`UpdateCenter.java`, Android + 순수 Java)**: `buildUpdateCard`가 `받아 둔 업데이트: …` caption 아래 `Views.button(Views.actions(card), "파일 지우기", this::deletePendingApkFromCard)`(TalkBack `받아 둔 업데이트 파일 <이름> 지우기`, `updateDownloading || updateChecking`이면 비활성·alpha 0.45)를 둡니다. `deletePendingApkFromCard`는 다운로드 중 가드 → `UpdateCenter.deletePendingApk(this)` → `clearPendingShaPrefs()` → `updateNotice = null` → 토스트 → `render()`. `clearPendingShaPrefs`가 ui prefs `update_sha_open`·`update_sha_apk`를 RuntimeException 가드 안에서 제거하고, `deletePendingApkFromDetail`도 같은 정리를 거칩니다. `UpdateCenter.verifiedPendingSha(c)`는 이미 검증된 대기 APK의 저장 SHA(64-hex)만 읽어 카드·상세가 10 MB 파일을 다시 해시하지 않게 하고(`pendingSha`는 `pendingApk` 뒤 이 메서드로 위임).
- **평균 속도 남은 시간(`UpdateProgress.java`·`UpdateCenter.java`, 순수 Java + Android)**: `ETA_MIN_ELAPSED_MS=1_000L`·`ETA_MAX_SECONDS=3_600L`, `etaSeconds(done,total,elapsedMs)` = 평균 속도 `done/elapsedMs` 기반 올림 초(전체 크기 모름·받은 양 0·완료·경과 1초 미만·1시간 초과→-1, `double` 비율 NaN/무한대/오버플로 거부), `etaText` = `남은 시간 약 N초`, `progressLine(canceling,retry,totalRetries,done,total,elapsedMs)` 6인자 오버로드가 5인자 결과 뒤에 ` · 남은 시간 약 N초`를 붙이고 취소·재시도·크기 모름·경과 부족은 생략. `UpdateCenter.downloadStartedNanos`(volatile long)를 `resetDownloadProgress()`와 `noteDownloadProgress(done<=0)`에서 `System.nanoTime()`으로 다시 잡아 재시도 대기 시간을 섞지 않으며, `downloadProgressText()`가 `UpdateHistory.elapsedSince(downloadStartedNanos, System.nanoTime())`를 넘깁니다.
- **교차 패치 — digest-disagree vs SHA-256 mismatch (`UpdateCenter.java`·`DownloadHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `reconcileSha`가 null이고 API `digest`와 `.sha256` 자산이 둘 다 있으며 다르면 `reasonKey="update_digest_failed"`, `detail="digest-disagree"`, 두 발행 값을 기록, 그 밖은 `update_sha_failed`/`no usable SHA-256`. `DownloadHistory.isDigestDisagree(detail)`(소문자 `digest-disagree`·`api digest mismatch`), `resultCode`가 두 reasonKey·digest를 `RESULT_SHA`로, `shaApiSummaryLine` = `API 다이제스트 01234567… · 체크섬 fedcba98…`, `shaLine`이 사유에 따라 `shaApiSummaryLine`/`shaSummaryLine` 분기, `resultDetail`·`detailTitle` = `… API 다이제스트 불일치`, `reasonText`·`line` = `API 다이제스트 불일치`, `NEXT_DIGEST`, `MainActivity.handleUpdateDownloadResult` 안내 `업데이트 중단 — API 다이제스트와 체크섬 파일이 서로 달라 설치하지 않았습니다`.
- **교차 패치 — chunked 십진 KB/MB + TalkBack 버킷 (`UpdateProgress.java`·`UpdateCenter.java`·`MainActivity.java`, 순수 Java + Android)**: `UpdateProgress.size(bytes)` = `0 B`·`999 B`·`621 KB`(반올림, 999,500 B 이상은 `1.0 MB`)·`1.0 MB` 이상 십진 MB(소수 첫째 자리)·1 GB 이상 `AppUpdater.formatBytes`, 음수 `""`. `progressLine`의 크기 모름 분기는 `업데이트 내려받는 중… ` + `size(done)` + ` 수신 · 전체 크기 확인 중`(0바이트 시작은 `DOWNLOADING_TEXT`, 0% 없음). `announceBucket(done,total)` = 전체 크기 알면 10%마다 0..10·모르면 1 MB마다 0..64(`d*100` 오버플로 실수 비율 방지·범위 클램프), `UpdateCenter.downloadAnnounceBucket()`. `MainActivity`는 `updateAnnounceBucket` 필드(render 시작 `-1`), 다운로드 busy 줄에 `ACCESSIBILITY_LIVE_REGION_POLITE`·초기 `contentDescription`·현재 버킷, `refreshUpdateProgressBar()`가 버킷이 바뀔 때만 `contentDescription` 갱신, `onRetry`는 `updateAnnounceBucket = -1`로 한 번 강제 낭독, `addBusyRow`의 작은 ProgressBar는 `IMPORTANT_FOR_ACCESSIBILITY_NO`.
- **교차 패치 — wholeElapsed·빈 시각 줄 (`DownloadHistory.java`, 순수 Java)**: `wholeElapsed(Object)`는 `Long`/`Integer`/`Short`/`Byte`만 `UpdateHistory.cleanElapsed`로 0~1시간, `Double`(`1e3`·`1.9`)·문자열·불리언·null은 0. `parse`가 `wholeElapsed(m.get("ms"))`를 씁니다. `line`은 `cleanLine(timeText)`가 비면 빈 문자열(빈 시각 줄 차단), `detailA11y`·`rowA11y`도 빈 줄을 반환하지 않습니다.
- **유지 확인**: `op_ic_info_outline.xml` 원형 `ⓘ`(선형·투명 채움·`<gradient` 없음)와 `op_ic_close.xml` ×, `Views.disclosure` 헤더 행 48dp·전체 클릭(셰브런 비클릭·비포커스·TalkBack 제외), `AppUpdater` 302 `Location` 정책(`release-assets.githubusercontent.com`), 실제 GitHub 302 `Location`(서명 쿼리 ~947자) 라이브 검증.
- **심층 감사 수정**: ① digest 불일치가 파일 SHA 불일치와 같은 라벨·기술 토큰으로 보임 → 별도 라벨·`NEXT_DIGEST` ② 카드 한 번 그리기에 10 MB 대기 APK를 최대 3번 해시 → `verifiedPendingSha` 재사용으로 1회 ③ chunked 작은 수신량이 `0.0 MB`로 보임 → 십진 B/KB/MB ④ TalkBack 진행 안내 누락 → polite 라이브 리전 + 버킷 ⑤ 빈 시각 줄 생성 → 줄 숨김 ⑥ `ms` 정수 리터럴 검증 계약 분산 → `wholeElapsed` 한 곳.
- **검증**: `PayCalTest.v062Audit` — 대기 APK 블록 버튼·삭제·prefs 정리·`verifiedPendingSha` 소스 계약, `etaSeconds`/`etaText`/6인자 `progressLine` 경계, 360dp·1.15× 폭 예산(ETA 한 줄·진행 줄 2줄), `downloadStartedNanos`·`elapsedSince` 소스 계약, `size`·chunked 진행 줄·`announceBucket` 경계, TalkBack 라이브 리전·버킷·스피너 계약, `shaApiSummaryLine`·`shaLine`·`isDigestDisagree`·`resultCode`·`NEXT_DIGEST`·상세/줄 라벨, `wholeElapsed`와 `parse`(`1e3`/`1.9`/`1e300`→0), 빈 시각 줄 차단, 로컬 chunked HTTP 서버 실동작(진행 이벤트 total -1·`621 B 수신 · 전체 크기 확인 중`·APK 저장·`.part` 없음), `op_ic_info_outline`·`Views.disclosure`·302 호스트 유지, 문서·버전·6개 언어 README·용량 표기. 3,378 유지 + 18개 = **3,396/3,396 PASS**.


## 60. `.sha256` 자산 손상 원인 세분화·기록 3건 압축·다운로드 필터 칩·[기록 요약]·`[파일 지우기]` 확인 창·서명 키 요약·SHA-256 캐시·NOFOLLOW 강화·심층 감사 (v0.6.3)

- **요구 출처**: v0.6.2 보고의 v0.6.3 후보 1(확인·다운로드 기록 통합 요약 다이얼로그 — 최근 성공률·평균 ms·최신 실패 분류 + [복사]·[공유]), 후보 2(다운로드 기록 실패 분류별 필터·건수 배지), 후보 3(대기 APK 서명 지문 요약을 성공 기록 상세에도), 교차 패치(SmoothOS v0.5.7 — `.sha256` 자산 자체 손상 원인 `len65`·`name`·`two`·`empty`·`format`과 `체크섬 파일 손상` 라벨; PadGuard v0.3.9 — 기록 3건 이상 압축 `확인 N건(성공률 P%) · 다운로드 N건(성공률 P%)`·`open.update_records`; PadFont v1.3.15 — `[파일 지우기]` 확인 창 파일명·십진 크기·SHA-256 앞부분; SmoothOS v0.5.7 — 대기 APK SHA-256 캐시·NOFOLLOW 가드), `reference-skills/README.md` 5종 체크리스트(ponytail·security-audit-skill·impeccable·taste-skill·ECC).
- **원칙(ponytail·security-audit-skill·impeccable·taste-skill·ECC)**: 체크섬 자산 파싱·원인은 `AppUpdater.parseSha256Asset` 한 곳, 손상 라벨·요약은 `DownloadHistory` 한 곳, 압축 요약·요약 다이얼로그 본문은 `UpdateHistory` 한 곳, SHA 캐시는 `AppUpdater.ShaMatchCache` 한 곳에 두었습니다. 그라데이션·블러·불투명 알약 없이 기존 `op_*` 단색 토큰·`Views.caption`·`choiceChip`·`Views.button`·`showGlassDialog`·48dp 터치만 썼고, 새 권한·새 외부 의존성 0개입니다. 기존 `parseSha256Text`·`pendingSummary` 5인자 `detailMessage`·`DownloadHistory.Record`/`append`/`parse`·`AccordionPrefs` 허용 목록 호환 유지.
- **`.sha256` 자산 손상 세분화 (`AppUpdater.java`·`UpdateCenter.java`·`DownloadHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `parseSha256Asset(text)`가 `ShaAsset { digest, cause }`를 돌려주고 원인은 고정 순서 `len65`(65자 이상 hex 덩어리) → `name`(파일 이름·줄 안 다른 위치의 해시) → `two`(서로 다른 유효 해시 두 개) → `empty`(빈 파일·공백뿐) → `format`(그 밖의 형식 오류). 상수 `SHA_ASSET_TOKEN`·`ASSET_LEN65`·`ASSET_NAME`·`ASSET_TWO`·`ASSET_EMPTY`·`ASSET_FORMAT`. `UpdateCenter.downloadAndVerify`는 `reconcileSha`가 null이고 API 다이제스트가 없으며 `.sha256`을 받았는데 손상이면 `reasonKey="update_sha_asset_failed"`·`detail="sha-asset:<원인>"`을 기록합니다. `DownloadHistory.shaAssetCause`·`isShaAssetCorrupt`·`shaAssetCauseLabel`(`65자 해시`·`파일 이름 안 해시`·`서로 다른 해시 2개`·`빈 파일`·`형식 오류`)·`shaAssetSummaryLine` = `체크섬 파일 손상 · 원인: 65자 해시`, `resultCode`가 `update_sha_asset_failed`·`sha-asset:*`를 `sha`로, 줄 라벨 `체크섬 파일 손상`, 결과 `실패 · 체크섬 파일 손상`, 제목 `다운로드 실패 상세 · 체크섬 파일 손상`, 사유 `체크섬 파일 손상`, `NEXT_SHA_ASSET`, `failureShortLabel`·`failureLabel`·`newestFailureLabel`을 둡니다. `MainActivity.handleUpdateDownloadResult`는 `업데이트 중단 — 체크섬 파일(.sha256) 내용이 손상돼 설치하지 않았습니다`로 안내합니다.
- **기록 3건 이상 압축 (`UpdateHistory.java`·`AccordionPrefs.java`·`MainActivity.java`, 순수 Java + Android)**: `MIN_COMPRESS_RECORDS=3`, `RECORDS_PREF_KEY="update_records"`, `recordsCompressible(checks, downloads)`(둘 다 3건 이상), `recordsSummary` = `확인 5건(성공률 60%) · 다운로드 3건(성공률 33%)`, `recordsToggleLabel` = `기록 펼치기`/`기록 접기`, `recordsToggleA11y` = `기록 요약, 확인 N건 · 다운로드 N건, …`. `AccordionPrefs.KEYS`에 `update_records` 추가. `buildUpdateCard`는 압축 상태에서 두 기록 블록·필터 칩을 접고 요약 caption과 `[기록 펼치기]` 버튼(`open.update_records`)만 두며, 펼치면 아래에 `[기록 접기]`를 둡니다. `[기록 지우기]`·`[진단 복사]`·`[진단 공유]`·마지막 확인 실패의 다음 행동 안내는 압축 상태에서도 유지합니다.
- **다운로드 필터 칩·[기록 요약] (`DownloadHistory.java`·`UpdateHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `FILTER_ALL`·`FILTER_OK`·`FILTER_FAIL`, `filterCount`·`filterKeyAt`·`normalizeFilter`·`filterLabel`·`filter`(성공 = `ok`, 실패 = 취소 포함 그 밖, 최신순 3건 상한)·`countFilter`·`chipLabel`(`전체 3`·`성공 1`·`실패 2`)·`chipDesc`·`validCount`. `MainActivity`가 다운로드 기록에도 전체/성공/실패 필터 칩·건수 배지를 그리고 `downloadHistoryFilter`를 저장·복원하며 `clearDownloadHistory`가 `DownloadHistory.FILTER_ALL`로 되돌립니다. `UpdateHistory.summaryDialogBody(checks, downloads)` = `확인 기록 · 최근 3건 중 성공 2건 (67%)` / `최신 확인 실패 · …` / 빈 줄 / `다운로드 기록 · 최근 3건 중 성공 1건 (33%) · 평균 447 ms` / `최신 다운로드 실패 · …`, `SUMMARY_DIALOG_TITLE`·`SUMMARY_SHARE_SUBJECT`·`checkFailureSummary`. `[기록 요약]` 버튼 → `showUpdateSummaryDialog`(`showGlassDialog` [복사]·[공유]·[확인]).
- **`[파일 지우기]` 확인 창·서명 키 요약 (`DownloadHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `DELETE_CONFIRM_TITLE="대기 파일 지우기"`, `deleteConfirmBody(name, size, sha)` = `받아 둔 업데이트 파일을 지울까요?` + `파일 · …` + `크기 · 10.00 MB` + `SHA-256 · 036d5a483b37…`. `deletePendingApkFromCard`·`confirmDeletePendingApkFromDetail`이 확인 창을 먼저 띄우고 `[지우기]`에서 `performDeletePendingApk`·`deletePendingApkFromDetail`이 실행됩니다. `signerLine(fingerprint, signerState)` = `대기 APK 서명 키 · ace365e5…a06470 · 서명 일치`, `detailMessage` 7인자 오버로드가 대기 APK 블록 뒤에 서명 줄을 붙이고 카드 롱프레스 복사·`showDownloadDetail`이 같은 본문을 씁니다.
- **SHA-256 캐시·NOFOLLOW 강화 (`AppUpdater.java`·`UpdateCenter.java`·`UpdateProvider.java`, 순수 Java + Android)**: `ShaMatchCache`(경로·크기·수정 시각·기대 해시 키, `hits`·`misses`·`clear`·`cacheKey`, 링크·잘못된 해시는 해시 없이 거짓)를 `UpdateCenter.pendingShaCache`가 `pendingApk`에서 쓰고 다운로드 성공·PENDING_CLEAR·`deletePendingApk`에서 비웁니다. `fileSha256Hex`·`fileMatchesSha256`이 `isRegularNoFollow`를 열기 전·후 확인하고, `pendingSizeBytes`·`pendingMeta`·`signerState`·`pendingSignerFingerprint`·`UpdateProvider.resolveApk`도 링크·특수 파일을 거부합니다.
- **심층 감사 수정**: ① 보관한 옛 근무지의 급여일이 다음 급여일 D-day로 보이던 문제 → `PaydayCountdown.nearest`가 `archived` 근무지를 건너뜀 ② 다운로드 기록을 지운 뒤 이전 필터가 남아 새 기록을 가리던 문제 → `clearDownloadHistory`가 필터를 `전체`로 되돌림 ③ 대기 파일 메타·서명 확인 경로가 심볼릭 링크를 따라가던 문제 → `isRegularNoFollow` 가드 ④ 대기 APK SHA-256을 카드 그리기마다 다시 해시하던 비용 → `ShaMatchCache` ⑤ `.sha256` 자산 손상이 'SHA 없음'·파일 불일치와 구분되지 않던 문제 → `sha-asset:<원인>`·`체크섬 파일 손상` 라벨.
- **검증**: `PayCalTest.v063Audit` — `parseSha256Asset` 원인 5종·우선순위·경계, `parseSha256Text` 호환, `shaAssetCause`·`shaAssetCauseLabel`·`shaAssetSummaryLine`·`resultCode`·줄/결과/제목/사유/다음 행동/상세 원인 줄, `UpdateCenter`·`MainActivity` 안내 분기, `recordsCompressible`·`recordsSummary`·토글·`AccordionPrefs` `open.update_records`, `buildUpdateCard` 압축 계약·폭 예산, 다운로드 필터 칩 `filter`·`countFilter`·`chipLabel`·`chipDesc`·`validCount`·`newestFailureLabel`·`failureLabel`, `summaryDialogBody`·`checkFailureSummary`, `deleteConfirmBody`·확인 창 소스 계약, `signerLine`·7인자 `detailMessage`, `ShaMatchCache` 실동작(캐시 적중·파일 변경 재계산·clear·심링크 거부), `fileSha256Hex` 심링크 거부, 소스 계약 NOFOLLOW, `PaydayCountdown.nearest` archived 건너뛰기, `clearDownloadHistory` 필터 리셋, 360dp·600dp 1.15× 폭 예산, 문서·버전·6개 언어 README·용량 표기.


## 61. 다운로드 기록 실패 분류 필터 칩·대기 APK 서명 키 캐시·[기록 요약] 지우기 바로가기·성공률 추세·보관 근무지 선택 감사 (v0.6.4)

- **요구 출처**: v0.6.3 보고의 v0.6.4 후보 1(다운로드 기록 실패 분류별 필터 칩 — HTTP 403·시간 초과·체크섬·저장 공간 부족별 건수 배지), 후보 2(대기 APK 서명 키 `pendingSignerFingerprint`·`signerState` 파일 키 캐시), 후보 3(기록 요약 다이얼로그에 확인·다운로드 기록 지우기 바로가기와 최근 10건 성공률 추세 — 현재 기록 한도 3건 내 추세로 구현), `reference-skills/README.md` 5종 체크리스트.
- **원칙**: 필터 분류·건수·추세는 `DownloadHistory` 한 곳, 확인 추세·요약 본문은 `UpdateHistory` 한 곳, 서명 캐시는 `AppUpdater.SignerCache`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`showGlassDialog`만 썼습니다. 그라데이션·블러·불투명 알약 없이 기존 `op_*` 단색 토큰·48dp 터치를 유지했고, 새 권한·새 외부 의존성 0개입니다. 기존 `filterCount()==3`(전체/성공/실패 줄)·`normalizeFilter`·`summaryDialogBody` 1건 기록 문구·`showGlassDialog` 7/9인자·`pendingSignerFingerprint`/`signerState` 시그니처 호환 유지.
- **실패 분류 필터 칩 (`DownloadHistory.java`·`MainActivity.java`, 순수 Java + Android)**: `FILTER_HTTP_403="403"`·`FILTER_TIMEOUT="timeout"`·`FILTER_CHECKSUM="checksum"`·`FILTER_SPACE="space"`, 라벨 `HTTP 403`·`시간 초과`·`체크섬`·`저장 공간`, `categoryFilterCount()`(4)·`categoryFilterKeyAt(i)`·`isCategoryFilter`·`failureCategory(rec)`(체크섬=`RESULT_SHA`, 저장 공간=`RESULT_SPACE`, 그 밖의 실패는 `UpdateHistory.failureKind`로 HTTP 403·시간 초과)·`failureCount(records)`·`hasFailure(records)`. `normalizeFilter`·`filterLabel`·`filter`가 분류 키를 처리하고 `buildUpdateCard`가 `hasFailure`일 때만 두 줄(두 칩씩, 360dp 안쪽 296dp 예산)로 칩을 그립니다.
- **서명 키 캐시 (`AppUpdater.java`·`UpdateCenter.java`, 순수 Java + Android)**: `SignerCache { Entry(fingerprint,state), get, put, clear, cacheKey, hits, misses }`(경로·크기·수정 시각 키, 링크·비정상 파일 제외), `UpdateCenter.pendingSignerCache`·`pendingSignerInfo(c,fileName)`(지문 `readArchiveSignerFingerprint` + 일치 상태 `compareSignerState`), `signerState`·`pendingSignerFingerprint`가 캐시 사용, 새 대기 APK 저장·`PENDING_CLEAR`·손상 SHA 삭제·`deletePendingApk`에서 `pendingShaCache`와 함께 clear.
- **요약 다이얼로그 바로가기·성공률 추세 (`MainActivity.java`·`UpdateHistory.java`·`DownloadHistory.java`, 순수 Java + Android)**: `showGlassDialog(String[] extraLabels, Runnable[] extraActions)` 오버로드(기존 7·9인자 위임), `showUpdateSummaryDialog`가 [복사]·조건부 [확인 기록 지우기]·[다운로드 기록 지우기]를 버튼 열에 둡니다. `DownloadHistory.trendLine(records)` = `성공률 추세 · 이전 N건 P% → 최신 1건 Q% (상승/하락/유지)`, `UpdateHistory.checkTrendLine(checks)` = `확인 성공률 추세 · …`, `summaryDialogBody`가 두 줄을 넣습니다.
- **심층 감사 수정**: ① `MainActivity.openLeaveEditor` 보관 근무지가 앞이면 `data.workplaces.get(idx)`로 엉뚱한/보관 근무지 선택 → `leaveWorkplaces.get(idx)`/`get(j)` ② `showDayDialog` 새 휴가·휴무 기본 근무지가 보관된 활성 근무지일 수 있음 → `containsWorkplace(workplaces, wid[0])` ③ `buildTimerStrip` 대체 근무지 `data.workplaces.get(0)` → `firstOpenWorkplaceId()` ④ `showScanConfirmDialog` 기본 반영 대상 첫 근무지(보관 가능) → 활성 근무지 우선 ⑤ `HomeCalendar.undo` `addedShiftId` 경합 검사에 `specialWork` 누락 → 비교 추가 ⑥ `UpdateCenter.launchInstall` `f.isFile()` 링크 추적 → `isSymlink || !isRegularNoFollow` 거절. 경계값(야간+휴게·1일 8시간·주 52시간·주휴 15/40시간·재직 365일·3/12 반올림·세율 구간)·pref 타입 안전(`getAll`+`SafePrefs` 전수 확인)·위젯 되돌리기 경합·6개 언어 레이아웃 재점검.
- **검증**: `PayCalTest.v064Audit` — 분류 키·라벨·`failureCategory`·`failureCount`·`hasFailure`·`filter`·`chipLabel`/`chipDesc`, `SignerCache` 실동작(첫 miss·put 뒤 hit·파일 변경 miss·빈 지문·clear·심링크 거부·null 안전), `UpdateCenter` 배선·clear 4곳, `checkTrendLine`·`trendLine` 상승/하락/유지/1건/null, `summaryDialogBody` 추세 줄 위치, `MainActivity` 칩·요약 바로가기·`showGlassDialog` 배열 버튼 계약, 360dp·600dp 1.15× 폭 예산, 보관 근무지 선택 감사 소스 계약, `HomeCalendar.undo` 특근 경합 실동작, `launchInstall` NOFOLLOW, 야간+휴게·52시간·15시간·8시간·퇴직금 경계, 문서·버전·6개 언어 README·용량 표기. 3,418 유지 + 20개 = **3,438/3,438 PASS**.

## 62. 기록 한도 최근 10건·성공률 추세 10건 기준·기록 지우기 확인 창·[진단 공유] 머리말 실패 분류·HTTP 5xx/그 밖의 실패 칩·`effectiveFilter`·CHECK_HISTORY_LOCK 감사 (v0.6.5)

- **요구 출처**: v0.6.4 보고의 v0.6.5 후보 1(다운로드·확인 기록 한도 10건 + 성공률 추세 10건 기준), 후보 2([기록 요약] 지우기 바로가기에 확인 창), 후보 3(분류별 실패 건수와 성공률 추세를 [진단 공유] 머리말에 요약), PadCTS v1.3.20·PadFont v1.3.17 패리티(HTTP 5xx·그 밖의 실패 분류, `effectiveFilter`).
- **원칙**: 한도·상한·추세·분류·건수·확인 문구는 `DownloadHistory`·`UpdateHistory`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`showGlassDialog`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다. `filterCount()==3`(전체/성공/실패)·`diagShareBody` 4인자·`showGlassDialog` 7/9인자·`clearUpdateHistory`/`clearDownloadHistory` 계약 호환 유지.
- **기록 한도 10건·저장 상한 (`UpdateHistory.java`·`DownloadHistory.java`)**: `MAX_RECORDS` 3 → 10, `MAX_RAW_CHARS` 4,096 → 16,384(최악 크기 10건: 확인 ≈11 KB·다운로드 ≈6.6 KB), `UpdateHistory.MAX_REPORT_CHARS` 2,000 → 4,096(10줄 보고서 비절단). `UpdateHistory.append`에 `DownloadHistory.append`와 같은 drop-oldest 가드. 기존 3건 JSON 호환. `statsLine`·`trendLine`·`summaryLine`·`checkTrendLine`·`historySummary`·`summaryDialogBody`가 최근 10건 기준(`성공률 추세 · 이전 9건 100% → 최신 1건 0% (하락)`).
- **기록 지우기 확인 창 (`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `CLEAR_CONFIRM_TITLE`·`clearConfirmBody(count)`(건수 표시, 0건 이하면 `""`), `confirmClearUpdateHistory`·`confirmClearDownloadHistory`가 `showGlassDialog(제목, 본문, "지우기", "취소", clear*, null, false)`를 엽니다. [기록 요약] 바로가기와 카드 버튼 모두 경유.
- **[진단 공유] 머리말 (`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `categoryCountsLine(records)` = `HTTP 403 1 · HTTP 5xx 1 · 시간 초과 1 · 체크섬 1 · 저장 공간 1 · 그 밖의 실패 1`(실패 없으면 `실패 없음`), `diagShareDownloadLine(downloads)` = `다운로드 실패 분류: … · 성공률 추세 · 이전 N건 P% → 최신 1건 Q% (상승/하락/유지)`, `diagShareBody(version, report, filter, records, downloads)` 5인자 오버로드가 머리말 둘째 줄로 붙입니다. `shareUpdateDiagnostics`가 `UpdateCenter.downloadHistory(this)`를 넘깁니다.
- **HTTP 5xx·그 밖의 실패·`effectiveFilter` (`DownloadHistory.java`·`MainActivity.java`)**: `FILTER_HTTP_5XX="5xx"`·`FILTER_OTHER="other"`, 라벨 `HTTP 5xx`·`그 밖의 실패`, 분류 키 순서 `403, 5xx, timeout, checksum, space, other`(`categoryFilterCount()` 6). `failureCategory`: 체크섬·저장 공간 → HTTP 403 → 시간 초과 → HTTP 500~599 → `5xx` → 나머지 실패 `other`(모든 실패가 정확히 한 칩, 합계 = `failureCount`). `visibleCategoryFilters(records, selected)`: 실패가 있을 때만 1건 이상 분류를 두 칩씩(0건 분류 숨김·고른 분류 유지). `effectiveFilter(saved, records)`: 전체·성공·실패 기본 칩(성공 0건 포함)과 기록 0건 복원 필터 유지, 사라진 실패 분류만 `전체`로 복귀. `buildUpdateCard`가 `effectiveFilter`를 `dlFilter`로 쓰고 사라진 분류면 `downloadHistoryFilter`를 `전체`로 되돌립니다.
- **심층 감사 수정**: ① `UpdateCenter.CHECK_HISTORY_LOCK` — 진행 중 확인 워커의 기록 append(읽기-수정-쓰기, 실패·성공·예외 실패 3곳)와 `clearCheckHistory`가 잠금 없이 경합해 [기록 지우기] 직후 지운 기록이 새 기록과 함께 되살아날 수 있던 문제(`DOWNLOAD_HISTORY_LOCK` 패리티) ② `UpdateHistory.append` — 10건 최악 크기 JSON이 기존 `MAX_RAW_CHARS` 4,096을 넘으면 `parse()`가 전체를 거부하던 문제 → 상한 16,384 + drop-oldest 가드. 급여·야간·연장·주휴·퇴직금 경계, 분류 합계, pref 타입 안전(`getAll`+`SafePrefs`), 6개 언어 360dp·1.15× 폭 예산(두 자리 배지 분류 칩 세 줄 ≤ 296dp) 재점검.
- **검증**: `PayCalTest.v065Audit` — 한도·상한 상수, 기존 3건 JSON 호환, append 12→10 상한, 10건 기준 추세·통계·요약 본문, 최악 크기 10건(> 4,096·≤ 16,384·10건 왕복), 확인 창 문구·배선, `categoryCountsLine`·`diagShareDownloadLine`·`diagShareBody` 5인자(2줄 머리말·4인자 동등·다운로드만 있을 때), 6분류 합계 = `failureCount`·`HTTP 5xx 1`/`그 밖의 실패 1`, `effectiveFilter` 9경계, `visibleCategoryFilters`, `MainActivity` 배선, `CHECK_HISTORY_LOCK` 4곳, 폭 예산, 문서·버전·6개 언어 README. 3,438 유지 + 22개 = **3,460/3,460 PASS**.

## 63. HTTP 5xx 전용 라벨·확인 기록 실패 분류 칩·지운 기록 1회 되돌리기·최근 4초 창 남은 시간(`EtaWindow`)·대기 APK 메타 캐시(`PendingMetaCache`)·요약 다이얼로그 스크롤 상한·10건 창 정합 감사 (v0.6.6)

- **요구 출처**: v0.6.5 릴리스 노트의 v0.6.6 후보 1(HTTP 5xx 전용 라벨·다음 행동), 후보 2(확인 기록 실패 분류 건수·필터 칩 확장), 후보 3(지운 기록 1회 되돌리기), PadFont v1.3.18·PadCTS v1.3.21 패리티(최근 4초 창 `EtaWindow`, 대기 APK 메타 캐시 `PendingMetaCache` + 서명 캐시와 아카이브 1회 읽기 공유, 요약 다이얼로그 본문 스크롤 상한, `visibleFilters` 정합, 10건 창 통계·요약 정합).
- **원칙**: 분류·건수·문구·되돌리기 안내는 `UpdateHistory`·`DownloadHistory`·`UpdateProgress`·`AppUpdater`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`showGlassDialog`·`FormDialogBox`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다. 기존 `filterCount()==3`(전체/성공/실패)·`progressLine` 6인자·`diagShareBody` 4/5인자·`showGlassDialog` 7/9/11인자·`UpdateCenter.PendingMeta`/`pendingMeta` 시그니처 호환 유지.
- **HTTP 5xx 라벨·다음 행동 (`UpdateHistory.java`·`DownloadHistory.java`)**: `UpdateHistory.isHttp5xx(rawError)`(`httpStatus` 500~599), `NEXT_HTTP_5XX`(확인용 `[업데이트 확인]`, 다운로드용 `[다시 받기]`), `failureLabel`→`HTTP 5xx`, `nextAction`·`inlineAction`→`NEXT_HTTP_5XX`, `DownloadHistory.resultDetail`→`실패 · HTTP 5xx`, `detailTitle`→`다운로드 실패 상세 · HTTP 5xx`. `myhttp 500`(단어 경계 밖)·`HTTP 403 / timed out`은 기존 분류 유지.
- **확인 기록 실패 분류 칩 (`UpdateHistory.java`·`MainActivity.java`)**: `FILTER_HTTP_403`·`FILTER_HTTP_5XX`·`FILTER_TIMEOUT`·`FILTER_OFFLINE`·`FILTER_OTHER`, `categoryFilterCount()` 5·`categoryFilterKeyAt`·`isCategoryFilter`·`failureCategory(String/Record)`·`categoryLabel`·`categoryCountsLine(records)`·`diagShareCheckLine(records)`·`visibleCategoryFilters(records, selected)`·`effectiveFilter(saved, records)`. `normalizeFilter`·`filterLabel`·`filter`가 분류 키를 처리. `diagShareBody` 머리말 첫 줄 아래 `확인 실패 분류: …` 줄, `summaryDialogBody`에 `확인 실패 분류 · …`·`다운로드 실패 분류 · …`(실패가 있을 때만). `buildUpdateCard`가 확인 기록에도 `effectiveFilter`와 두 칩씩 분류 칩을 그립니다.
- **지운 기록 1회 되돌리기 (`UpdateCenter.java`·`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `lastClearedCheckRaw`/`lastClearedDownloadRaw`(메모리 보관), `undoClearCheckHistory`/`undoClearDownloadHistory`(그사이 새 기록이 있으면 덮어쓰지 않음), `clearedCheckHistoryCount`/`clearedDownloadHistoryCount`, `CLEAR_UNDO_TITLE`·`clearUndoBody(count)`·`undoDoneToast(count)`, `clearUpdateHistory`/`clearDownloadHistory`가 지운 직후 `[되돌리기]`/`[닫기]` 확인 창을 엽니다.
- **최근 4초 창 남은 시간 (`UpdateProgress.java`·`UpdateCenter.java`)**: `ETA_WINDOW_MS=4_000L`, `ETA_WINDOW_MAX_SAMPLES=32`, `EtaWindow`(`reset`·`add`·`size`·`etaSeconds(total[, nowElapsedMs])`·`etaText(total[, nowElapsedMs])`), `progressLine(…, EtaWindow, nowElapsedMs)` 7인자. `UpdateCenter.downloadEtaWindow`를 `resetDownloadProgress`·받은 양 0 재시작·`noteDownloadRetry`에서 비우고 `noteDownloadProgress`가 표본을 넣습니다(`elapsed`=시도 경과 ms).
- **대기 APK 메타 캐시 (`AppUpdater.java`·`UpdateCenter.java`)**: `AppUpdater.PendingMeta`, `AppUpdater.PendingMetaCache`(`get`/`put`/`clear`/`hits`/`misses`, `SignerCache.cacheKey`), `UpdateCenter.pendingMetaCache`·`readPendingArchive`·`PendingArchive`·`archiveSignerInfo` — `pendingSignerInfo`와 `pendingMeta`가 `getPackageArchiveInfo(GET_SIGNING_CERTIFICATES)` 한 번을 공유합니다. `pendingSignerCache.clear()`와 함께 6곳에서 비웁니다.
- **요약 다이얼로그 스크롤 상한·10건 창 정합 (`MainActivity.java`·`DownloadHistory.java`·`UpdateHistory.java`)**: `FormDialogBox.onMeasure`가 스크롤 영역의 `topMargin+bottomMargin`을 chrome에 합산. `DownloadHistory.visibleCategoryFilters`는 1건 이상 분류만(0건 고아 칩 없음). `UpdateHistory.filter`·`countFilter`·`failureCount`·`newestFailure`가 최근 `MAX_RECORDS`(10)건만 봅니다.
- **심층 감사 수정**: ① 카드 1회 그리기에 `getPackageArchiveInfo` 3회 → 1회 + `PendingMetaCache` ② `noteDownloadRetry`가 ETA 창/시계를 비우지 않던 문제 ③ `visibleCategoryFilters` 0건 선택 칩 ④ `UpdateHistory.filter`/`failureCount`/`newestFailure` 10건 창 밖 ⑤ `FormDialogBox` chrome 여백 누락.
- **검증**: `PayCalTest.v066Audit`·`v066Auth` — 5xx 라벨·다음 행동·경계(`HTTP 500/503/599`·`HTTP 500 / timed out`·`myhttp 500`), 확인 분류 5키·라벨·합계 = 실패 수·`categoryCountsLine`·`diagShareCheckLine`·`diagShareBody` 3줄 머리말·`summaryDialogBody` 분류 줄, `effectiveFilter`·`visibleCategoryFilters`(고아 칩 없음), 10건 창 `filter`/`failureCount`/`newestFailure`(12건 목록), `clearUndoBody`/`undoDoneToast`, `UpdateCenter` 되돌리기·캐시 배선 소스 계약, `EtaWindow` 실동작(4초 창·1초 최소 구간·멈춤 `nowElapsedMs`·완료/0바이트/1시간 초과 생략·최대 32표본), `PendingMetaCache` 실동작(hit/miss·mtime 무효화·링크 거부), `FormDialogBox` chrome 여백, 폭 예산, 문서·버전·6개 언어 README. 3,460 유지 + 33개 = **3,493/3,493 PASS**.

## 64. 다운로드 실패 줄 `HTTP 5xx` 라벨 통일·최근 실패만 `[다시 받기]`·확인 실패 분류별 다음 행동·`[기록 요약]` 필터 상태 줄·설치 직전 호환성 검사(`InstallArchiveCache`·`InstallCheck`)·다운로드 5건 접힘·심층 감사 (v0.6.7)

- **요구 출처**: v0.6.6 릴리스 노트의 v0.6.7 후보 3(다운로드 실패 줄 라벨 통일·최근 실패만 `[다시 받기]` — NextStop v0.1.38 패리티), 후보 2(확인 기록 실패 분류별 다음 행동 정리·요약 다이얼로그 분류 건수에서 카드 필터 바로가기), PadFont v1.3.19·PadCTS v1.3.22 패리티(설치 직전 호환성 검사 `InstallArchiveCache`·`InstallCheck`, 다운로드 기록 5건 기본 접힘·`[자세히 보기]`, `[기록 요약]` 필터 상태 줄), SmoothOS v0.6.1 감사 유형(회전·테마 재구성 시 동적 행·칩 캐시 키 초기화 점검).
- **원칙**: 문구·분류·접힘 규칙·호환성 판정은 `UpdateHistory`·`DownloadHistory`·`AppUpdater`·`InstallCheck`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`showGlassDialog`·`FormDialogBox`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다. `summaryDialogBody` 2인자·`showGlassDialog` 7/9/11인자·`UpdateCenter.PendingMeta`/`pendingMeta`·`pendingSignerInfo` 시그니처 호환 유지.
- **다운로드 실패 줄 라벨·최근 실패만 재시도 (`DownloadHistory.java`·`MainActivity.java`)**: `failureShortLabel(detail)`이 `UpdateHistory.isHttp5xx(detail)`면 `HTTP 5xx`를 돌려줘 `line()`의 실패 줄이 `실패 · 시각 · HTTP 5xx`로 통일됩니다(`HTTP 404`·`myhttp 500`·digest·sha-asset 라벨 유지). `isFailure(rec)`(저장 공간·SHA·그 밖의 실패), `newestFailure(records)`(최근 10건 창, 성공·취소·모르는 결과 건너뜀), `isNewestFailure(rec, records)`(결과·시각·소요 ms·파일·사유·SHA 앞부분 전부 비교). `showDownloadDetail`이 실패 기록에 `isNewestFailure`일 때만 `[복사]·[닫기]·[다시 받기]` 3버튼 열을 열고 지난 실패는 `[복사]·[닫기]` 읽기 전용으로 둡니다(취소 기록은 그대로 `[다시 받기]`).
- **확인 실패 분류별 다음 행동·요약 필터 상태·바로가기 (`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `UpdateHistory.categoryNextAction(category)`(403→`NEXT_HTTP_403`·5xx→`NEXT_HTTP_5XX`·timeout→`NEXT_TIMEOUT`·offline→`NEXT_OFFLINE`·other→`NEXT_OTHER`). `buildUpdateCard`가 분류 필터면 `categoryNextAction(histFilter)`, 아니면 `inlineAction(newestFailure)`로 callout을 만들고 fallback도 `inlineAction(err)`. `UpdateHistory.summaryDialogBody(checks, downloads, checkFilter, downloadFilter)` 4인자에 `필터 선택: …` 줄(`filterStateLine`·`DownloadHistory.filterStateLine`), `filterShortcutLabel`(`확인 · HTTP 5xx 1` / `다운로드 · HTTP 5xx 1`). `showUpdateSummaryDialog`가 `effectiveFilter`를 넘기고 1건 이상 있는 실패 분류의 바로가기 버튼을 최대 2개(버튼 합계 6개 제한, `SUMMARY_MAX_FILTER_SHORTCUTS = 2`) 붙여 누르면 필터를 켜고 `open.update_records`로 기록 영역을 펼쳐 다시 그립니다.
- **설치 직전 호환성 검사 (`AppUpdater.java`·`InstallCheck.java`·`UpdateCenter.java`·`MainActivity.java`)**: `AppUpdater.InstallArchive`(패키지명·서명 이력 지문·버전 코드), `AppUpdater.InstallArchiveCache`(`SignerCache.cacheKey` 키, `matches`/`value`/`store`/`clear`, `hits`/`misses`, 링크·특수 파일·0바이트·null 거부). `UpdateCenter.pendingInstallCache`·`PendingArchive.install`·`readPendingArchive`가 한 번의 `getPackageArchiveInfo(GET_SIGNING_CERTIFICATES)`로 `InstallArchive(packageName, InstallCheck.normalizeFingerprints(apk), code)`를 만들어 세 캐시를 함께 채우고, `pendingInstallArchive(c, fileName)`이 캐시 적중이면 다시 읽지 않습니다. `installedSignerFingerprints(c)`. 세 캐시는 7곳에서 함께 비웁니다. `InstallCheck`(순수 Java) — `normalizeFingerprints`·`sameSigners`·`signersCoverInstalled`(v3 키 회전 계보)·`isDowngrade`·`check`·`messageText`·`statusText`·`titleText`. `MainActivity.installCompatibility`·`showInstallBlockedDialog`·`launchPendingInstall` 배선, `[그래도 설치 시도]` 강제 경로 유지.
- **다운로드 기록 5건 접힘 (`DownloadHistory.java`·`MainActivity.java`·`AccordionPrefs.java`)**: `COLLAPSED_VISIBLE_RECORDS = 5`, `MIN_COLLAPSE_RECORDS = 6`, `PREF_KEY = "update_dl_history"`(`open.update_dl_history`), `collapsible`·`visibleRecords`·`toggleLabel`·`toggleA11y`. `buildUpdateCard`가 `DownloadHistory.collapsible(shownDl)`·`dlExpanded`·`visibleRecords(shownDl, dlExpanded)` 반복·`[자세히 보기]/[접기]` 토글(pref 저장·render·TalkBack)·비접힘 pref 정리.
- **심층 감사 수정**: ① `shareUpdateDiagnostics`가 `normalizeFilter` 대신 `effectiveFilter(updateHistoryFilter, shareHist)` ② `DownloadHistory.validCount`·`statsLine`·`newestFailureLabel`과 `UpdateHistory.recordsSummary`가 모르는 결과 코드를 건너뜀(filter·failureCount와 같은 범위) ③ `DialogLayout.boxCapPx` + `FormDialogBox.onMeasure` — 버튼 6개 이상 세로 열에서 고정 영역 + 최소 스크롤이 85% 예산을 넘으면 하단 버튼이 잘리던 문제(NextStop v0.1.39 패리티) ④ `UpdateHistory.filterStateLine` 유효 기록 수 10건 창 정합 ⑤ 회전·테마 재구성 점검 — PayCal은 `render()`가 페이지를 매번 새로 그려 렌더 서명 캐시가 없고 `render()` 시작에서 진행 뷰·낭독 버킷을 초기화, 접힘 상태는 ui prefs로 기억.
- **검증**: `PayCalTest.v067Audit` — 5xx 줄 라벨·`failureShortLabel` 경계, `newestFailure`·`isNewestFailure`·`isFailure`(취소·성공·모르는 결과 건너뜀·같은 ms 다른 SHA), `showDownloadDetail` 배선, `categoryNextAction` 5분류·배선, `summaryDialogBody` 4인자·`filterStateLine`·`filterShortcutLabel`·바로가기 배선·버튼 폭 예산, `InstallArchiveCache` 실동작(hit/miss·mtime·null·링크), `InstallCheck` 규칙·문구, `UpdateCenter` 아카이브 1회 읽기·3캐시 clear 7곳·`getPackageArchiveInfo` 2곳, 설치 배선, 다운로드 접힘 상수·동작·배선, 감사 수정 4건 실동작·소스 계약, 회전/테마 캐시 점검, 문서·버전·6개 언어 README. 3,493 유지 + 21개 = **3,514/3,514 PASS**.

## 65. 확인·다운로드 기록 필터 pref 저장·정리·확인 기록 5건 접힘·400자 실패 분류(`classifyText`/`classifySource`)·TLS(`보안 연결 실패`) 상세 제목·다운로드 접힘 pref 정리 감사 (v0.6.8)

- **요구 출처**: v0.6.7 릴리스 노트의 v0.6.8 후보 2(확인 기록 필터 pref 저장·정리), PadCTS v1.3.23·PadFont v1.3.19·PadGuard v0.3.12·PadRemote v0.1.39 패리티(필터 pref 시작 시 1회 정리·이전 `migrateStoredFilter`), PadFont v1.3.20·PadGuard v0.3.13·PadCTS v1.3.23 패리티(400자 상세 기준 실패 분류 `classifyText`/`classifySource`, HTTP 5xx·TLS 상세 제목·다음 행동 통일), SmoothOS v0.6.2 패리티(확인 기록 6건 이상 기본 5건 접힘·`[자세히 보기]`·`toggleA11y`).
- **원칙**: 필터 키 판정·분류·접힘 규칙·문구는 `UpdateHistory`·`DownloadHistory`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`showGlassDialog`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다. `summaryDialogBody` 2/4인자·`diagShareBody` 4/5인자·`showGlassDialog` 7/9/11인자·`UpdateCenter` 공개 시그니처 호환 유지.
- **필터 pref (`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `UpdateHistory.PREF_FILTER="update_history_filter"`·`MAX_FILTER_CHARS=16`·`isValidFilter`(기본 3키+분류 5키 정확 일치, 공백·대문자·미지·17자 거부)·`sanitizeStoredFilter`·`migrateStoredFilter(Object)`(정확 키 유지, `" 5xx "`→`5xx` 1회 이전, 비문자열·미지·긴 값은 `""`), `normalizeFilter` 길이 상한. `DownloadHistory.PREF_FILTER="download_history_filter"`·`MAX_FILTER_CHARS=16`·9키(`all·ok·fail·403·5xx·timeout·checksum·space·other`)에 같은 규칙. `MainActivity.KEY_UPDATE_HISTORY_FILTER/KEY_DOWNLOAD_HISTORY_FILTER`(= `PREF_FILTER`)·`cleanUpdateFilterPrefs()`(`onCreate`에서 `cleanOrphanAccordionPrefs()` 다음 1회, remove/putString)·`state == null`이면 `SafePrefs.getString`+`normalizeFilter`로 복원·`saveHistoryFilter(prefKey, filter)`(칩 선택·`effectiveFilter` 복귀·`[기록 요약]` 바로가기)·`clearUpdateHistory`/`clearDownloadHistory`가 필터 `all` 저장 + `open.update_history`/`open.update_dl_history` 제거.
- **400자 분류 (`UpdateHistory.java`)**: `MAX_CLASSIFY_CHARS=400`·`classifyText(rawError)`(정제+토큰 마스킹 400자, 카드 라벨 `sanitizeError` 120자 유지)·`classifySource(Record)`(저장 상세 우선, 빈 상세는 error, 성공·null `""`). `failureKind`·`httpStatus`·`inlineAction(String)`이 `classifyText`를 보고, `failureCategory(Record)`·`nextAction(Record)`·`inlineAction(Record)`·`detailTitle(Record)`·`checkFailureSummary(Record)`이 `classifySource`를 씁니다.
- **TLS (`UpdateHistory.java`·`DownloadHistory.java`)**: `UpdateHistory.KIND_TLS=4`(ssl·handshake·certificate·trust anchor, 시간 초과 검사 뒤)·`NEXT_TLS`("보안 연결(TLS)을 확인하지 못했어요. Wi-Fi나 모바일 네트워크를 바꿔 다시 확인해 주세요.")·`failureLabel` → `보안 연결 실패`·`detailTitle` 5xx는 `확인 실패 상세 · HTTP 5xx`·TLS는 `확인 실패 상세 · 보안 연결 실패`. `DownloadHistory.NEXT_TLS`(`… [다시 받기]를 눌러 주세요.`)·`detailTitle` 5xx `다운로드 실패 상세 · HTTP 5xx`·TLS `다운로드 실패 상세 · 보안 연결 실패`·`resultDetail` `실패 · 보안 연결 실패`·`failureShortLabel`/`failureLabel` `보안 연결 실패`.
- **확인 기록 5건 접힘 (`UpdateHistory.java`·`MainActivity.java`)**: `COLLAPSED_VISIBLE_RECORDS=5`·`MIN_COLLAPSE_RECORDS=6`·`collapsible`(6건 이상)·`visibleRecords`(접힘 5·펼침 최대 10)·`toggleA11y`(`확인 기록 10건 자세히 보기`/`확인 기록 10건 접기`). `buildUpdateCard`가 `histCollapsible`·비접힘 `open.update_history` 제거·`histExpanded = histCollapsible && pref`·`visibleRecords(shownHistory, histExpanded)`·토글 TalkBack `toggleA11y`.
- **심층 감사 수정**: ① 다운로드 기록을 비운 뒤에도 `open.update_dl_history` 펼침 pref가 남던 문제(`clearDownloadHistory`에서 제거 + `buildUpdateCard`의 `dlOpenKeyOuter` 빈 기록 정리) ② 120자 카드 라벨만 보고 분류하던 문제(`classifyText`·`classifySource`) ③ TLS 실패가 `그 밖의 실패`로 떨어지던 문제(`KIND_TLS`·`보안 연결 실패`·`NEXT_TLS`) ④ 필터 저장 경로 누락 점검(칩·`effectiveFilter` 복귀·요약 바로가기·`[기록 비우기]`).
- **검증**: `PayCalTest.v068Audit` — 필터 pref 도우미(8키/9키·`migrateStoredFilter` 경계·`normalizeFilter` 길이), `MainActivity` pref 배선·선택 저장 4곳·`[기록 비우기]` 필터 `all`+접힘 pref 제거, 400자 분류 실동작(150자+`HTTP 503`·140자+`timed out`·130자+TLS·append→parse→filter 왕복)·`classifySource`/`classifyText` 경계, TLS 분류·다음 행동·제목(확인·다운로드), 확인 기록 5건 접힘 상수·동작·배선, `[기록 요약]`·되돌리기·필터 유지, 문서·버전·6개 언어 README. 3,514 유지 + 17개 = **3,531/3,531 PASS**.

## 66. TLS 전용 분류 칩·건수 분리·확인 실패 그 밖의 실패 전용 다음 행동(`NEXT_OTHER`)·`[되돌리기]` 확인 창 재생성 유지·모르는 다운로드 결과 코드 집계 일관성(`countsLine`)·심층 감사 (v0.6.9)

- **요구 출처**: v0.6.8 릴리스 노트의 v0.6.9 후보 3(TLS 전용 분류 칩·건수 분리 검토), PadGuard v0.3.14·PadRemote v0.1.40 패리티(확인 실패 `그 밖의 실패` 전용 다음 행동 `update_next_other`·`categoryNextAction`, `[되돌리기]` 확인 창 재생성 유지·`canUndo`·`undoDialogKind`·`dialogDismissHook`, 모르는 다운로드 결과 코드 집계 일관성), PadCTS v1.3.24 패리티(`undoDialogKind`·`restoreUndoDialogAfterRecreate`·`undoable*HistoryCount`, `UpdateHistory.line` 400자 상세 우선 분류, 확인 기록 5건 접힘 유지).
- **원칙**: 분류 키·라벨·문구·집계·되돌리기 판정은 `UpdateHistory`·`DownloadHistory`·`UpdateCenter`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.callout`·`Views.button`·`showGlassDialog`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다.
- **TLS 전용 분류 칩·건수 (`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `UpdateHistory.FILTER_TLS="tls"`·`CATEGORY_FILTER_KEYS` 6키(`403·5xx·timeout·offline·tls·other`)·`CATEGORY_LABELS` `TLS`·`failureCategory`가 `KIND_TLS`를 `tls`로(시간 초과가 먼저, `HTTP 5xx`가 먼저)·`categoryNextAction("tls")=NEXT_TLS`. `DownloadHistory.FILTER_TLS="tls"`·분류 7키(`403·5xx·timeout·checksum·space·tls·other`)·`RESULT_SHA`/`RESULT_SPACE` 우선·`RESULT_FAILED`+TLS 상세 `tls`. `isValidFilter`·`sanitizeStoredFilter`·`migrateStoredFilter`·`normalizeFilter`가 `tls`를 인정합니다. `visibleCategoryFilters`·`categoryCountsLine`·`diagShareCheckLine`·`diagShareDownloadLine`·`summaryDialogBody`·`filterShortcutLabel`(`확인 · TLS 1` / `다운로드 · TLS 1`)가 TLS를 따로 셉니다. 칩 라벨 `TLS`(360dp·1.15×에서 확인 3줄·다운로드 4줄 두 칩씩 296dp 이하).
- **그 밖의 실패 전용 다음 행동 (`UpdateHistory.java`·`MainActivity.java`)**: `NEXT_OTHER` = `응답 형식·차단 같은 다른 원인 때문에 확인하지 못했어요. 잠시 뒤 [업데이트 확인]을 다시 눌러 주거나 릴리스 페이지에서 직접 받아 주세요.` `nextAction(String)`이 남은 비어 있지 않은 실패에 `NEXT_OTHER`(빈 사유만 `""`), `nextAction(Record)`가 사유 없는 실패 기록에도 `NEXT_OTHER`. `categoryNextAction("other")=NEXT_OTHER`. `buildUpdateCard`는 분류 필터일 때 `categoryNextAction(histFilter)`를 먼저 쓰고 아니면 `inlineAction(newestFailure)`.
- **`[되돌리기]` 확인 창 재생성 (`MainActivity.java`·`UpdateCenter.java`·`UpdateHistory.java`·`DownloadHistory.java`)**: `MainActivity.undoDialogKind`(`"check"`/`"download"`/`""`)·`onSaveInstanceState("undoDialog")`·`onCreate` 검증 복원·`showUndoClearCheckDialog(cleared)`/`showUndoClearDownloadDialog(cleared)`·`dialogDismissHook = () -> undoDialogKind = ""`(띄우기 직전 설정, `activateDialog`의 `OnDismissListener`가 1회 실행)·`restoreUndoDialogAfterRecreate()`(`render()`·`restoreOpenDialogs()` 뒤 실행). `UpdateHistory.canUndo(stash, count, stored)`·`DownloadHistory.canUndo`(보관분 있음·건수>0·`parse(stored).isEmpty()`), `UpdateCenter.undoableCheckHistoryCount`(`CHECK_HISTORY_LOCK`)·`undoableDownloadHistoryCount`(`DOWNLOAD_HISTORY_LOCK`).
- **모르는 다운로드 결과 코드 집계 일관성 (`DownloadHistory.java`)**: `countsLine(records)`(`성공 N · 취소 N · 실패 N · 사유 ×N`, 유효 결과만 10건 창, 0건은 `""`), `validCount`·`failureCount`·`recordsSummary`·`statsLine`·`newestFailure`·`newestFailureLabel`·`collapsible`·`visibleRecords`·`toggleA11y`·`trendLine`·`filterStateLine`·`categoryCountsLine`·`visibleCategoryFilters`·`filter`가 모두 `normalizeResult` 유효 결과만 같은 10건 창에 넣음.
- **심층 감사 수정**: ① `UpdateHistory.line`이 `rec.error`(120자) 대신 `classifySource(rec)`(400자 상세 우선)와 `classLabelForLine`(120자 초과 문구: HTTP 코드·오프라인·시간 초과 예산·TLS)을 사용 ② `nextAction(String)`·`nextAction(Record)`의 그 밖의 실패·사유 없는 실패 `""` 반환을 `NEXT_OTHER`로 통일 ③ `[되돌리기]` 확인 창 재생성 유지 ④ TLS를 `그 밖의 실패`에서 분리 ⑤ `countsLine` 추가·무작위 대조 300회 불일치 0건.
- **검증**: `PayCalTest.v069Audit` — TLS 분류 키·라벨·`failureCategory` 우선순위(시간 초과·5xx·checksum 먼저)·`categoryCountsLine`·`diagShare*`·`summaryDialogBody`·`visibleCategoryFilters`·`effectiveFilter`·바로가기, `nextAction`/`inlineAction`/`categoryNextAction` 일치·`MainActivity` 우선 적용 소스 계약, `canUndo` 실동작·`undoDialogKind`/`restoreUndoDialogAfterRecreate`/`dialogDismissHook`/`undoable*HistoryCount` 소스 계약·잠금 수(CHECK 6·DOWNLOAD 4), 미지 결과 코드 7건 혼합·미지만 목록의 모든 집계, 무작위 대조 300회, `line` 400자 상세 우선(150자+HTTP 503·상세만 HTTP 503·130자+TLS·140자+timed out·짧은 문구 유지), `countsLine` 경계, 문서·버전·6개 언어 README. 3,531 유지 + 13개 = **3,547/3,547 PASS**.

## 67. 대기 APK minSdk·같은 versionCode 사전 안내·설치 차단(비활성 [설치할 수 없어요]·[파일 지우기])·분류 칩 다시 탭 시 전체 해제·바로가기/칩 포커스·TalkBack 보강·심층 감사 (v0.6.10)

- **요구 출처**: brief v0.6.10(대기 APK minSdk·동일 versionCode 사전 안내 + 차단 시 [설치할 수 없어요] 비활성·[파일 지우기] 안내 — SmoothOS v0.6.4·PadRemote v0.1.41 패리티), 분류 칩 다시 탭 시 전체 해제 + 바로가기/칩 포커스·TalkBack 접근성 보강(SmoothOS v0.6.4·PadFont v1.3.22 패리티), 심층 버그 감사(PayCal 급여·근무·보관 근무지·퇴직금·업데이트 기록). v0.6.9 릴리스 노트의 v0.7.0 후보 1(기록 한도 설정)·2(실기기)·3(countsLine UI)은 v0.6.11로 이월.
- **원칙**: 판정·문구·토글·라벨은 `UpdateHistory`·`DownloadHistory`·`InstallCheck`·`ShiftPlanner`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`Views.primaryButton`·`showGlassDialog`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다.
- **대기 APK 사전 안내 (`UpdateHistory.java`)**: `pendingCompatNotice(minSdk, versionCode, deviceSdk, installedVersionCode)`(minSdk > 기기 API → `이 APK는 Android API N 이상이 필요해 이 기기(API M)에는 설치할 수 없어요.`, versionCode == 설치본 → `이미 설치된 버전과 versionCode가 같아요(N). 설치해도 버전이 바뀌지 않아요.`, minSdk 우선, 0 침묵, 999·999,999 클램프). `pendingInstallBlock(blockReason, minSdk, archiveVersionCode, deviceSdk, installedVersionCode)`(InstallCheck 사유 → `minsdk` → `same` → `""`), `pendingInstallBlockNotice(blockReason)`(`InstallCheck.shortLabel` — 서명 불일치·버전 낮음·패키지 불일치 — 로 `이 파일은 설치할 수 없어요 · ….`), `pendingDeleteHint()`(`[파일 지우기]로 지우고 공식 릴리스를 다시 확인해 주세요.`), `PENDING_BLOCKED_BUTTON`(`설치할 수 없어요`). `InstallCheck.shortLabel(reason)` 추가.
- **카드·설치 직전 (`MainActivity.java`)**: `buildUpdateCard`가 `installCompatibility(pending)` → `pendingInstallBlock(...)`으로 판정해 `pendingCompatNotice`·`pendingInstallBlockNotice`·`pendingDeleteHint`를 캡션으로 붙이고, 차단이면 `Views.primaryButton(pr, UpdateHistory.PENDING_BLOCKED_BUTTON, () -> {})`를 `setEnabled(false)`·`alpha 0.45f`로 둡니다(서명 불일치 callout·설치 권한 callout·정상 `[업데이트 설치]` 유지). `launchPendingInstall`은 InstallCheck 사유 뒤에도 `pendingInstallBlock`이 `minsdk`·`same`이면 `updateNotice`와 `showPendingInstallBlockedDialog(pmeta)`(사전 안내 + `pendingDeleteHint`)를 띄우고 설치 창을 열지 않습니다.
- **분류 칩 토글·포커스·TalkBack (`UpdateHistory.java`·`DownloadHistory.java`·`MainActivity.java`)**: `toggleSelection(current, tapped)`(이미 고른 분류 칩을 다시 누르면 `all`, 기본 칩 유지), `filterShortcutA11y(label)`(`필터 적용: …`). `buildUpdateCard` 분류 칩 onClick이 `toggleSelection` → `saveHistoryFilter` → `render()` → `focusChip(updateAllChipView)`/`focusChip(updateCatChipViews.get(...))`(다운로드 동일), `render()`가 칩 참조를 비웁니다. `focusChip(TextView)`는 `post` 뒤 `setFocusableInTouchMode(true)`·`requestFocus()`·`requestRectangleOnScreen`. `showUpdateSummaryDialog`는 바로가기 동작에서 `open.update_records`와 `open.update_history`/`open.update_dl_history`를 함께 켜고 `focusChip`, `extraDescriptions`(`filterShortcutA11y`)를 10인자 `showGlassDialog`로 넘겨 중립 버튼 `contentDescription`을 지정합니다(9인자 위임은 null).
- **심층 감사 수정**: ① `UpdateHistory.filterShortcutLabel`·`DownloadHistory.filterShortcutLabel`이 분류 키가 아닌 필터(전체·성공·실패·미지)에도 이름을 만들던 문제 → `isCategoryFilter`가 아니면 `""` ② `[기록 요약]` 바로가기가 6건 이상 접힌 기록 블록(`open.update_history`/`open.update_dl_history`)을 펼치지 않던 문제 → 함께 켬 ③ 보관 근무지가 활성 근무지로 남아 템플릿 새 근무가 붙던 문제 → `ShiftPlanner.firstOpenWorkplaceId`로 addTemplate·fillTemplate의 대체 근무지에서 보관 거부(보관 지정 템플릿 포함, 전부 보관이면 `NO_WORKPLACE`/0) + `MainActivity.ensureActiveWorkplaceOpen()`을 onCreate·위젯 병합·백업 복원·근무지 삭제·템플릿 추가·반복 등록 6곳에서 호출 ④ `launchPendingInstall`이 `minsdk`·`same`을 막지 않던 문제 → 카드와 같은 결정으로 차단 ⑤ `UpdateCenter.currentVersionCode`가 카드 렌더마다 `PackageManager`에 묻던 문제 → 양수 값 `installedVersionCodeCache`(프로세스 수명, 0은 캐시 안 함).
- **검증**: `PayCalTest.v070Audit` — `pendingCompatNotice`·`pendingInstallBlock`·`pendingInstallBlockNotice`·`pendingDeleteHint`·`InstallCheck.shortLabel` 경계, 카드·설치 직전 배선 소스 계약, `toggleSelection` 확인·다운로드 실동작, 칩·포커스·`render()` 참조 정리·`[기록 요약]` 접힘/설명/10인자 다이얼로그 배선, 감사 수정 5건(빈 라벨 경계·보관 근무지 실동작·`ensureActiveWorkplaceOpen` 6곳·`installedVersionCodeCache`), 문서·버전 계약(manifest 70/0.6.10·USER_AGENT·CHANGELOG·docs/releases/v0.6.10.md·SOURCES 67절·AppFacts·README 6개 언어).

## 68. 대기 APK 정보 한 줄·저장 공간 정리(`UpdateStorage`)·차단 팝업 `[파일 지우기]`·요약 바로가기 최근 실패 우선·교대 배분·분류 줄 0건 숨김·`countsLine` 카드·심층 감사 (v0.6.11)

- **요구 출처**: v0.6.10 릴리스 노트의 v0.6.11 후보 3(대기 APK 정보 한 줄 정리·`countsLine` UI 반영), NextStop v0.1.42·PadFont v1.3.23·SmoothOS v0.6.5·PadGuard v0.3.15 패리티(저장 공간 정리 `.idsig`/`.part` 십진 KB/MB·NOFOLLOW 원탭 정리, `[기록 요약]` 바로가기 최근 실패 우선·교대 배분 `summaryFilterShortcuts`, `summaryCategoryLine` 0건 숨김), SmoothOS v0.6.5 패리티(차단된 대기 APK 업데이트 팝업 `[파일 지우기]` 바로가기·확인 창 연결).
- **원칙**: 판정·문구·집계·배분은 `UpdateHistory`·`DownloadHistory`·`UpdateStorage`·`AppUpdater`(순수 Java) 한 곳, 화면은 기존 `choiceChip`·`Views.caption`·`Views.button`·`Views.primaryButton`·`showGlassDialog`만 썼습니다. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기를 유지했고, 새 권한·새 외부 의존성 0개입니다.
- **대기 APK 정보 한 줄 (`UpdateHistory.pendingMetaInfoLine`)**: `대기 APK: v0.6.11 · 코드 71 · SDK 28`(13sp 캡션 1.15× 279dp, 카드 안쪽 296dp 예산). 이름 `cleanLine`·16자 서로게이트 안전 자름·`v`/`V` 한 번, 모르는 값 `?`, 999·999,999 클램프. 용량은 `APK 크기` 줄·`[파일 지우기]` 확인 창·다운로드 상세(`pendingSummary`)에 유지. `MainActivity.buildUpdateCard`가 이 한 줄을 그립니다.
- **저장 공간 정리 (`UpdateStorage.java`)**: `scan(File, pendingFileName, nowMs)`(최대 `MAX_SCAN_FILES = 512`)·`totalBytes`·`clean`·`spaceLine`·`cleanButtonA11y`·`cleanToast`·`Leftover`·`CleanResult`. 대상은 `AppUpdater.APK_PREFIX + *.apk.idsig|.part`뿐, 대기 동반 파일(`<pending>.idsig`/`.part`)·`PART_STALE_MS`(6시간, 정확히 6시간 보존) 이내 `.part` 보호, 링크는 링크만 0바이트로 세어 unlink(NOFOLLOW), 실제 디렉터리·특수 파일 제외, 안전한 대기 이름(`isSafeApkName`)만 보호. `AppUpdater.regularFileSizeNoFollow(File)` 추가. `MainActivity.cleanStaleUpdateFiles`가 다운로드 중이면 안내만 하고 아니면 `clean` + `cleanToast` + `render`.
- **차단된 대기 APK 업데이트 팝업 (`MainActivity.showUpdateDialog`)**: `pendingInstallBlock`이 비어 있지 않으면 대기 APK 정보·`pendingCompatNotice`·`pendingInstallBlockNotice`·`pendingDeleteHint`를 본문에 붙이고 `[닫기]`·`[파일 지우기]`(팝업 닫은 뒤 `deletePendingApkFromCard` 확인 창)를 둡니다.
- **`[기록 요약]` 배분·분류 줄 (`UpdateHistory.SummaryShortcut`·`summaryFilterShortcuts`·`summaryCategoryLine`, `DownloadHistory.summaryCategoryLine`, `MainActivity.showUpdateSummaryDialog`·`summaryDialogBody`)**: 1칸이면 최신 실패 쪽(같은 시각이면 확인), 2칸 이상이면 확인 → 다운로드 교대. `summaryDialogBody` 분류 줄은 1건 이상인 분류만, 0건 포함 `categoryCountsLine`은 `[진단 공유]` 머리말·`[진단 복사]`용 유지. 버튼 상한(최대 2개·합계 6개)·`focusChip`·TalkBack(`filterShortcutA11y`)·접힘 해제는 v0.6.10 그대로.
- **`countsLine` 카드 반영**: `DownloadHistory.countsLine`을 다운로드 통계 줄 아래 카드에도 그립니다(0건 빈 문자열).
- **심층 감사 수정**: ① 설치할 수 없는 대기 APK에서 `canInstall()` 권한 callout이 차단 상태보다 먼저 보이던 순서 ② 대기 APK 카드 줄 470dp 두 줄 ③ 요약 바로가기가 확인 기록부터 채워 다운로드가 굶던 문제 ④ 요약 분류 줄 0건 나열 ⑤ `UpdateStorage.clean` 경계(링크만 unlink·디렉터리 실패 집계·대기 동반 파일 생존) ⑥ 반복 렌더 비용(`listFiles` 1회 + `lstat`만, `regularFileSizeNoFollow`만 사용).
- **검증**: `PayCalTest.v071Audit` — `pendingMetaInfoLine` 경계·폭 예산(296dp, 1.15×), `spaceLine`/`cleanButtonA11y`/`cleanToast` 경계, `summaryCategoryLine`(확인·다운로드) 0건 숨김·실패 없음, `summaryFilterShortcuts` 배분(1칸·2칸·3칸·한쪽만·0칸), `countsLine` 카드 배선, 카드 분기 순서·팝업 `[파일 지우기]`·저장 공간 정리 배선 소스 계약, 문서·버전 계약(manifest 71/0.6.11·USER_AGENT·CHANGELOG·docs/releases/v0.6.11.md·SOURCES 68절·AppFacts·README 6개 언어). 기존 3,563 유지 + **3,599/3,599 PASS**.

## 69. 최종 정식 메이저 릴리스 v1.0.0 — 마지막 버그 감사(부호 붙은 0 거부·월 기본급 클램프)·6개 언어 README·문서 정리 (v1.0.0)

- **요구 출처**: brief v1.0.0(WaraGe/PayCal 최종 정식 메이저 릴리스 — versionCode 72, 직전 v0.6.11/71: 새 기능 나열보다 전체 코드·UI·로직의 마지막 꼼꼼한 버그 감사, 마감 다듬기, 6개 언어·README 정리), 성욱님 지시 "버그보안해서 괜찮으면 릴리즈 ㄱㄱ".
- **원칙**: 새 기능·새 권한·새 외부 의존성 0개. 그라데이션·블러 없이 기존 `op_*` 단색 토큰·48dp 터치·십진 KB/MB 표기 유지. 기존 공개 시그니처·데이터 형식 호환 유지. v3 전용 서명(인증서 `ace365e5…6470`).
- **발견·수정한 실제 버그 ① (`MoneyInput.java`)**: `scan`의 `rejectSignedZero`가 `neg`(=`-` 부호)만 확인해 `"+0"`·`"+000"`이 0원 이상 금액 칸에서 `STATE_VALID` 0원으로 통과(NumberInput.parse는 v0.4.8부터 `-0`·`+0` 모두 `INVALID`). 이제 `signed`(=`+`/`-`) + 값 0이면 `STATE_INVALID` → `errorText` 인라인 오류·저장 차단. `"+5"`·`"0"`·`"000"` 유지, `MoneyInput.step("+0", +10000)` = `"10000"`.
- **발견·수정한 실제 버그 ② (`PayCalculator.java`)**: `t.baseSalary`·`t.basePay`가 `Workplace.baseSalary`를 그대로 써 `PayStore.MAX_BASE_SALARY`(10억)를 넘는 값에서 `Long.MAX_VALUE + fixedAllowance` 합이 long을 넘어 세전·실수령 0원. `clampedBaseSalary(w)`(0~10억)를 기본급·`effectiveHourlyWage`(환산 시급)에 적용. 정상 급여(기본급 300만 + 고정수당 20만 = 320만)·시급제 계산 불변.
- **점검 범위(변경 없음)**: `PayCalculator`·`PayCycle`·`PayPeriod`·`Holiday`(2027 설날 2/7·추석 9/15 재확인)·`Severance`(퇴직소득세 8단계 근속연수공제·환산급여공제)·`NetTarget`·`GoalProgress`·`MonthCompare`·`WeeklyLimit`·`ShiftPlanner`·`PaydayCountdown`·`HomeCalendar`·`PayWidget`/`PayCalWidget`/`WidgetActionReceiver`(위젯 5초 되돌리기 경합·`pending_undo` 합치기)·`BackupValidator`·`RestoreDelta`·`UpdateHistory`/`DownloadHistory`(10건 창·분류 6/7키 TLS·`summaryFilterShortcuts`·`summaryCategoryLine`·`countsLine`·`[되돌리기]` 재생성·진단 토큰 마스킹)·`UpdateStorage`·`InstallCheck`·`UpdateCenter` 캐시 4종·`NumberInput`/`DateTimeInput`.
- **문서**: 6개 언어 README(현재 버전 v1.0.0·versionCode 72·`PayCal-1.0.0.apk`·`docs/releases/v1.0.0.md`·검사 수·v1.0.0 최종 안정화 문단), CHANGELOG v1.0.0 절, `docs/releases/v1.0.0.md`, `AppFacts.FEATURE_SUMMARY`.
- **검증**: `PayCalTest.v100Audit` — MoneyInput `+0`/`+000`/` +0 `/`-0` INVALID·`0`/`+5`/`000` VALID·Draft·step, PayCalculator Long.MAX 기본급+고정수당 1억 → 11억·MAX+1000 → 10억·정상 320만·음수 0·`clampedBaseSalary(null)`, 순수 Java(Android import 0)·권한 2개·위젯, 문서·버전 계약(manifest 72/1.0.0·USER_AGENT PayCal/1.0.0·CHANGELOG·docs/releases/v1.0.0.md·SOURCES 69절·AppFacts·6개 언어 README). 기존 3,599 유지 + **3,607/3,607 PASS**.
