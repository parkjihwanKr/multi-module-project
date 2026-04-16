package com.memecommerce.notifcation.domain.entity;

import com.memecommerce.notifcation.domain.exception.NotificationCustomException;
import com.memecommerce.notifcation.domain.exception.NotificationExceptionCode;

public enum NotificationSeverity {
  LOW("LOW"),
  NORMAL("NORMAL"),
  HIGH("HIGH"),
  CRITICAL("CRITICAL");

  private final String value;

  NotificationSeverity(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  public static NotificationSeverity from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalizedValue = value.trim();

    for (NotificationSeverity severity : values()) {
      if (severity.value.equalsIgnoreCase(normalizedValue)) {
        return severity;
      }
    }

    throw new NotificationCustomException(
        NotificationExceptionCode.INVALID_NOTIFICATION_SEVERITY,
        "Invalid NotificationSeverity: " + value
    );
  }
}