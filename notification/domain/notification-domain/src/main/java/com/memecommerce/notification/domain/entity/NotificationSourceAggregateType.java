package com.memecommerce.notification.domain.entity;

import lombok.Getter;

@Getter
public enum NotificationSourceAggregateType {
  USER("User"),
  PRODUCT("Product"),
  ORDER("Order"),
  PROMOTION("Promotion"),
  EMOJI_ENTITLEMENT("EmojiEntitlement"),
  MEME_EMOJI_ENTITLEMENT("MemeEmojiEntitlement"),
  REACTION("REACTION"),;

  private final String code;

  NotificationSourceAggregateType(String code){
    this.code = code;
  }

  public static NotificationSourceAggregateType from(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (NotificationSourceAggregateType value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid code: " + code);
  }
}
