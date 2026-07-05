package com.memecommerce.notification.domain.entity;

import lombok.Getter;

@Getter
public enum NotificationSourceDomain {
  USER("USER"), 
  PRODUCT("PRODUCT"), 
  ORDER("ORDER"), 
  PROMOTION("PROMOTION"), 
  EMOJI_ENTITLEMENT("EMOJI_ENTITLEMENT"), 
  MEME_EMOJI_ENTITLEMENT("MEME_EMOJI_ENTITLEMENT"),
  REACTION("REACTION"),;
  
  private final String code;
  
  NotificationSourceDomain(String code){
    this.code = code;
  }

  public static NotificationSourceDomain from(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (NotificationSourceDomain value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid code: " + code);
  }
}
