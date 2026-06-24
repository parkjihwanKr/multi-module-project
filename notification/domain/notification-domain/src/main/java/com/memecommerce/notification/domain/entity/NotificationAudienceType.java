package com.memecommerce.notification.domain.entity;

import com.memecommerce.notification.domain.exception.NotificationCustomException;
import com.memecommerce.notification.domain.exception.NotificationExceptionCode;

public enum NotificationAudienceType {
  ADMIN("ADMIN"),
  USER("USER"),
  ALL_USERS("ALL_USERS"),
  OWNER("OWNER"),
  SYSTEM("SYSTEM");

  private final String value;

  NotificationAudienceType(String value) {
    this.value = value;
  }

  public String getValue() {
    return value;
  }

  public static NotificationAudienceType from(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    String normalizedValue = value.trim();

    for (NotificationAudienceType type : values()) {
      if (type.value.equalsIgnoreCase(normalizedValue)) {
        return type;
      }
    }

    throw new NotificationCustomException(
        NotificationExceptionCode.INVALID_NOTIFICATION_AUDIENCE_TYPE,
        "Invalid NotificationAudienceType: " + value
    );
  }
}