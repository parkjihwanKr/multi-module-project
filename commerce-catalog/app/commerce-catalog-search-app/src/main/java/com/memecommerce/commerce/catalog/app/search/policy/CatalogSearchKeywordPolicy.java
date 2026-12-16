package com.memecommerce.commerce.catalog.app.search.policy;

import com.memecommerce.common.domain.catalog.CatalogSearchText;
import java.util.regex.Pattern;

public final class CatalogSearchKeywordPolicy {

  private static final Pattern GREETING =
      Pattern.compile(
          "(?:안녕(?:하세요|하십니까|하세용|하세여)?|안뇽|반가워(?:요)?|하이|헬로|hello|hi|hey|고마워(?:요)?|감사(?:합니다|해요)|잘가(?:요)?|바이|bye)",
          Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

  private CatalogSearchKeywordPolicy() {}

  public static boolean isGreeting(String keyword) {
    // 기호만 있는 검색어는 입력 오류로 처리한다. 인사말은 전체 문자열이 일치할 때만 감지한다.
    String normalized = CatalogSearchText.normalize(keyword);
    if (normalized.isEmpty()) {
      throw new IllegalArgumentException("상품 검색어를 입력해 주세요.");
    }
    return GREETING.matcher(normalized).matches();
  }
}
