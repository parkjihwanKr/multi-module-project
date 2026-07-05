package com.memecommerce.notification.domain.entity;

import lombok.Getter;

@Getter
public enum NotificationEventType {
  PROMOTION_STARTED("PROMOTION_STARTED"),
  PROMOTION_ENDED("PROMOTION_ENDED")
  ,;
  private final String code;

  NotificationEventType(String code) {
    this.code = code;
  }

  public static NotificationEventType from(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (NotificationEventType value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid code: " + code);
  }
}
