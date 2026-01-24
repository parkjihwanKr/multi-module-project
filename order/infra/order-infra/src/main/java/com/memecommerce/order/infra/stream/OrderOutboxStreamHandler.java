package com.memecommerce.order.infra.stream;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.infra.service.OrderOutboxProcessorServiceV1;

public class OrderOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {

  private static final OrderOutboxProcessorServiceV1 orderOutboxProcessorService
      = OrderServiceFactory.fromOutboxEnv();

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    orderOutboxProcessorService.publishToQueue(event);
    return null;
  }
}