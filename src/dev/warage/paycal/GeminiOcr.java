// SPDX-License-Identifier: GPL-3.0-only
// PayCal v0.1.1 — 선택형 사용자 본인 Gemini API 키 OCR (순수 Java, Android 의존 없음).
package dev.warage.paycal;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * v0.1.1 선택형 OCR 모드: 사용자가 <b>본인 Gemini API 키</b>를 직접 저장했을 때만 호출하는
 * Google Gemini 비전 모델 클라이언트다(기본 OFF, 키 미저장 시 호출 안 함).
 *
 * <p>보안 규칙:
 * <ul>
 *   <li>API 키는 요청 헤더 {@code x-goog-api-key}로만 보낸다(URL·본문·로그에 넣지 않는다).</li>
 *   <li>오류 메시지·응답 글자는 {@link #redact(String, String)}로 키를 지운 뒤 돌려준다.</li>
 *   <li>v0.3.6: 언더스코어·하이픈 접두 비밀 키({@code my_password=}·{@code x-session-id:}·{@code self_token=})를 가리고,
 *       구분자 공백이 줄바꿈을 넘어 다음 줄을 삼키지 않는다(가로 공백만 허용).</li>
 *   <li>이 클래스는 키를 저장하지 않는다. 저장은 기기 앱 전용 저장소({@code OcrPrefs})가 맡고,
 *       백업 JSON·앱 정보·업데이트 확인에는 포함되지 않는다.</li>
 * </ul>
 */
public final class GeminiOcr {
  private GeminiOcr() {}

  /** 호출하는 Gemini 모델. */
  public static final String MODEL = "gemini-2.5-flash";
  public static final String ENDPOINT =
      "https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent";
  public static final String HEADER_KEY = "x-goog-api-key";

  public static final int CONNECT_TIMEOUT_MS = 15000;
  public static final int READ_TIMEOUT_MS = 60000;
  /** base64 사진 데이터 상한(약 3MB 원본). */
  public static final int MAX_BASE64_CHARS = 4 * 1024 * 1024;
  public static final int MAX_RESPONSE_BYTES = 512 * 1024;
  public static final int MAX_KEY_LENGTH = 256;
  public static final int MIN_KEY_LENGTH = 8;

  /** 키를 지울 때 쓰는 가림 문자열. */
  public static final String MASK = "••••";

  /** 사진에 보이는 글자만 그대로 옮겨 적게 하는 지시문(급여명세서·근로계약서 파서 입력용). */
  public static final String PROMPT =
      "이 사진은 한국어 급여명세서·근로계약서·근무표입니다. 사진에 보이는 모든 글자를 위에서 아래로, "
      + "왼쪽에서 오른쪽 순서로 그대로 옮겨 적으세요. 항목 이름과 금액, 시간, 날짜, 숫자, 쉼표(,), 원, "
      + "콜론(:), 물결(~) 같은 기호를 빠뜨리지 말고 그대로 유지하세요. 보이지 않는 내용은 추측하지 마세요. "
      + "설명, 인사말, 마크다운 코드 블록(```)을 덧붙이지 말고 옮긴 글자만 출력하세요.";

  /** 응답·오류에서 우연히 드러난 Gemini 키 형태(AIza…)를 지우는 패턴(테스트는 문자열을 이어 붙여 만든다). */
  private static final Pattern AIZA_PATTERN = Pattern.compile("AIza[0-9A-Za-z_\\-]{16,}");

  /**
   * v0.3.0: PEM 비밀 키 블록 — {@code -----BEGIN [RSA|EC|OPENSSH|ENCRYPTED|PGP … ]PRIVATE KEY[ BLOCK]-----}부터
   * 짝이 맞는 {@code -----END …-----}까지(끝 줄이 잘린 블록은 문자열 끝까지) 전부 가린다.
   * 서버 오류 본문·예외 메시지에 붙여 넣은 개인키가 그대로 화면·공유 글로 나가지 않게 한다.
   */
  private static final Pattern PRIVATE_KEY_BLOCK =
      Pattern.compile(
          "(?i)-----BEGIN [A-Z0-9 ]*PRIVATE KEY(?: BLOCK)?-----[\\s\\S]*?"
              + "(?:-----END [A-Z0-9 ]*PRIVATE KEY(?: BLOCK)?-----|$)");

  /**
   * v0.3.3: 따옴표로 감싼 비밀 키-값 — {@code "password":"…"}, {@code "token":"…"}, {@code "cookie":"…"},
   * {@code "session_id":"…"} 같은 서버 오류·진단 글 속 자격 증명 값을 가린다. 값은 닫는 따옴표까지(잘려
   * 닫히지 않은 값은 문자열 끝까지) 가린다. 키 이름과 구두점은 남기고 값만 MASK로 바꾼다.
   * v0.3.6: 키 이름 앞에 언더스코어·하이픈·영숫자가 붙은 이름({@code "my_password"}·{@code "x-session-id"}·
   * {@code "user_token"})도 가린다. 구분자 공백은 가로 공백([ \t])만 허용해 줄바꿈을 넘어 다음 줄을 삼키지 않는다.
   * v0.3.7: 이스케이프된 JSON({@code \"password\":\"…\"})은 별도 패턴 {@link #ESCAPED_SECRET_KEY_VALUE}로 나눴다.
   * 값 안의 이스케이프된 따옴표({@code "password":"abc\\"def"})를 값의 일부로 읽어야 하는데(예전에는 두 번째 갈래가
   * 컴파일돼 `\.`(글자 점)가 되어 값이 abc에서 끊기고 뒤쪽이 그대로 노출됐다), 한 패턴에서 둘을 같이 보면
   * 이스케이프된 JSON의 닫는 따옴표까지 값으로 삼켜 다른 필드까지 가려 버리기 때문이다.
   */
  private static final Pattern SECRET_KEY_VALUE =
      Pattern.compile(
          "(?i)(\"(?:[A-Za-z0-9_-]*)(?:password|passwd|pwd|passcode|secret_key|secret-key"
              + "|client_secret|client-secret|private_key|private-key|secret"
              + "|access_token|access-token|refresh_token|refresh-token|id_token|id-token|token"
              + "|api_key|apikey|api-key|session_id|sessionid|session-id|cookie|set-cookie"
              + "|session|authorization)\"[ \\t]*:[ \\t]*\")"
              + "((?:[^\"\\\\]|\\\\.)*)"
              + "(\"|$)");

  /**
   * v0.3.7: 이스케이프된 JSON 안의 따옴표 비밀 키-값 — {@code \"password\":\"p@ssw0rd\"}처럼 따옴표마다
   * 역슬래시가 붙은 형태(서버 오류 문자열을 한 번 더 JSON 문자열로 감싼 글). 여기서 {@code \"}는 값의 끝이므로
   * 값 안에서는 역슬래시가 따옴표 앞에 오지 않는 글자만 값으로 읽는다.
   */
  private static final Pattern ESCAPED_SECRET_KEY_VALUE =
      Pattern.compile(
          "(?i)((?:\\\\+\")(?:[A-Za-z0-9_-]*)(?:password|passwd|pwd|passcode|secret_key|secret-key"
              + "|client_secret|client-secret|private_key|private-key|secret"
              + "|access_token|access-token|refresh_token|refresh-token|id_token|id-token|token"
              + "|api_key|apikey|api-key|session_id|sessionid|session-id|cookie|set-cookie"
              + "|session|authorization)(?:\\\\+\")[ \\t]*:[ \\t]*(?:\\\\+\"))"
              + "((?:[^\"\\\\]|\\\\(?!\"))*)"
              + "((?:\\\\+\"|$))");

  /**
   * v0.3.4: 따옴표 없이 접두사로 붙은 비밀 키-값 — {@code access_token=ya29…}, {@code client_secret=GOCSPX-…},
   * {@code password: …}, {@code Authorization: Bearer …}처럼 쿼리 문자열·폼 본문·로그·curl 명령에 적힌
   * 자격 증명 값을 가린다. 키 이름·구두점·{@code Bearer }는 남기고 값(공백·&·;·,·닫는 괄호·따옴표 전까지)만 MASK로
   * 바꾼다.
   * v0.3.6: 경계를 {@code \b} 대신 영숫자만 막는 lookbehind로 두어 언더스코어·하이픈 접두 이름
   * ({@code my_password=}, {@code self_token=}, {@code x-session-id:}, {@code x-access-token:})도 가린다.
   * 영문·숫자가 바로 붙은 다른 낱말({@code mytoken=})은 그대로 둔다. 구분자 공백은 가로 공백([ \\t])만 허용해
   * {@code token\n= 값}이나 {@code Authorization: Bearer\n값}처럼 줄바꿈을 넘어 다음 줄을 삼키지 않는다.
   * v0.4.0: 따옴표로 감싼 값({@code password="my secret"}, {@code token='abc def'},
   * {@code Authorization: Bearer "a b"})은 공백·한글·구두점이 들어 있어도 닫는 따옴표(없으면 줄 끝)까지 통째로 가린다.
   * 예전에는 첫 공백에서 값이 끊겨 {@code password="•••• secret"}처럼 뒷부분이 그대로 노출됐다.
   * v0.4.4: 따옴표로 감싼 키 뒤에 따옴표 없는 값이 오는 형태({@code "password": hunter2},
   * {@code 'token': abcdef},
   * {@code "x-api-key": sk-…}, {@code "Authorization": Bearer …})도 가린다 — 키 뒤의 닫는 따옴표를 선택으로 둔다.
   * 예전에는 키 바로 뒤에 {@code =}/{@code :}가 와야 해서 이 형태의 값이 그대로 노출됐다.
   * 따옴표 없는 값의 끝에 닫는 중괄호·여는 중괄호({@code {…}})는 넣지 않아 JSON 구두점을 삼키지 않는다.
   */
  private static final Pattern PREFIX_SECRET_VALUE =
      Pattern.compile(
          "(?i)(?<![A-Za-z0-9])((?:access_token|access-token|refresh_token|refresh-token|id_token|id-token"
              + "|client_secret|client-secret|private_key|private-key|secret_key|secret-key"
              + "|password|passwd|pwd|passcode|secret|token|session_id|sessionid|session-id"
              + "|x-session-id|x-session-token|session-token|csrf_token|csrf-token|x-csrf-token"
              + "|x-auth-token|x-access-token|x-secret-key|cookie|set-cookie|authorization"
              + "|x-goog-api-key|x-api-key|api_key|apikey|api-key)[\"']?"
              + "[ \\t]*[=:][ \\t]*(?:(?:Bearer|Basic)[ \\t]+)?)"
              + "(?:([\"'])((?:\\\\.|(?!\\2)[^\\r\\n])+)(\\2|(?=\\r|\\n|$))"
              + "|((?:[^\\s&;,)\\]\"'<>{}])+))");

  /**
   * v0.4.0: 작은따옴표 JSON·JS 객체 리터럴·로그의 비밀 키-값 — {@code 'password': 'my secret'},
   * {@code "password": 'abcd'}, {@code 'token': "a b"}처럼 키나 값의 따옴표가 큰따옴표가 아니거나 서로 다른 경우를 가린다.
   * 값은 키와 같은 따옴표가 나올 때까지(이스케이프 {@code \'} 포함) 또는 줄 끝까지 MASK로 바꾼다.
   * 예전에는 큰따옴표로 감싼 키-값({@link #SECRET_KEY_VALUE})만 처리해 작은따옴표 값의 비밀번호·토큰이 그대로 남았다.
   */
  private static final Pattern ALT_QUOTED_SECRET_KEY_VALUE =
      Pattern.compile(
          "(?i)([\"'](?:[A-Za-z0-9_-]*)(?:password|passwd|pwd|passcode|secret_key|secret-key"
              + "|client_secret|client-secret|private_key|private-key|secret"
              + "|access_token|access-token|refresh_token|refresh-token|id_token|id-token|token"
              + "|api_key|apikey|api-key|session_id|sessionid|session-id|cookie|set-cookie"
              + "|session|authorization)[\"'][ \\t]*:[ \\t]*)"
              + "([\"'])((?:\\\\.|(?!\\2)[^\\r\\n])+)(\\2|(?=\\r|\\n|$))");

  /** Gemini 호출 결과. ok=false이면 error에 키를 지운 안내 문구가 들어 있다. */
  public static final class Result {
    public final boolean ok;
    public final String text;
    public final String error;
    public final int status;

    public Result(boolean ok, String text, String error, int status) {
      this.ok = ok;
      this.text = text == null ? "" : text;
      this.error = error == null ? "" : error;
      this.status = status;
    }
  }

  // ---------------------------------------------------------------- key rules

  /**
   * v0.1.3: 키를 붙여넣을 때 섞여 드는 앞뒤 공백·줄바꿈과 보이지 않는 문자(BOM U+FEFF, 제로폭 공백·조이너
   * U+200B~U+200D·U+2060)를 걷어 낸다. 키 안에 들어 있는 실제 공백은 남겨 keyProblem이 거부하게 둔다.
   */
  public static String stripKeyNoise(String raw) {
    if (raw == null) return "";
    String s = raw.trim();
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char c = s.charAt(i);
      if (c == '\uFEFF' || c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\u2060') continue;
      sb.append(c);
    }
    return sb.toString().trim();
  }

  /** 키 형식 문제를 한국어로 돌려준다. 문제가 없으면 null. */
  public static String keyProblem(String raw) {
    String k = stripKeyNoise(raw);
    if (k.isEmpty()) return "Gemini API 키를 입력해 주세요";
    if (k.length() < MIN_KEY_LENGTH || k.length() > MAX_KEY_LENGTH) {
      return "Gemini API 키 길이가 올바르지 않습니다 (영문·숫자·기호 " + MIN_KEY_LENGTH + "~" + MAX_KEY_LENGTH + "자)";
    }
    for (int i = 0; i < k.length(); i++) {
      char c = k.charAt(i);
      if (c < 0x21 || c > 0x7E) {
        return "Gemini API 키에는 공백·줄바꿈·한글 없이 영문·숫자·기호만 넣어 주세요";
      }
    }
    return null;
  }

  /** 앞뒤 공백·줄바꿈·보이지 않는 문자를 지운 유효한 키. 형식이 틀리면 null. */
  public static String normalizeKey(String raw) {
    return keyProblem(raw) == null ? stripKeyNoise(raw) : null;
  }

  /** 화면에 보여 줄 가림 표시: 앞부분은 지우고 끝 4자리만 남긴다. 키가 없으면 "". */
  public static String maskKey(String key) {
    String k = normalizeKey(key);
    if (k == null) return "";
    if (k.length() <= 4) return MASK;
    return MASK + k.substring(k.length() - 4);
  }

  /** 글자 안에 들어 있을 수 있는 키(정확한 키 문자열·AIza 형태)·PEM 비밀키 블록을 가림 문자열로 바꾼다. */
  public static String redact(String text, String key) {
    if (text == null) return "";
    // v0.3.0: PEM 비밀 키 블록(잘린 블록 포함)을 가장 먼저 가리고, 짝 없는 서로게이트는 버린다.
    String out = PRIVATE_KEY_BLOCK.matcher(text).replaceAll(MASK);
    // v0.3.3: 따옴표로 닫힌 비밀 키-값(password·token·cookie·session_id …)의 값을 가린다.
    out = redactSecretKeyValues(out);
    // v0.3.4: 따옴표 없이 접두사로 붙은 비밀 키-값(access_token=…, client_secret=…, Authorization: Bearer …)도 가린다.
    out = redactPrefixedSecrets(out);
    if (key != null) {
      // v0.2.8: 앞뒤 공백·BOM·제로폭 문자가 섞인 키도 정규화한 값과 함께 원래 모양까지 모두 가린다.
      String k = key.trim();
      if (!k.isEmpty()) out = out.replace(k, MASK);
      String norm = normalizeKey(key);
      if (norm != null && !norm.isEmpty()) out = out.replace(norm, MASK);
    }
    out = AIZA_PATTERN.matcher(out).replaceAll(MASK);
    return Json.stripLoneSurrogates(out);
  }

  /**
   * v0.3.4: PREFIX_SECRET_VALUE 패턴에 맞는 값 부분만 MASK로 바꾼다.
   * v0.4.0: 따옴표로 감싼 값은 여는·닫는 따옴표를 그대로 남기고 안쪽(공백·한글 포함)을 통째로 MASK로 바꾼다.
   * 닫는 따옴표가 없는 값(줄 끝까지)은 여는 따옴표만 남기고 MASK로 바꾼다.
   */
  static String redactPrefixedSecrets(String text) {
    if (text == null || text.isEmpty()) return "";
    java.util.regex.Matcher m = PREFIX_SECRET_VALUE.matcher(text);
    StringBuffer sb = new StringBuffer();
    boolean any = false;
    while (m.find()) {
      any = true;
      String quote = m.group(2);
      String masked;
      if (quote != null) {
        masked = m.group(1) + quote + MASK + (m.group(4) == null ? "" : m.group(4));
      } else {
        masked = m.group(1) + MASK;
      }
      m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(masked));
    }
    if (!any) return text;
    m.appendTail(sb);
    return sb.toString();
  }

  /** v0.3.3: SECRET_KEY_VALUE·v0.3.7 ESCAPED_SECRET_KEY_VALUE·v0.4.0 ALT_QUOTED_SECRET_KEY_VALUE 패턴에 맞는 값 부분만 MASK로 바꾼다. */
  static String redactSecretKeyValues(String text) {
    if (text == null || text.isEmpty()) return "";
    String out = redactSecretKeyValuesWith(SECRET_KEY_VALUE, text);
    out = redactSecretKeyValuesWith(ESCAPED_SECRET_KEY_VALUE, out);
    return redactAltQuotedSecretKeyValues(out);
  }

  /** v0.4.0: 작은따옴표·서로 다른 따옴표로 감싼 JSON/JS 비밀 키-값 — 여는 따옴표와 닫는 따옴표를 그대로 남기고 값만 MASK. */
  private static String redactAltQuotedSecretKeyValues(String text) {
    if (text == null || text.isEmpty()) return "";
    java.util.regex.Matcher m = ALT_QUOTED_SECRET_KEY_VALUE.matcher(text);
    StringBuffer sb = new StringBuffer();
    boolean any = false;
    while (m.find()) {
      any = true;
      m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(
          m.group(1) + m.group(2) + MASK + (m.group(4) == null ? "" : m.group(4))));
    }
    if (!any) return text;
    m.appendTail(sb);
    return sb.toString();
  }

  private static String redactSecretKeyValuesWith(Pattern pattern, String text) {
    if (text == null || text.isEmpty()) return "";
    java.util.regex.Matcher m = pattern.matcher(text);
    StringBuffer sb = new StringBuffer();
    boolean any = false;
    while (m.find()) {
      any = true;
      m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(m.group(1) + MASK + m.group(3)));
    }
    if (!any) return text;
    m.appendTail(sb);
    return sb.toString();
  }

  // ---------------------------------------------------------------- request / response

  /**
   * Gemini generateContent 요청 본문(JSON). 키는 절대 넣지 않는다(헤더로만 보냄).
   *
   * @param base64Jpeg 사진의 base64(줄바꿈 없음)
   * @param mimeType   예: "image/jpeg"
   */
  public static String buildRequestBody(String base64Jpeg, String mimeType) {
    if (base64Jpeg == null || base64Jpeg.isEmpty()) {
      throw new IllegalArgumentException("사진 데이터가 비어 있습니다");
    }
    if (base64Jpeg.length() > MAX_BASE64_CHARS) {
      throw new IllegalArgumentException("사진이 너무 커서 Gemini API로 보낼 수 없습니다");
    }
    String mime = mimeType == null || mimeType.trim().isEmpty() ? "image/jpeg" : mimeType.trim();
    return "{"
        + "\"contents\":[{\"role\":\"user\",\"parts\":["
        + "{\"text\":" + Json.quote(PROMPT) + "},"
        + "{\"inline_data\":{\"mime_type\":" + Json.quote(mime) + ",\"data\":" + Json.quote(base64Jpeg) + "}}"
        + "]}],"
        + "\"generationConfig\":{\"temperature\":0,\"maxOutputTokens\":4096,\"thinkingConfig\":{\"thinkingBudget\":0}}"
        + "}";
  }

  /** HTTP 상태·본문을 Gemini 응답으로 해석한다. 2xx면 candidates[0].content.parts[].text를 이어 붙인다. */
  public static Result parseResponse(int status, String body) {
    String raw = body == null ? "" : body;
    if (status < 200 || status >= 300) {
      String detail = "";
      try {
        Map<String, Object> root = Json.parseObject(raw);
        Object err = root.get("error");
        if (err instanceof Map) {
          Object msg = ((Map<?, ?>) err).get("message");
          if (msg != null) detail = String.valueOf(msg);
        }
      } catch (RuntimeException ignored) {
      }
      String base;
      if (status == 400) base = "Gemini 요청이 올바르지 않습니다";
      else if (status == 401 || status == 403) base = "Gemini API 키가 올바르지 않거나 사용 권한이 없습니다. 설정 OCR 카드에서 키를 다시 확인해 주세요";
      else if (status == 404) base = "Gemini 모델(" + MODEL + ")을 찾을 수 없습니다";
      else if (status == 429) base = "Gemini API 사용 한도를 초과했습니다. 잠시 뒤 다시 시도하세요";
      else if (status >= 500) base = "Gemini 서버 오류입니다. 잠시 뒤 다시 시도하세요";
      else base = "Gemini API 오류";
      String error = base + " (HTTP " + status + ")";
      // v0.1.3: 400뿐 아니라 키 오류(401·403)·한도 초과(429)도 서버가 준 짧은 설명을 붙여 원인을 알 수 있게 한다.
      // (호출부 recognizeAt이 키 문자열을 redact한 뒤 돌려준다.)
      if ((status == 400 || status == 401 || status == 403 || status == 429) && !detail.trim().isEmpty()) {
        error += " · " + snippet(detail.trim(), 160);
      }
      return new Result(false, "", error, status);
    }
    Map<String, Object> root;
    try {
      root = Json.parseObject(raw);
    } catch (RuntimeException e) {
      return new Result(false, "", "Gemini 응답을 읽을 수 없습니다 (JSON 형식이 아님)", status);
    }
    StringBuilder text = new StringBuilder();
    String finishReason = "";
    for (Object cObj : Json.list(root, "candidates")) {
      if (!(cObj instanceof Map)) continue;
      Map<?, ?> cand = (Map<?, ?>) cObj;
      Object fr = cand.get("finishReason");
      if (fr != null && finishReason.isEmpty()) finishReason = String.valueOf(fr);
      Object content = cand.get("content");
      if (!(content instanceof Map)) continue;
      Object partsObj = ((Map<?, ?>) content).get("parts");
      if (!(partsObj instanceof List)) continue;
      for (Object pObj : (List<?>) partsObj) {
        if (!(pObj instanceof Map)) continue;
        Object t = ((Map<?, ?>) pObj).get("text");
        if (t instanceof String && !((String) t).isEmpty()) text.append((String) t);
      }
      if (text.length() > 0) break;
    }
    String out = stripCodeFence(text.toString().trim());
    if (out.isEmpty()) {
      String blockReason = "";
      Object pf = root.get("promptFeedback");
      if (pf instanceof Map) {
        Object br = ((Map<?, ?>) pf).get("blockReason");
        if (br != null) blockReason = String.valueOf(br);
      }
      if (!blockReason.isEmpty()) {
        return new Result(false, "", "Gemini가 이 사진의 응답을 차단했습니다 (" + snippet(blockReason, 40) + ")", status);
      }
      if (!finishReason.isEmpty() && !"STOP".equalsIgnoreCase(finishReason)) {
        return new Result(false, "", "Gemini가 응답을 멈췄습니다 (" + snippet(finishReason, 40) + ")", status);
      }
      return new Result(false, "", OcrSpec.EMPTY_TEXT_MESSAGE, status);
    }
    return new Result(true, out, "", status);
  }

  /** 기본 엔드포인트로 사진을 보내 글자를 읽는다. 키가 없거나 형식이 틀리면 호출하지 않는다. */
  public static Result recognize(String apiKey, String base64Jpeg) {
    return recognizeAt(ENDPOINT, apiKey, base64Jpeg, "image/jpeg");
  }

  /** 테스트에서 로컬 HTTP 서버를 가리킬 수 있게 엔드포인트를 받는 본체. 키는 헤더로만 보낸다. */
  static Result recognizeAt(String endpoint, String apiKey, String base64Jpeg, String mimeType) {
    String problem = keyProblem(apiKey);
    if (problem != null) return new Result(false, "", problem, 0);
    // v0.2.8: keyProblem은 BOM·제로폭 문자를 걷어 낸 키를 검사하는데 헤더에는 trim한 원문을 보내
    // 보이지 않는 문자가 키에 섞여 들어갔다(401 원인). 저장 때와 같이 정규화한 키를 쓴다.
    String normalized = normalizeKey(apiKey);
    String key = normalized == null ? apiKey.trim() : normalized;
    byte[] payload;
    try {
      payload = buildRequestBody(base64Jpeg, mimeType).getBytes(StandardCharsets.UTF_8);
    } catch (RuntimeException e) {
      return new Result(false, "", redact(e.getMessage(), key), 0);
    }
    HttpURLConnection c = null;
    try {
      c = (HttpURLConnection) new URL(endpoint).openConnection();
      c.setRequestMethod("POST");
      c.setConnectTimeout(CONNECT_TIMEOUT_MS);
      c.setReadTimeout(READ_TIMEOUT_MS);
      c.setDoOutput(true);
      c.setUseCaches(false);
      c.setInstanceFollowRedirects(false);
      c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      c.setRequestProperty("Accept", "application/json");
      c.setRequestProperty("User-Agent", AppUpdater.USER_AGENT);
      c.setRequestProperty(HEADER_KEY, key);
      c.setFixedLengthStreamingMode(payload.length);
      OutputStream os = c.getOutputStream();
      try {
        os.write(payload);
        os.flush();
      } finally {
        os.close();
      }
      int status = c.getResponseCode();
      InputStream is = status >= 400 ? c.getErrorStream() : c.getInputStream();
      String body = is == null ? "" : readLimited(is, MAX_RESPONSE_BYTES);
      Result r = parseResponse(status, body);
      return new Result(r.ok, redact(r.text, key), redact(r.error, key), r.status);
    } catch (SocketTimeoutException e) {
      // v0.1.3: 연결·응답 시간 초과를 사용자가 바로 알 수 있는 문장으로 안내한다.
      return new Result(false, "", "Gemini API 응답이 늦어 시간 초과되었습니다. 인터넷 연결을 확인하고 잠시 뒤 다시 시도해 주세요", 0);
    } catch (UnknownHostException e) {
      return new Result(false, "", "인터넷에 연결되어 있지 않거나 Gemini 주소를 찾을 수 없습니다. 연결을 확인해 주세요", 0);
    } catch (IOException e) {
      String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      if (msg.contains("너무 큽니다")) {
        return new Result(false, "", "Gemini 응답이 너무 커서 읽을 수 없습니다", 0);
      }
      return new Result(false, "", "Gemini API에 연결하지 못했습니다: " + redact(msg, key), 0);
    } catch (OutOfMemoryError e) {
      // v0.1.6: 메모리 부족도 다른 OCR 경로와 같은 안내 문장으로 돌려준다.
      return new Result(false, "", OcrSpec.OOM_MESSAGE, 0);
    } catch (RuntimeException e) {
      String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
      return new Result(false, "", "Gemini API 요청 오류: " + redact(msg, key), 0);
    } finally {
      if (c != null) c.disconnect();
    }
  }

  private static String readLimited(InputStream is, int maxBytes) throws IOException {
    try {
      ByteArrayOutputStream bos = new ByteArrayOutputStream();
      byte[] buf = new byte[8192];
      int n;
      int zeroReads = 0;
      while ((n = is.read(buf)) != -1) {
        if (n == 0) {
          // v0.1.5: 0바이트 read()를 EOF로 오인해 응답을 잘라 읽거나 무한히 맴돌지 않는다.
          if (++zeroReads > 64) throw new IOException("Gemini 응답을 읽지 못했습니다");
          continue;
        }
        zeroReads = 0;
        if (bos.size() + n > maxBytes) throw new IOException("Gemini 응답이 너무 큽니다");
        bos.write(buf, 0, n);
      }
      return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    } finally {
      try {
        is.close();
      } catch (IOException ignored) {
      }
    }
  }

  private static String stripCodeFence(String s) {
    if (s == null) return "";
    String t = s.trim();
    if (!t.startsWith("```")) return t;
    int firstNl = t.indexOf('\n');
    if (firstNl < 0) return t.replace("```", "").trim();
    int end = t.lastIndexOf("```");
    if (end <= firstNl) return t.substring(firstNl + 1).trim();
    return t.substring(firstNl + 1, end).trim();
  }

  private static String snippet(String s, int max) {
    if (s == null) return "";
    // v0.1.6: 유니코드 줄바꿈(U+2028·U+2029)도 공백으로 뭉개 한 줄 안내를 유지한다.
    String one = s.replaceAll("[\\s\\u2028\\u2029]+", " ").trim();
    // v0.3.0: 짝 없는 서로게이트(잘린 \\uD83D 이스케이프 등)를 잘라내기 전에 먼저 버린다.
    one = Json.stripLoneSurrogates(one);
    if (one.length() <= max) return one;
    // v0.2.8: 이모지(서로게이트 쌍)의 반쪽에서 자르지 않는다.
    int cut = Math.max(1, max - 1);
    if (cut > 0 && cut <= one.length() && Character.isHighSurrogate(one.charAt(cut - 1))) cut--;
    return one.substring(0, Math.max(0, cut)).trim() + "…";
  }
}
