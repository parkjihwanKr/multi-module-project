package com.memecommerce.platform.adapters.lambda.order.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.platform.adapters.lambda.order.converter.OrderOutboxStreamCommandConverter;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.wiring.PlatformWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private static final OrderOutboxProcessorServiceV1 orderOutboxProcessorService
      = PlatformWiring.orderOutboxProcessorService();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishOrderOutboxToQueueCommand cmd
          = OrderOutboxStreamCommandConverter.toCommand(event);
      orderOutboxProcessorService.publishToQueue(cmd);
      return null;
    }catch (Exception e) {
      // DLQ 처리
    }
    return null;
  }
}
