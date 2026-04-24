package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.order.adapters.lambda.converter.OrderOutboxStreamCommandConverter;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.PublishOrderOutboxToQueueCommand;
import com.memecommerce.platform.wiring.PlatformWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final OrderEventApplicationServiceV1 orderEventApplicationService;

  public OrderOutboxStreamHandler(){
    this(PlatformWiring.orderEventApplicationService());
  }

  public OrderOutboxStreamHandler(OrderEventApplicationServiceV1 orderEventApplicationService){
    this.orderEventApplicationService = orderEventApplicationService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishOrderOutboxToQueueCommand cmd =
          OrderOutboxStreamCommandConverter.toCommand(event);
      if (cmd.records() == null || cmd.records().isEmpty()) {
        return null;
      }

      orderEventApplicationService.publishToQueue(cmd);
      return null;
    } catch (Exception e) {
      log.error("OrderOutboxStreamHandler failed", e);
      throw e;
    }
  }
}
