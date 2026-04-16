package com.memecommerce.notifcation.port.service;

import com.memecommerce.notifcation.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notifcation.port.usecase.sqs.event.NotificationOutboxQueueMessage;

public interface NotificationOutboxProcessorServiceV1 {
  void publishToQueue(PublishNotificationOutboxToQueueCommand command);
  void consume(NotificationOutboxQueueMessage message);
}
