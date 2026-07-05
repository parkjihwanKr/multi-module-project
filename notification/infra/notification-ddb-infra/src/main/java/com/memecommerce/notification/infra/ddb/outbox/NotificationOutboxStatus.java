package com.memecommerce.notification.infra.ddb.outbox;

import java.util.Locale;

public enum NotificationOutboxStatus {
  PENDING("PENDING"),
  PUBLISHED("PUBLISHED"),
  PROCESSING("PROCESSING"),
  DONE("DONE"),
  FAILED("FAILED");

  private final String code;

  NotificationOutboxStatus(String code) {
    this.code = code;
  }

  public String getCode() {
    return code;
  }

  public boolean isFinalStatus() {
    return this == DONE || this == FAILED;
  }

  public static NotificationOutboxStatus from(String value) {
    if (value == null || value.isBlank()) return PENDING;
    String normalized = value.trim().toUpperCase(Locale.ROOT);
    for (NotificationOutboxStatus status : values()) {
      if (status.code.equals(normalized) || status.name().equals(normalized)) return status;
    }
    return PENDING;
  }
}
