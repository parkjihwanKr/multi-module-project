package com.memecommerce.notification.port.usecase.snapshot;

import com.memecommerce.notification.domain.entity.Notification;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class NotificationSnapshot {
  private final String id;
  private final String targetKey;
  private final String title;
  private final String message;
  private final String status;
  private final String createdAt;

  public static NotificationSnapshot from(Notification notification){
    Instant createdAt = notification == null ? null : notification.getCreatedAt();
    return NotificationSnapshot.builder()
        .id(notification == null ? null : notification.getId())
        .targetKey(notification == null ? null : notification.getTargetKey())
        .title(notification == null ? null : notification.getTitle())
        .message(notification == null ? null : notification.getMessage())
        .status(notification == null || notification.getStatus() == null
            ? null
            : notification.getStatus().getValue())
        .createdAt(createdAt == null ? null : DateTimeFormatter.ISO_INSTANT.format(createdAt))
        .build();
  }
}
