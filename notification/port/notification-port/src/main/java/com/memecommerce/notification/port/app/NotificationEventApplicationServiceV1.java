package com.memecommerce.notification.port.app;

import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.port.usecase.sqs.event.NotificationOutboxQueueMessage;

public interface NotificationEventApplicationServiceV1 {
  void publishOutbox(PublishNotificationOutboxToQueueCommand command);
  void consumeOutbox(NotificationOutboxQueueMessage message);
}
