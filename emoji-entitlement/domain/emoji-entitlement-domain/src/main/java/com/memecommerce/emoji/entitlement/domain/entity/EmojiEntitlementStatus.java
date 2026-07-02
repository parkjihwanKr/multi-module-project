package com.memecommerce.emoji.entitlement.domain.entity;

import lombok.Getter;

@Getter
public enum EmojiEntitlementStatus {
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED"),
  OWNED("OWNED"),
  REVOKED("REVOKED");

  private final String code;
  EmojiEntitlementStatus(String code){
    this.code = code;
  }

  public static EmojiEntitlementStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (EmojiEntitlementStatus value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiEntitlements status code: " + code);
  }
}
