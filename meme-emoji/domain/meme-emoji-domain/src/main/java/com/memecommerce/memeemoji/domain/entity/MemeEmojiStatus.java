package com.memecommerce.memeemoji.domain.entity;

public enum MemeEmojiStatus {
  PENDING("PENDING"),
  ACTIVE("ACTIVE"),
  DELETED("DELETED");

  private final String code;

  MemeEmojiStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static MemeEmojiStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiStatus value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiStatus code: " + code);
  }
}