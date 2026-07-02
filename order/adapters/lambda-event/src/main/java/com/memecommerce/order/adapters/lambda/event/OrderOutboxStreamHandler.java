package com.memecommerce.order.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.order.adapters.lambda.event.converter.OrderOutboxStreamCommandConverter;
import com.memecommerce.order.contract.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.contract.usecase.sqs.request.PublishOrderOutboxToQueueRequest;
import com.memecommerce.order.wiring.event.OrderEventWiring;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class OrderOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private final OrderEventApplicationServiceV1 orderEventApplicationService;

  public OrderOutboxStreamHandler(){
    this(OrderEventWiring.orderEventApplicationService());
  }

  public OrderOutboxStreamHandler(OrderEventApplicationServiceV1 orderEventApplicationService){
    this.orderEventApplicationService = orderEventApplicationService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    try {
      PublishOrderOutboxToQueueRequest request =
          OrderOutboxStreamCommandConverter.toRequest(event);
      if (request.records() == null || request.records().isEmpty()) {
        return null;
      }

      orderEventApplicationService.publishToQueue(request);
      return null;
    } catch (Exception e) {
      log.error("OrderOutboxStreamHandler failed", e);
      throw e;
    }
  }
}
