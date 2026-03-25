package com.memecommerce.platform.adapters.lambda.order.consume;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.platform.adapters.lambda.order.converter.OrderOutboxConsumeConverter;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.ArrayList;
import java.util.List;

public class OrderOutboxConsumerHandler implements RequestHandler<SQSEvent, Void> {
  private static final OrderOutboxProcessorServiceV1 orderOutboxProcessorService
      = PlatformWiring.orderOutboxProcessorService();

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

    var cmd = OrderOutboxConsumeConverter.toCommand(event);
    orderOutboxProcessorService.consume(cmd);
    return null;
  }
}
