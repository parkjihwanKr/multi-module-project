package com.memecommerce.notification.infra.export.service;

import com.memecommerce.notification.infra.export.repository.NotificationOutboundDdbAdapterV1;
import com.memecommerce.notification.port.export.service.NotificationOutboundPortV1;
import com.memecommerce.notification.port.export.usecase.command.CreateNotificationOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class NotificationOutboundPortImplV1 implements NotificationOutboundPortV1 {
  private final Clock clock;
  private final NotificationOutboundDdbAdapterV1 adapter;

  @Override
  public void createOutbox(CreateNotificationOutboxCommand command){
    adapter.createOutbox(command, Instant.now(clock));
  }
}
