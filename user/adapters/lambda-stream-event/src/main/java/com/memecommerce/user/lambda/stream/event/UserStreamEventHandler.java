package com.memecommerce.user.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.user.lambda.stream.event.converter.UserStreamEventCommandConverter;
import com.memecommerce.user.port.stream.event.service.UserStreamEventServiceV1;
import com.memecommerce.user.port.stream.event.usecase.command.PublishUserStreamEventToQueueCommand;
import com.memecommerce.user.stream.event.wiring.UserStreamEventWiring;
import java.util.Objects;

public class UserStreamEventHandler implements RequestHandler<DynamodbEvent, Void> {

  private final UserStreamEventServiceV1 applicationService;

  public UserStreamEventHandler() {
    this(UserStreamEventWiring.streamService());
  }

  public UserStreamEventHandler(UserStreamEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishUserStreamEventToQueueCommand command =
          UserStreamEventCommandConverter.toCommand(event);

      if (command == null || command.getMessages().isEmpty()) return null;

      applicationService.publishToQueue(command);
      return null;
    } catch (BusinessException exception) {
      throw exception;
    } catch (Exception exception) {
      throw exception;
    }
  }
}
