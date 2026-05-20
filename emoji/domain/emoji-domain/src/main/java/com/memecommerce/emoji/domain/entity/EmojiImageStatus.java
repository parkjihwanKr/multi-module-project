package com.memecommerce.emoji.domain.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum EmojiImageStatus {
  PENDING("PENDING"),
  APPROVED("APPROVED"),
  REJECTED("REJECTED");

  private final String code;

  EmojiImageStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiImageStatus from(String code) {
    return Arrays.stream(values())
        .filter(v -> v.code.equalsIgnoreCase(code))
        .findFirst()
        .orElse(PENDING);
  }
}
