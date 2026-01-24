package com.memecommerce.order.infra.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.infra.factory.OrderServiceFactory;
import com.memecommerce.order.infra.service.OrderOutboxProcessorServiceV1;
import java.util.ArrayList;
import java.util.List;

public class OrderOutboxConsumerHandler implements RequestHandler<SQSEvent, Void> {
  private static final OrderOutboxProcessorServiceV1 orderOutboxProcessorService
      = OrderServiceFactory.fromOutboxEnv();

  @Override
  public Void handleRequest(SQSEvent event, Context context) {
    List<String> bodies = new ArrayList<>();

    if (event != null && event.getRecords() != null) {
      for (SQSEvent.SQSMessage m : event.getRecords()) {
        if (m != null && m.getBody() != null && !m.getBody().isBlank()) {
          bodies.add(m.getBody());
        }
      }
    }

    orderOutboxProcessorService.consume(event);
    return null;
  }
}
