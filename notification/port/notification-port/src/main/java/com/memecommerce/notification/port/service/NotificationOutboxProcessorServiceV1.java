package com.memecommerce.notification.port.service;

import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.port.usecase.sqs.event.NotificationOutboxQueueMessage;

public interface NotificationOutboxProcessorServiceV1 {
  void publishToQueue(PublishNotificationOutboxToQueueCommand command);
  void consume(NotificationOutboxQueueMessage message);
}
