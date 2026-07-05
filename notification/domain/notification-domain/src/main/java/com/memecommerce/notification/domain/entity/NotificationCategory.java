package com.memecommerce.notification.domain.entity;

public enum NotificationCategory {
  PROMOTION_SCHEDULE("PROMOTION_SCHEDULE"),
  
  ;
  private final String code;

  NotificationCategory(String code){
    this.code = code;
  }

  public static NotificationCategory from(String code) {
    if (code == null || code.isBlank()) {
      return null;
    }

    for (NotificationCategory value : values()) {
      if (value.code.equalsIgnoreCase(code)) {
        return value;
      }
    }

    throw new IllegalArgumentException("Invalid code: " + code);
  }
}
