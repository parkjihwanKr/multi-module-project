package com.memecommerce.notification.port.stream.event.service;

import com.memecommerce.notification.port.stream.event.usecase.command.PublishNotificationOutboxToQueueCommand;

public interface NotificationStreamEventServiceV1 {
  void publishToQueue(PublishNotificationOutboxToQueueCommand command);
}
