package com.memecommerce.emoji.domain.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum EmojiPackStatus {
  PENDING("PENDING"),
  ACTIVE("ACTIVE"),
  REJECTED("REJECTED");

  private final String code;

  EmojiPackStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiPackStatus from(String code) {
    return Arrays.stream(values())
        .filter(v -> v.code.equalsIgnoreCase(code))
        .findFirst()
        .orElse(PENDING);
  }
}
