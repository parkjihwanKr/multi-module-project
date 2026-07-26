package com.memecommerce.product.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.product.lambda.stream.event.converter.ProductStreamEventCommandConverter;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.PublishProductStreamEventToQueueCommand;
import com.memecommerce.product.wiring.stream.event.ProductStreamEventWiring;
import java.util.Objects;

public class ProductStreamEventHandler implements RequestHandler<DynamodbEvent, Void> {

  private final ProductStreamEventServiceV1 service;

  public ProductStreamEventHandler() {
    this(ProductStreamEventWiring.streamService());
  }

  public ProductStreamEventHandler(
      ProductStreamEventServiceV1 service) {
    this.service = Objects.requireNonNull(service);
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishProductStreamEventToQueueCommand command =
          ProductStreamEventCommandConverter.toCommand(event);

      if (command == null || command.getMessages().isEmpty()) return null;

      service.publishToQueue(command);
      return null;
    } catch (Exception e) {
      throw e;
    }
  }
}
