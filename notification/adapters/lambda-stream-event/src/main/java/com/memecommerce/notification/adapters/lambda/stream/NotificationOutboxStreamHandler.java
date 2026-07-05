package com.memecommerce.notification.adapters.lambda.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.notification.port.stream.event.service.NotificationStreamEventServiceV1;
import com.memecommerce.notification.port.stream.event.usecase.command.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.wiring.stream.event.NotificationStreamEventWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NotificationOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final NotificationStreamEventServiceV1 streamEventService;

  public NotificationOutboxStreamHandler() {
    this(NotificationStreamEventWiring.streamEventService());
  }

  public NotificationOutboxStreamHandler(NotificationStreamEventServiceV1 streamEventService) {
    this.streamEventService = Objects.requireNonNull(streamEventService);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishNotificationOutboxToQueueCommand command =
          NotificationOutboxStreamCommandConverter.toCommand(event);

      if (command == null || command.getNotificationIds().isEmpty()) {
        return null;
      }

      streamEventService.publishToQueue(command);
      return null;
    } catch (Exception e) {
      log.error("NotificationOutboxStreamHandler failed", e);
      throw e;
    }
  }
}
