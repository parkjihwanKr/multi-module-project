package com.memecommerce.common.contract;

import com.memecommerce.common.utils.ProfanityFilter;

/** 제목·이름·설명에 공통으로 적용하는 입력 정책. 원문을 삭제하거나 치환하지 않는다. */
public final class ContentTextAssert {
  public static final String TITLE_SYMBOLS = "() ,[]-_/";
  public static final String DESCRIPTION_SYMBOLS = TITLE_SYMBOLS + ".!\r\n%°℃℉";
  private static final ProfanityFilter PROFANITY = ProfanityFilter.defaultFilter();

  private ContentTextAssert() {}

  public static String requireTitle(String fieldName, String value) {
    return requireAllowed(fieldName, value, false);
  }

  public static String requireDescription(String fieldName, String value) {
    return requireAllowed(fieldName, value, true);
  }

  private static String requireAllowed(String fieldName, String value, boolean description) {
    if (value == null) return null;
    String symbols = description ? DESCRIPTION_SYMBOLS : TITLE_SYMBOLS;
    boolean allowed = value.codePoints().allMatch(codePoint -> !isInvisible(codePoint) && (
        Character.isLetter(codePoint) || Character.getType(codePoint) == Character.DECIMAL_DIGIT_NUMBER
            || Character.getType(codePoint) == Character.NON_SPACING_MARK
            || Character.getType(codePoint) == Character.COMBINING_SPACING_MARK
            || Character.getType(codePoint) == Character.ENCLOSING_MARK
            || symbols.indexOf(codePoint) >= 0));
    // 온도 기호 중 문자로 분류되는 호환 문자도 제목에서는 허용하지 않는다.
    if (!allowed || (!description && (value.indexOf('℃') >= 0 || value.indexOf('℉') >= 0))) {
      throw new IllegalArgumentException(fieldName + "에는 문자·숫자·공백과 ( ) , [ ] - _ /만 사용할 수 있습니다."
          + (description ? " 설명에는 마침표(.), 느낌표(!), 줄바꿈, %, °, ℃, ℉도 허용됩니다." : ""));
    }
    if (PROFANITY.contains(value)) {
      throw new IllegalArgumentException(fieldName + "에 비속어 또는 금지어가 포함되어 있습니다.");
    }
    return value;
  }

  private static boolean isInvisible(int codePoint) {
    return codePoint == 0x034f || codePoint == 0x115f || codePoint == 0x1160
        || codePoint == 0x3164 || codePoint == 0xffa0
        || (codePoint >= 0x180b && codePoint <= 0x180f)
        || (codePoint >= 0xfe00 && codePoint <= 0xfe0f)
        || (codePoint >= 0xe0100 && codePoint <= 0xe01ef);
  }
}
