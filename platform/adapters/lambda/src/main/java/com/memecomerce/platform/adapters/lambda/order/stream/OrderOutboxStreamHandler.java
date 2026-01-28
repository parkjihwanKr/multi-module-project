package com.memecomerce.platform.adapters.lambda.order.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecomerce.platform.adapters.lambda.order.stream.converter.OrderOutboxStreamCommandConverter;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.order.wiring.OrderWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private static final OrderOutboxProcessorServiceV1 orderOutboxProcessorService
      = OrderWiring.orderOutboxProcessorService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    PublishOrderOutboxToQueueCommand cmd
        = OrderOutboxStreamCommandConverter.toCommand(event);
    orderOutboxProcessorService.publishToQueue(cmd);
    return null;
  }
}
