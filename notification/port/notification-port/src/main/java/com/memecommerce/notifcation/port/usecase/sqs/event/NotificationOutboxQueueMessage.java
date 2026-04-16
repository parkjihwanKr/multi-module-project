package com.memecommerce.notifcation.port.usecase.sqs.event;

public record NotificationOutboxQueueMessage(String notificationId) {

  public static NotificationOutboxQueueMessage of(String notificationId) {
    return new NotificationOutboxQueueMessage(notificationId);
  }
}
