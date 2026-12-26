// SPDX-License-Identifier: GPL-3.0-only
// PayCal — 접근성 안내 문구(Views 공용). PayCal v0.0.2는 한국어 단일.
package dev.warage.paycal;

final class Lang {
  private Lang() {}

  static String t(String key) {
    if (key == null) return "";
    switch (key) {
      case "a11y_refresh":
        return "새로 고침";
      case "a11y_icon_selected":
        return "%s 아이콘 (선택됨)";
      case "a11y_icon_unselected":
        return "%s 아이콘";
      case "a11y_lang_selected":
        return "%s (선택됨)";
      case "a11y_lang_unselected":
        return "%s";
      case "a11y_expanded":
        return "%s 펼쳐짐";
      case "a11y_collapsed":
        return "%s 접힘";
      case "a11y_check_row":
        return "%s: %s. 눌러서 다시 확인";
      default:
        return key;
    }
  }

  static String f(String key, Object... args) {
    String fmt = t(key);
    try {
      return String.format(java.util.Locale.KOREA, fmt, args);
    } catch (RuntimeException e) {
      return fmt;
    }
  }

  /**
   * v0.1.6: {@code {0}}·{@code {1}}·{@code {2}} … 자리표시자를 <b>단일 패스</b>로 치환한다.
   *
   * <ul>
   *   <li>템플릿을 왼쪽에서 오른쪽으로 한 번만 훑고, 치환한 값은 결과에 바로 붙여 다시 훑지 않는다.
   *       그래서 인자 안에 {@code {2}} 같은 글자가 들어 있어도 다시 치환되지 않는다
   *       (예: {@code format("{0}|{1}|{2}", "a{2}", "b", "c") → "a{2}|b|c"}).</li>
   *   <li>같은 자리표시자를 여러 번 써도 된다({@code "{0}+{0}"}).</li>
   *   <li>숫자가 아니거나 범위 밖인 자리표시자({@code {}}, {@code {a}}, {@code {9}}), 짝 없는 {@code \{}는
   *       원문 그대로 남긴다.</li>
   *   <li>null 인자는 빈 문자열로 치환하고, 템플릿이 null이면 빈 문자열을 돌려준다.</li>
   * </ul>
   */
  static String format(String template, Object... args) {
    if (template == null) return "";
    if (args == null || args.length == 0) return template;
    int n = template.length();
    StringBuilder sb = null;
    int i = 0;
    while (i < n) {
      char c = template.charAt(i);
      if (c == '{') {
        int j = i + 1;
        while (j < n && template.charAt(j) >= '0' && template.charAt(j) <= '9') j++;
        if (j > i + 1 && j < n && template.charAt(j) == '}') {
          int idx;
          try {
            idx = Integer.parseInt(template.substring(i + 1, j));
          } catch (NumberFormatException e) {
            idx = -1;
          }
          if (idx >= 0 && idx < args.length) {
            if (sb == null) {
              sb = new StringBuilder(n + 16);
              sb.append(template, 0, i);
            }
            Object a = args[idx];
            if (a != null) sb.append(String.valueOf(a));
            i = j + 1;
            continue;
          }
        }
      }
      if (sb != null) sb.append(c);
      i++;
    }
    return sb == null ? template : sb.toString();
  }
}
