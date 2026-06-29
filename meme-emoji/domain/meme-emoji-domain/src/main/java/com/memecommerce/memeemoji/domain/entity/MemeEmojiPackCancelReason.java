package com.memecommerce.memeemoji.domain.entity;

import lombok.Getter;

@Getter
public enum MemeEmojiPackCancelReason {
  POLICY_VIOLATION("POLICY_VIOLATION"),
  COPYRIGHT_CONCERN("COPYRIGHT_CONCERN"),
  QUALITY_ISSUE("QUALITY_ISSUE"),
  BRAND_MISMATCH("BRAND_MISMATCH"),
  OTHER("OTHER");

  private final String code;

  MemeEmojiPackCancelReason(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiPackCancelReason fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiPackCancelReason value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiReason code: " + code);
  }
}
