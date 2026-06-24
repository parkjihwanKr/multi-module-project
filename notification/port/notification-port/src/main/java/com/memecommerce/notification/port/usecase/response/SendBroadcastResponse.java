package com.memecommerce.notification.port.usecase.response;

import com.memecommerce.notification.port.usecase.snapshot.NotificationSnapshot;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class SendBroadcastResponse {
  private final String notificationId;
  private final String broadcastId;
  private final String status;
  private final String createdAt;

  public static SendBroadcastResponse from(
      NotificationSnapshot snapshot,
      String broadcastId
  ) {
    return SendBroadcastResponse.builder()
        .notificationId(snapshot == null ? null : snapshot.getId())
        .broadcastId(broadcastId)
        .status(snapshot == null ? null : snapshot.getStatus())
        .createdAt(snapshot == null ? null : snapshot.getCreatedAt())
        .build();
  }
}
