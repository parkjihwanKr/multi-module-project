package com.memecommerce.notifcation.port.app;

import com.memecommerce.notifcation.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notifcation.port.usecase.sqs.event.NotificationOutboxQueueMessage;

public interface NotificationEventApplicationServiceV1 {
  void publishOutbox(PublishNotificationOutboxToQueueCommand command);
  void consumeOutbox(NotificationOutboxQueueMessage message);
}
