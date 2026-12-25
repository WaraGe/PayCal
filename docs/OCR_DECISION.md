# PayCal v0.0.2 — 사진 글자 인식(OCR) 검토 결과와 선택한 방식

조사일: 2026-12-26 (Asia/Seoul). 결론부터: **v0.0.2에는 OCR 엔진을 앱 안에 넣지 않았고,
사진은 첨부·보관하며 기기 기본 글자 추출로 복사·공유한 글자를 자동 감지해 파서로 넘기는 방식을
택했다.** 가짜 OCR이나 실패하는 빌드를 넣지 않았고, 새 권한도 늘리지 않았다.

## 1. Google ML Kit 한국어 텍스트 인식 (번들 모델) — 채택하지 않음

검토한 좌표: `com.google.mlkit:text-recognition-korean:16.0.1` (Google Maven, AAR 약 1.8 MB).

- POM의 직접 의존성 6개:
  `play-services-base:18.5.0`, `play-services-basement:18.4.0`,
  `play-services-mlkit-text-recognition-common:19.1.0`,
  `play-services-mlkit-text-recognition-korean:16.0.1`,
  `com.google.mlkit:common:18.11.0`, `text-recognition-bundled-common:17.0.0`.
- Google Maven POM을 재귀 추적한 결과 **고유 아티팩트 98개**로 번졌다(6개는 버전 없는 메타데이터라
  해석 실패). AndroidX `appcompat`·`core`·`lifecycle`·`activity`·`fragment`, Firebase
  components/encoders, Play Services base/basement/tasks, Guava, Kotlin stdlib/coroutines, JNA,
  RxJava, datatransport가 포함된다.
- PayCal의 빌드(`build.sh`)는 `aapt2` + `javac` + `d8` + `zipalign`만 쓰는 Gradle 없는 파이프라인이다.
  `android.jar`에는 AndroidX/Play Services/Firebase가 없고, AAR의 리소스·매니페스트 병합기와
  전이 의존성 해석기가 없다. 98개 아티팩트를 손으로 합치려면 사실상 미니 Gradle을 새로 만들어야 한다.
- Google 안내상 번들 모델은 스크립트·ABI당 약 4 MB가 더해지고, 모델은 닫힌 구성요소이며 ML Kit
  이용약관·이용 지표 처리 문구가 붙는다.
- 번들이 아닌 `com.google.android.gms:play-services-mlkit-text-recognition-korean`은 모델을
  Google Play Services에서 내려받는 방식이라 **Google Play Services가 없는 기기(예: 중국판
  ColorOS·OPPO Pad Mini 계열)** 에서는 첫 사용이 실패하거나 대기를 기다려야 한다. PayCal은
  가입·Play Services 의존 없이 오프라인으로 동작하는 것이 핵심이라 맞지 않는다.

→ 순수 Java/SDK 빌드와 최소 권한·오프라인 조건을 깨므로 v0.0.2에는 넣지 않았다.

## 2. Tesseract4Android — 이번에는 채택하지 않음

- `cz.adaptech.tesseract4android:tesseract4android:4.9.0` (JitPack) AAR는 **12,848,454 바이트(약 12.8 MB)**,
  런타임 의존성은 `androidx.annotation` 하나라 구조는 훨씬 가볍다. JNI `.so`(여러 ABI)와
  `assets/tessdata/kor.traineddata`를 직접 APK에 넣고 `javac`/`d8` 클래스패스에 AAR의 `classes.jar`를
  추가하는 식으로 확장은 가능하다.
- 한국어 모델 크기(Content-Length 실측): `tessdata_fast/kor.traineddata` 1,677,415 바이트(약 1.7 MB),
  `tessdata_best/kor.traineddata` 12,528,128 바이트(약 12.5 MB). fast만 써도 AAR+모델로 APK가
  현재 약 0.53 MB에서 14 MB 이상으로 커진다(25배 이상).
- 공개 자료상 한국어 인식은 CPU 0.5~2초, 메모리 수십 MB대이고, 표·숫자·작은 글씨가 많은
  급여명세서에서의 정확도와 실제 기기 안정성은 이 빌드 환경(KVM 없음)에서 검증할 수 없다.
  검증 없이 25배 무거운 네이티브 라이브러리를 넣는 대신 다음 후보로 남겼다.

## 3. v0.0.2에 실제로 넣은 것 (0 KB 엔진, 0개 추가 권한)

1. **사진 첨부 유지**: `사진 촬영`(`ACTION_IMAGE_CAPTURE` + 앱 전용 `ScanProvider`) /
   `사진 선택`(`ACTION_OPEN_DOCUMENT`)으로 사진을 앱 안에만 보관한다. 외부 전송·저장소 권한 없음.
2. **기기 기본 글자 추출 안내 다이얼로그**: 갤럭시 텍스트 추출, OPPO·ColorOS 스마트 텍스트,
   Google 렌즈, 아이폰 라이브 텍스트로 사진 속 글자를 복사하는 4단계를 앱 안에 명시한다.
3. **클립보드 자동 감지**: `onResume`과 설정 화면 그리기에서 클립보드를 읽어, `ScanIntake.looksLikeDocument`가
   파서 결과 2개 이상 항목이면 문서 후보로 보고 요약 배너 + `[복사한 글자로 자동 기입]`을 띄운다.
   인사말이나 한 항목만 복사한 글에는 배너를 띄우지 않는다. Android 10+ 제약대로 앱이 화면에 있을 때만 읽는다.
4. **텍스트 공유 인텐트**: 다른 앱에서 글자를 공유할 때 PayCal을 고르면(`ACTION_SEND text/plain`)
   설정 탭의 붙여넣기 창이 공유 글자로 바로 열린다. 권한이 필요 없다.
5. **문서 파서 강화**: OCR 오인(`O/o→0`, `I/l/|→1`), `10, 320` 같은 콤마 주변 공백, `원` 누락,
   탭·줄바꿈, 2027년 계약서 문구, `최저시급` 안내 문구를 시급으로 오인하지 않기, `정산 기간: 25일~...`,
   한 줄에 `근무요일: 월~금 09:00~15:00` 같은 형식까지 처리한다(`DocumentParser`).
6. **항상 확인 후 반영**: 결과는 불투명 미리보기·확인 다이얼로그에서 사용자가 고친 뒤 `[반영]`을
   눌러야 저장된다. 명세서의 식대는 월 합계일 수 있다는 경고를 확인 창에 표시한다.

## 4. 정직한 한계

- 앱 안에서 사진을 곧바로 글자로 바꾸는 기능은 없다. 기기 기본 글자 추출을 한 번 거쳐야 한다.
- 실제 기기에서의 클립보드 접근·공유 인텐트·글자 추출 앱 조합은 이 환경에서 실행 검증하지 못했다.
  JVM 단위 테스트로 감지 규칙·파서·의도 처리 소스 경로를 검증했다.
- 향후 Tesseract4Android를 채택하려면 APK 크기·정확도·실기기 성능을 먼저 측정하고 별도 버전으로
  결정한다.
