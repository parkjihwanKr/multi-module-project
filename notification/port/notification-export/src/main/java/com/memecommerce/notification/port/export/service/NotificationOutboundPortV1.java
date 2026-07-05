package com.memecommerce.notification.port.export.service;

import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;

public interface NotificationOutboundPortV1 {
  void createOutbox(CreateNotificationOutboxCommand command);
}
