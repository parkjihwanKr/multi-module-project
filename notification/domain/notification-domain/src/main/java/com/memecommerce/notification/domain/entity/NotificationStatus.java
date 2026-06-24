package com.memecommerce.notification.domain.entity;

import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;

public enum NotificationStatus {
  PENDING("PENDING"),
  PROCESSING("PROCESSING"),
  DELIVERED("DELIVERED"),
  PARTIAL_FAILED("PARTIAL_FAILED"),
  FAILED("FAILED"),
  CANCELLED("CANCELLED");

  private final String value;

  NotificationStatus(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  public boolean isFinalStatus() {
    return this == DELIVERED
        || this == PARTIAL_FAILED
        || this == FAILED
        || this == CANCELLED;
  }

  public static NotificationStatus from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalizedValue = value.trim();

    for (NotificationStatus status : values()) {
      if (status.value.equalsIgnoreCase(normalizedValue)) {
        return status;
      }
    }

    throw new NotificationCustomException(
        NotificationExceptionCode.INVALID_NOTIFICATION_STATUS,
        "Invalid NotificationStatus: " + value
    );
  }
}