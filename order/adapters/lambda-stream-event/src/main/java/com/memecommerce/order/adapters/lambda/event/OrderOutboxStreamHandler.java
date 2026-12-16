package com.memecommerce.order.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.adapters.lambda.event.converter.OrderOutboxStreamCommandConverter;
import com.memecommerce.order.port.stream.event.service.OrderStreamEventServiceV1;
import com.memecommerce.order.port.stream.event.usecase.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.wiring.event.OrderStreamEventWiring;
import java.util.Objects;

public class OrderOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final OrderStreamEventServiceV1 applicationService;

  public OrderOutboxStreamHandler() {
    this(OrderStreamEventWiring.streamEventService());
  }

  public OrderOutboxStreamHandler(OrderStreamEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishOrderOutboxToQueueCommand command = OrderOutboxStreamCommandConverter.toCommand(event);
      if (command.records() == null || command.records().isEmpty()) {
        return null;
      }

      applicationService.publishToQueue(command);
      return null;
    } catch (BusinessException exception) {
      if (context != null) {
        context.getLogger().log("OrderOutboxStreamHandler failed: " + exception.getMessage());
      }
      throw exception;
    } catch (Exception exception) {
      if (context != null) {
        context.getLogger().log("OrderOutboxStreamHandler failed: " + exception.getMessage());
      }
      throw exception;
    }
  }
}
