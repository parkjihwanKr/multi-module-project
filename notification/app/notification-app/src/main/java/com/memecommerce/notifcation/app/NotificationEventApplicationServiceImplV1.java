package com.memecommerce.notifcation.app;

import com.memecommerce.notifcation.port.app.NotificationEventApplicationServiceV1;
import com.memecommerce.notifcation.port.service.NotificationOutboxProcessorServiceV1;
import com.memecommerce.notifcation.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notifcation.port.usecase.sqs.event.NotificationOutboxQueueMessage;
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
