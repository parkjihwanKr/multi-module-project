package com.memecommerce.emoji.port.usecase.sort;

import java.util.Arrays;

public enum EmojiSortType {
  LATEST,
  OLDEST;

  public static EmojiSortType from(String value) {
    if (value == null || value.isBlank()) {
      return LATEST;
    }

    return Arrays.stream(values())
        .filter(v -> v.name().equalsIgnoreCase(value))
        .findFirst()
        .orElse(LATEST);
  }
}
