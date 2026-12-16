package com.memecommerce.common.domain.catalog;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

public final class CatalogSearchText {

  private CatalogSearchText() {}

  public static String normalize(String value) {
    // 전각 문자·영문 대소문자·기호·연속 공백의 차이를 비교용 문자열에만 반영한다.
    Objects.requireNonNull(value, "value");
    return Normalizer.normalize(value, Normalizer.Form.NFKC)
        .toLowerCase(Locale.ROOT)
        .replaceAll("[^\\p{L}\\p{N}]+", " ")
        .strip()
        .replaceAll("\\s+", " ");
  }

  public static String compact(String value) {
    // 공백 차이는 정확 이름 조회와 문자 유사도 비교에서 무시한다.
    return normalize(value).replace(" ", "");
  }

  public static String nameKey(String value) {
    // 색인 작성과 정확 일치 조회에 같은 해시를 사용한다. 해시는 전체 이름의 일치만 찾는다.
    // 해시 길이는 고정이므로 긴 한글 이름도 GSI 키 바이트 크기에 영향을 주지 않는다.
    return sha256(compact(value));
  }

  public static String sha256(String value) {
    try {
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", exception);
    }
  }
}
