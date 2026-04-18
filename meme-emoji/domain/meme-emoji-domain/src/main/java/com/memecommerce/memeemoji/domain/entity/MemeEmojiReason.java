package com.memecommerce.memeemoji.domain.entity;

public enum MemeEmojiReason {
  POLICY_VIOLATION("POLICY_VIOLATION"),
  COPYRIGHT_CONCERN("COPYRIGHT_CONCERN"),
  QUALITY_ISSUE("QUALITY_ISSUE"),
  BRAND_MISMATCH("BRAND_MISMATCH"),
  OTHER("OTHER");

  private final String code;

  MemeEmojiReason(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiReason fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiReason value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiReason code: " + code);
  }
}
