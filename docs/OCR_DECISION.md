# PayCal v0.1.1 — 사진 글자 인식(OCR) 결정과 구현 기록

조사·구현일: 2026-12-26 (Asia/Seoul).

v0.0.2에서는 OCR 엔진을 넣지 않았고(기기 기본 글자 추출 → 클립보드·공유), v0.1.1에서 사용자 요청
("응 한번 넣어봐 그래야 편하지")에 따라 **실제로 사진을 읽는 온디바이스 OCR**과 **선택형 사용자 본인
Gemini API 키 OCR**을 넣었다. 가짜 OCR이나 실패하는 빌드는 넣지 않았고, 권한은 늘리지 않았다(2개 그대로).

## 1. 채택한 온디바이스 OCR — Tesseract4Android 4.9.0

| 항목 | 값 |
| --- | --- |
| 라이브러리 | `cz.adaptech.tesseract4android:tesseract4android:4.9.0` (JitPack, Standard 단일 스레드 변형) |
| AAR | 12,848,454 바이트 · SHA-256 `bce5d6413a1a5ae3d7240033fbbc851ba3217d0a08d9769400e17a077f42cb2a` (JitPack 모듈 메타데이터의 SHA-256과 일치) |
| 코어 | Tesseract 5.5.1 · Leptonica 1.85.0 · libjpeg v9f · libpng 1.6.48 |
| Java 래퍼 | AAR의 `classes.jar` 49,997 바이트 · SHA-256 `5466930812c64924a3bbe02dcc7dbfa4c4ba19eed86dd2ae5ec2a666301ad1a1` → 저장소 `libs/tesseract4android/classes.jar` |
| JNI 라이브러리 | ABI별 `libjpeg.so` · `libleptonica.so` · `libpngx.so` · `libtesseract.so` → 저장소 `libs/tesseract4android/<abi>/` |
| 지원 ABI | `arm64-v8a` · `armeabi-v7a` (x86/x86_64는 넣지 않음) |
| 런타임 의존성 | `androidx.annotation`(컴파일 타임 애너테이션뿐) — 추가 AAR·AndroidX 코드 없이 `classes.jar`만으로 `javac`/`d8` 통과 |
| 라이선스 | Apache-2.0 (Tesseract Apache-2.0 · Leptonica BSD-2-Clause · libjpeg BSD 계열 · libpng libpng 라이선스) |

- 네이티브 의존성 확인: 각 `.so`의 `DT_NEEDED`는 `libjnigraphics.so`·`libz.so`·`liblog.so`·`libm.so`·
  `libdl.so`·`libc.so`(모두 Android 시스템 라이브러리)와 같은 폴더에 함께 넣은 3개(`libjpeg`·`libpngx`·
  `libleptonica`)뿐이다. 정적 초기화에서 `System.loadLibrary("jpeg"/"pngx"/"leptonica"/"tesseract")` 순서로
  로드한다.
- 빌드 파이프라인(`build.sh`, Gradle 없음): `aapt2 link -A assets`로 언어 데이터를 넣고,
  `javac -cp android.jar:libs/tesseract4android/classes.jar`, `d8` 입력에 `classes.jar`를 추가하며,
  APK zip에 `classes.dex`와 `lib/<abi>/*.so`를 기록한 뒤 `zipalign -f 4`로 정렬한다. 매니페스트에
  `android:extractNativeLibs="true"`를 명시해 설치 시 네이티브 라이브러리가 앱 lib 폴더로 추출되게 했다.
- 앱 코드: `LocalOcr.java`가 assets의 언어 데이터를 `filesDir/ocr/tessdata/`로 복사(크기 검증·`.part`
  임시 파일 후 rename)하고 `TessBaseAPI.init(dataPath, "kor+eng", OEM_LSTM_ONLY)` → `PSM_AUTO` →
  `setImage(bitmap)` → `getUTF8Text()` → `recycle()`을 호출한다. 사진은 `OcrSpec.ocrScale`로 가장 긴 변
  3000px 상한, 짧은 변 700px 미만은 최대 2배 확대, ARGB_8888로 변환한다. 백그라운드 단일 스레드 실행기에서
  읽고, 네이티브 라이브러리가 없는 ABI에서는 `UnsatisfiedLinkError`를 잡아 안내 문구로 바꾼다.

## 2. 언어 데이터 — `tessdata_fast` `kor`·`eng` 번들(오프라인)

| 파일 | 크기(바이트) | SHA-256 | 출처 |
| --- | --- | --- | --- |
| `kor.traineddata` | 1,677,415 | `6b85e11d9bbf07863b97b3523b1b112844c43e713df8b66418a081fd1060b3b2` | `tesseract-ocr/tessdata_fast` `main` |
| `eng.traineddata` | 4,113,088 | `7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2` | `tesseract-ocr/tessdata_fast` `main` |

- 출처 URL: `https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/{kor,eng}.traineddata`
  (2026-12-26 내려받아 공식 파일과 SHA-256이 같음을 확인). 라이선스 Apache-2.0
  (`https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/LICENSE`).
- **번들 방식 선택**: 최초 1회 다운로드·캐시 대신 APK assets(`assets/tessdata/`)에 넣어 **처음부터
  오프라인**으로 동작하게 했다. 두 파일 합계 약 5.5 MB, 압축 후 약 3.1 MB가 APK에 더해진다.
- `tessdata_fast`는 LSTM 전용(8-bit) 모델이라 `OEM_LSTM_ONLY`로 초기화한다. `tessdata_best`(kor 12.5 MB)는
  속도·용량 대비 이득이 적어 쓰지 않았다.
- APK 크기: v0.1.0 581,609 바이트 → v0.1.1 약 9.7 MB(서명 후 실측값은 `docs/releases/v0.1.1.md`).
  같은 PSM에서 표·숫자가 많은 급여명세서 정확도는 실기기 검증 전에는 단정하지 않는다.

## 3. 선택형 사용자 본인 Gemini API 키 OCR (기본 OFF)

- UI: `[근무지 · 설정] → OCR` 카드(`buildOcrCard`)에 비밀번호 입력칸과 `[Gemini API 키 저장]`
  `[저장한 키 삭제]`, 상태 배지(`OcrPrefs.keyStatusLine`)를 둔다. 키가 저장된 경우에만 사진 인식
  화면(`buildScanCard`)에 `[Gemini API로 읽기]` 버튼이 나타난다.
- 호출: 버튼 → 사진을 Google 서버로 보낸다는 확인 다이얼로그 → 백그라운드에서 비트맵을 JPEG(품질 85,
  최대 3000px)로 인코딩 → `GeminiOcr.recognize(key, base64)`.
  - 엔드포인트: `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent`
  - 키는 **`x-goog-api-key` 요청 헤더로만** 보낸다. URL 쿼리·요청 본문·로그에 넣지 않는다.
  - 요청: `contents[0].parts = [{text: 지시문}, {inline_data: {mime_type, data}}]`,
    `generationConfig: {temperature: 0, maxOutputTokens: 4096, thinkingConfig: {thinkingBudget: 0}}`.
  - 응답: `candidates[0].content.parts[].text`를 이어 붙이고 코드 펜스(```)를 제거. 400/401/403/404/
    429/5xx·차단·빈 응답은 한국어 안내로 바꾼다.
- **키 저장·비노출**:
  - `OcrPrefs`가 앱 전용 `SharedPreferences` 파일 `paycal_secret`의 키 `gemini_api_key`에만 저장한다
    (본 데이터 저장소 `paycal`과 분리, 매니페스트 `android:allowBackup="false"` 유지).
  - 저장 전 `GeminiOcr.keyProblem`으로 형식(8~256자, 공백·제어문자·비ASCII 거부)을 검사하고, 저장 후
    입력칸을 비우며 `setSaveEnabled(false)`로 상태 Bundle에도 남기지 않는다.
  - 화면에는 끝 4자리만 표시(`GeminiOcr.maskKey` → `••••abcd`). 오류·응답 글자는
    `GeminiOcr.redact`로 키 문자열과 `AIza…` 형태를 가린다.
  - `PayStore`(백업 JSON)·`BackupValidator`·`AppFacts`(앱 정보)·`AppUpdater`/`UpdateCenter`(업데이트)·
    `DocumentParser`는 `OcrPrefs`/`GeminiOcr`/`paycal_secret`을 전혀 참조하지 않는다(JVM 소스 테스트로
    고정). 앱 코드·저장소·APK에 하드코딩된 키가 없음을 패턴 검색 테스트로 확인한다.
- 비용·개인정보: 이 모드는 사진이 Google 서버로 전송되며 사용자 본인 키의 사용량·요금이 적용됨을
  카드와 확인 창에 명시한다. 사진을 보내고 싶지 않으면 기본인 기기 안 OCR을 쓴다.

## 4. 공통 흐름 — 미리보기·수정 후 반영

- OCR 결과는 `OcrSpec.sanitizeOcrText`(CRLF/CR/폼피드 → LF, 줄 앞뒤 공백 제거, 빈 줄 3개 이상 → 1개,
  100,000자 상한·서로게이트 보존)로 정리한 뒤 바로 `DocumentParser.parse`로 넘긴다.
- 파서가 항목을 찾으면 기존 **불투명 미리보기·확인 다이얼로그**(`showScanConfirmDialog`)를 열어 사용자가
  고친 뒤 `[반영]`을 눌러야 저장한다. 찾지 못하면 읽은 글자를 붙여넣기 편집 창에 채워 보여 준다.
- 확인 없이 자동 저장하지 않는다. 기존 클립보드 감지(`ScanIntake`)·텍스트 공유(`ACTION_SEND`)·기기
  기본 글자 추출 안내는 보조 경로로 유지한다.
- OCR 결과 안내(`ocrStatus`)는 화면 회전에도 유지하고, 앱이 종료되면 실행기를 정리한다.

## 5. 검증한 것 / 하지 못한 것

- **JVM 테스트(1,538/1,538 통과)**: 번들 `tessdata`·`classes.jar` 크기·SHA-256, 2 ABI × 4개 `.so` 존재,
  `build.sh` 패키징 규칙, `OcrSpec.ocrScale`/`sanitizeOcrText`, OCR 글자 → `DocumentParser`,
  Gemini 키 규칙·가림·`redact`, 요청 본문·응답/오류 파싱, 로컬 HTTP 서버 왕복(키는 헤더로만, URL·본문에
  없음, 서버가 키를 되돌려도 오류 문구에 남지 않음, 키가 없으면 호출하지 않음), 핵심 모듈의 키 저장소
  비참조, 저장소 전체 하드코딩 키 0건, 6개 언어 README·문서 갱신.
- **빌드 검증**: `aapt dump badging`(versionCode 11 / versionName 0.1.1 / native-code arm64-v8a,
  armeabi-v7a / 권한 2개), APK 안 `assets/tessdata/*`, `lib/<abi>/*.so`, dex의 `TessBaseAPI` 클래스,
  `zipalign -c 4`, `apksigner verify`(v3 전용).
- **하지 못한 것(실기기 미검증)**: 실제 기기에서의 Tesseract 한글 인식 정확도·속도·메모리 사용량·
  네이티브 크래시 여부, Gemini API 실호출(본인 키 필요), OCR 진행 표시·확인 창의 화면 동작은 이 빌드
  환경(KVM 없음)에서 실행 검증하지 못했다.

## 6. 남긴 것 (이전 v0.0.2 검토 메모)

- Google ML Kit 한국어 번들은 전이 의존성 98개·AndroidX/Play Services/Firebase가 필요하고 Play Services
  없는 기기에서 제약이 있어 계속 채택하지 않았다. Tesseract4Android는 v0.0.2에는 넣지 않았으나, v0.1.1에서
  실제 요청에 따라 위와 같이 통합했다.
