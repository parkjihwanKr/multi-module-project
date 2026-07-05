package com.memecommerce.notification.port.consumer.event.service;

import com.memecommerce.notification.port.consumer.event.usecase.message.NotificationOutboxQueueMessage;

public interface NotificationConsumerEventServiceV1 {
  void consume(NotificationOutboxQueueMessage message);
}
