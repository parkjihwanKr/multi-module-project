package com.memecommerce.notification.app;

import com.memecommerce.notification.port.app.NotificationEventApplicationServiceV1;
import com.memecommerce.notification.port.service.NotificationOutboxProcessorServiceV1;
import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.port.usecase.sqs.event.NotificationOutboxQueueMessage;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationEventApplicationServiceImplV1
    implements NotificationEventApplicationServiceV1 {

  private final NotificationOutboxProcessorServiceV1 notificationOutboxProcessorService;

  @Override
  public void publishOutbox(PublishNotificationOutboxToQueueCommand command) {
    notificationOutboxProcessorService.publishToQueue(command);
  }

  @Override
  public void consumeOutbox(NotificationOutboxQueueMessage message) {
    notificationOutboxProcessorService.consume(message);
  }
}
