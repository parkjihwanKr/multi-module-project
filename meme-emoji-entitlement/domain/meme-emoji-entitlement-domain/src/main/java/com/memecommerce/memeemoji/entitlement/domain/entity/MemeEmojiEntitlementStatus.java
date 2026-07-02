package com.memecommerce.memeemoji.entitlement.domain.entity;

import lombok.Getter;

@Getter
public enum MemeEmojiEntitlementStatus {
  REFUNDING("REFUNDING"),
  REFUNDED("REFUNDED"),
  OWNED("OWNED"),
  REVOKED("REVOKED");

  private final String code;
  MemeEmojiEntitlementStatus(String code){
    this.code = code;
  }

  public static MemeEmojiEntitlementStatus fromCode(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (MemeEmojiEntitlementStatus value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid MemeEmojiEntitlements status code: " + code);
  }
}
