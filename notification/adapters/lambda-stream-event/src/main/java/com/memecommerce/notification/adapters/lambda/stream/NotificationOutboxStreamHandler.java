package com.memecommerce.notification.adapters.lambda.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.notification.port.stream.event.service.NotificationStreamEventServiceV1;
import com.memecommerce.notification.port.stream.event.usecase.command.PublishNotificationOutboxToQueueCommand;
import com.memecommerce.notification.wiring.stream.event.NotificationStreamEventWiring;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NotificationOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final NotificationStreamEventServiceV1 applicationService;

  public NotificationOutboxStreamHandler() {
    this(NotificationStreamEventWiring.streamEventService());
  }

  public NotificationOutboxStreamHandler(NotificationStreamEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishNotificationOutboxToQueueCommand command =
          NotificationOutboxStreamCommandConverter.toCommand(
              event, Boolean.parseBoolean(System.getenv("NOTIFICATION_EMAIL_DELIVERY_ENABLED")));

      if (command == null || command.getNotificationIds().isEmpty()) {
        return null;
      }

      applicationService.publishToQueue(command);
      return null;
    } catch (BusinessException exception) {
      log.error("NotificationOutboxStreamHandler failed", exception);
      throw exception;
    } catch (Exception exception) {
      log.error("NotificationOutboxStreamHandler failed", exception);
      throw exception;
    }
  }
}
