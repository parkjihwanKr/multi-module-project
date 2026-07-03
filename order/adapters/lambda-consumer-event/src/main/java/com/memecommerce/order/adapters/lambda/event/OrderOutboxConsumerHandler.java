package com.memecommerce.order.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.order.adapters.lambda.event.converter.OrderOutboxConsumeConverter;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerEventServiceV1;
import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.wiring.event.OrderConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;

public class OrderOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final OrderConsumerEventServiceV1 consumerEventService;

  public OrderOutboxConsumerHandler() {
    this(OrderConsumerEventWiring.consumerEventService());
  }

  public OrderOutboxConsumerHandler(
      OrderConsumerEventServiceV1 consumerEventService) {
    if (consumerEventService == null) {
      throw new IllegalArgumentException("consumerEventService is required");
    }
    this.consumerEventService = consumerEventService;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    ConsumeOrderOutboxCommand command = OrderOutboxConsumeConverter.toCommand(event);
    if (command.messages() == null || command.messages().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    for (OrderOutboxConsumeCommandMessage message : command.messages()) {
      try {
        ConsumeOrderOutboxCommand singleCommand =
            new ConsumeOrderOutboxCommand(List.of(message));

        consumerEventService.consume(singleCommand);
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
