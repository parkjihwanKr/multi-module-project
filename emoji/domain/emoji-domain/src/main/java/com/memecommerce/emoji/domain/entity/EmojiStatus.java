package com.memecommerce.emoji.domain.entity;

import java.util.Arrays;

public enum EmojiStatus {
  PENDING("PENDING"),
  ACTIVE("ACTIVE"),
  DELETE("DELETE");

  private final String code;

  EmojiStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiStatus from(String code) {
    return Arrays.stream(values())
        .filter(v -> v.code.equalsIgnoreCase(code))
        .findFirst()
        .orElse(PENDING);
  }
}
