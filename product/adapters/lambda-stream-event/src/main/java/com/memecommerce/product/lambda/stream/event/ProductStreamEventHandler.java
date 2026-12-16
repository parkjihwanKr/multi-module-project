package com.memecommerce.product.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.product.lambda.stream.event.converter.ProductStreamEventCommandConverter;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.PublishProductStreamEventToQueueCommand;
import com.memecommerce.product.wiring.stream.event.ProductStreamEventWiring;
import java.util.Objects;

public class ProductStreamEventHandler implements RequestHandler<DynamodbEvent, Void> {

  private final ProductStreamEventServiceV1 applicationService;

  public ProductStreamEventHandler() {
    this(ProductStreamEventWiring.streamService());
  }

  public ProductStreamEventHandler(ProductStreamEventServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishProductStreamEventToQueueCommand command =
          ProductStreamEventCommandConverter.toCommand(event);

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
