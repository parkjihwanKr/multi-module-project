package com.memecommerce.memeemoji.domain.entity;

import java.util.Arrays;
import lombok.Getter;

@Getter
public enum MemeEmojiImageRefStatus {
  PENDING("PENDING"),
  APPROVED("APPROVED"),
  REJECTED("REJECTED");

  private final String code;

  MemeEmojiImageRefStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiImageRefStatus from(String code) {
    return Arrays.stream(values())
        .filter(v -> v.code.equalsIgnoreCase(code))
        .findFirst()
        .orElse(PENDING);
  }
}
