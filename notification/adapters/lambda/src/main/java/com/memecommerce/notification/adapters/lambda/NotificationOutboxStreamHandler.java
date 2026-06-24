package com.memecommerce.notification.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.notification.adapters.lambda.converter.NotificationOutboxStreamCommandConverter;
import com.memecommerce.notification.adapters.lambda.wiring.NotificationWiring;
import com.memecommerce.notification.port.app.NotificationEventApplicationServiceV1;
import com.memecommerce.notification.port.usecase.outbox.PublishNotificationOutboxToQueueCommand;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NotificationOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final NotificationEventApplicationServiceV1 notificationEventApplicationService;

  public NotificationOutboxStreamHandler() {
    this(NotificationWiring.notificationEventApplicationService());
  }

  public NotificationOutboxStreamHandler(
      NotificationEventApplicationServiceV1 notificationEventApplicationService) {
    this.notificationEventApplicationService =
        Objects.requireNonNull(notificationEventApplicationService);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishNotificationOutboxToQueueCommand command =
          NotificationOutboxStreamCommandConverter.toCommand(event);

      if (command == null || command.getNotificationIds().isEmpty())
        return null;

      notificationEventApplicationService.publishOutbox(command);
      return null;
    } catch (Exception e) {
      log.error("NotificationOutboxStreamHandler failed", e);
      throw e;
    }
  }
}
