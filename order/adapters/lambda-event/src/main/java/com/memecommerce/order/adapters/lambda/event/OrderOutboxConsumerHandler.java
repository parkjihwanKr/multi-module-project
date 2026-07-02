package com.memecommerce.order.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.adapters.lambda.event.converter.OrderOutboxConsumeConverter;
import com.memecommerce.order.contract.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.contract.usecase.sqs.request.ConsumeOrderOutboxRequest;
import com.memecommerce.order.contract.usecase.sqs.message.OrderOutboxConsumeRequestMessage;
import com.memecommerce.order.wiring.event.OrderEventWiring;
import java.util.ArrayList;
import java.util.List;

public class OrderOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final OrderEventApplicationServiceV1 orderEventApplicationService;

  public OrderOutboxConsumerHandler() {
    this(OrderEventWiring.orderEventApplicationService());
  }

  public OrderOutboxConsumerHandler(
      OrderEventApplicationServiceV1 orderEventApplicationService) {
    if (orderEventApplicationService == null) {
      throw new IllegalArgumentException("OrderEventApplicationService is required");
    }
    this.orderEventApplicationService = orderEventApplicationService;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    ConsumeOrderOutboxRequest request = OrderOutboxConsumeConverter.toRequest(event);
    if (request.messages() == null || request.messages().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    for (OrderOutboxConsumeRequestMessage message : request.messages()) {
      try {
        ConsumeOrderOutboxRequest singleRequest =
            new ConsumeOrderOutboxRequest(List.of(message));

        orderEventApplicationService.consume(singleRequest);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(message.messageId()));
        if (context != null) {
          context.getLogger().log(
              "Order outbox consume failed. messageId="
                  + message.messageId()
                  + ", error="
                  + e.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
