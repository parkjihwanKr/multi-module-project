package com.memecommerce.notification.port.consumer.event.usecase.type;

import java.util.Locale;

public enum NotificationOutboxActionType {
  NOTIFICATION_PROCESS_DELIVERY,
  NOTIFICATION_MARK_READ,
  NOTIFICATION_SOFT_DELETE;

  public static NotificationOutboxActionType from(String value) {
    if (value == null || value.isBlank()) {
      return NOTIFICATION_PROCESS_DELIVERY;
    }

    String normalized = value.trim().toUpperCase(Locale.ROOT);
    if ("PROCESS_DELIVERY".equals(normalized)) return NOTIFICATION_PROCESS_DELIVERY;
    if ("MARK_READ".equals(normalized)) return NOTIFICATION_MARK_READ;
    if ("SOFT_DELETE".equals(normalized)) return NOTIFICATION_SOFT_DELETE;

    return NotificationOutboxActionType.valueOf(normalized);
  }

  public String getCode() {
    return name();
  }
}
