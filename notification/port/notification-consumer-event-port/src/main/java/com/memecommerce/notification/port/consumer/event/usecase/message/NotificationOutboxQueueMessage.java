package com.memecommerce.notification.port.consumer.event.usecase.message;

import com.memecommerce.notification.port.consumer.event.usecase.type.NotificationOutboxActionType;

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
