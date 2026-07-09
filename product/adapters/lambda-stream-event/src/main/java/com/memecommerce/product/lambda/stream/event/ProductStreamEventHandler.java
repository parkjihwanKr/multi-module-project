package com.memecommerce.product.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.infra.stream.event.ProductStreamEventServiceImplV1;
import com.memecommerce.product.lambda.stream.event.converter.ProductStreamEventCommandConverter;
import com.memecommerce.product.port.stream.event.service.ProductStreamEventServiceV1;
import com.memecommerce.product.port.stream.event.usecase.command.PublishProductStreamEventToQueueCommand;
import java.util.Objects;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ProductStreamEventHandler implements RequestHandler<DynamodbEvent, Void> {

  private static final String PRODUCT_STREAM_EVENT_QUEUE_URL =
      Optional.ofNullable(System.getenv("PRODUCT_STREAM_EVENT_QUEUE_URL"))
          .orElse("product.stream.event.fifo");

  private final ProductStreamEventServiceV1 service;

  public ProductStreamEventHandler() {
    this(defaultService());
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
      log.error("ProductStreamEventHandler failed", e);
      throw e;
    }
  }

  private static ProductStreamEventServiceV1 defaultService() {
    return new ProductStreamEventServiceImplV1(
        new SqsEventPublisher(JsonMapperFactory.defaultMapper()),
        PRODUCT_STREAM_EVENT_QUEUE_URL);
  }
}
