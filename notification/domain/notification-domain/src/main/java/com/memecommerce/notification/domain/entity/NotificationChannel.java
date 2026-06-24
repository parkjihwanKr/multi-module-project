package com.memecommerce.notification.domain.entity;

import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;

public enum NotificationChannel {
  IN_APP("IN_APP"),
  PUSH("PUSH"),
  EMAIL("EMAIL"),
  SLACK("SLACK");

  private final String value;

  NotificationChannel(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  public static NotificationChannel from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalizedValue = value.trim();

    for (NotificationChannel channel : values()) {
      if (channel.value.equalsIgnoreCase(normalizedValue)) {
        return channel;
      }
    }

    throw new NotificationCustomException(
        NotificationExceptionCode.INVALID_NOTIFICATION_CHANNEL,
        "Invalid NotificationChannel: " + value
    );
  }
}
