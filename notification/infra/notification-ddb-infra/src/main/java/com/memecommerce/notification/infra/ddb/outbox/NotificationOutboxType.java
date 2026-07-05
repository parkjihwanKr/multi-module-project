package com.memecommerce.notification.infra.ddb.outbox;

import java.util.Locale;

public enum NotificationOutboxType {
  NOTIFICATION_SEND("NOTIFICATION_SEND");

  private final String code;

  NotificationOutboxType(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public static NotificationOutboxType from(String value) {
    if (value == null || value.isBlank()) return NOTIFICATION_SEND;
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (NotificationOutboxType type : values()) {
      if (type.code.equals(normalized) || type.name().equals(normalized)) return type;
    }
    return NOTIFICATION_SEND;
  }
}