package com.memecommerce.notification.port.usecase.sqs.event;

import com.memecommerce.notification.port.usecase.outbox.NotificationOutboxActionType;

public record NotificationOutboxQueueMessage(
    String notificationId,
    NotificationOutboxActionType actionType
) {

  public static NotificationOutboxQueueMessage of(String notificationId) {
    return new NotificationOutboxQueueMessage(
        notificationId, NotificationOutboxActionType.NOTIFICATION_PROCESS_DELIVERY);
  }

  public static NotificationOutboxQueueMessage of(
      String notificationId,
      NotificationOutboxActionType actionType
  ) {
    return new NotificationOutboxQueueMessage(notificationId, actionType);
  }
}
