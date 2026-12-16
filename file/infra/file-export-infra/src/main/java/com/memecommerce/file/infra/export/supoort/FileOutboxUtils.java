package com.memecommerce.file.infra.export.supoort;

import java.util.List;

public class FileOutboxUtils {
  private FileOutboxUtils() {}

  public static String trimToNull(String value) {
    // 1) 문자열을 trim 기준으로 정규화
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }

  public static List<String> normalizeKeyList(List<String> keys) {
    if (keys == null) return List.of();
    return keys.stream()
        .filter(key -> key != null && !key.isBlank())
        .map(String::trim)
        .distinct()
        .toList();
  }
}
