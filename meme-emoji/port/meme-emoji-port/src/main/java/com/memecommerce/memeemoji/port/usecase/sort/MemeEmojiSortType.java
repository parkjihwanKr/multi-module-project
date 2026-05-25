package com.memecommerce.memeemoji.port.usecase.sort;

import java.util.Arrays;

public enum MemeEmojiSortType {
  LATEST,
  OLDEST;

  public static MemeEmojiSortType from(String value) {
    if (value == null || value.isBlank()) {
      return LATEST;
    }

    return Arrays.stream(values())
        .filter(v -> v.name().equalsIgnoreCase(value))
        .findFirst()
        .orElse(LATEST);
  }
}