package com.memecommerce.order.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.adapters.lambda.converter.OrderOutboxConsumeConverter;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.usecase.outbox.command.OrderOutboxConsumeMessage;
import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;
import com.memecommerce.platform.wiring.PlatformWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OrderOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private static final String ORDER_REFUND_REQUESTED = "ORDER_REFUND_REQUESTED";
  private static final String LEGACY_TYPE_REFUND_REQUESTED = "TYPE_REFUND_REQUESTED";

  private final OrderEventApplicationServiceV1 orderEventApplicationService;

  public OrderOutboxConsumerHandler() {
    this(PlatformWiring.orderEventApplicationService());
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
    ConsumeOrderOutboxRequest request = OrderOutboxConsumeConverter.toCommand(event);
    if (request.messages() == null || request.messages().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    for (OrderOutboxConsumeMessage message : request.messages()) {
      try {
        ConsumeOrderOutboxRequest singleRequest =
            new ConsumeOrderOutboxRequest(List.of(message));

        if (isRefundRequested(message)) {
          orderEventApplicationService.consumeRefund(singleRequest);
        } else {
          orderEventApplicationService.consume(singleRequest);
        }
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

  private boolean isRefundRequested(OrderOutboxConsumeMessage message) {
    Map<String, Object> envelope = message.envelope();
    if (envelope == null) {
      return false;
    }
    Object type = envelope.get("type");
    String value = String.valueOf(type);
    return type != null
        && (ORDER_REFUND_REQUESTED.equals(value) || LEGACY_TYPE_REFUND_REQUESTED.equals(value));
  }
}
