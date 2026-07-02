package com.memecommerce.emoji.item.entitlement.domain.entity;

public enum EmojiItemEntitlementStatus {
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED"),
  OWNED("OWNED"),
  REVOKED("REVOKED");

  private final String code;
  EmojiItemEntitlementStatus(String code){
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static EmojiItemEntitlementStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (EmojiItemEntitlementStatus value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiEntitlements status code: " + code);
  }
}
