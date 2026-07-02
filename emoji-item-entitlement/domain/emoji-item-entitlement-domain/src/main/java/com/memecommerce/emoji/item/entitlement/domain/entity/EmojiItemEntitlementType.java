package com.memecommerce.emoji.item.entitlement.domain.entity;

public enum EmojiItemEntitlementType {
  EMOJI("EMOJI"),
  MEME_EMOJI("MEME_EMOJI"),;

  private final String code;
  EmojiItemEntitlementType(String code){
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiItemEntitlementType fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (EmojiItemEntitlementType value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiEntitlements status code: " + code);
  }
}
