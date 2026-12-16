package com.memecommerce.order.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.adapters.lambda.event.converter.OrderOutboxConsumeConverter;
import com.memecommerce.order.port.consumer.event.service.OrderConsumerEventServiceV1;
import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;
import com.memecommerce.order.port.consumer.event.usecase.message.OrderOutboxConsumeCommandMessage;
import com.memecommerce.order.wiring.event.OrderConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class OrderOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final OrderConsumerEventServiceV1 applicationService;

  public OrderOutboxConsumerHandler() {
    this(OrderConsumerEventWiring.consumerEventService());
  }

  public OrderOutboxConsumerHandler(OrderConsumerEventServiceV1 applicationService) {
    if (applicationService == null) {
      throw new IllegalArgumentException("service is required");
    }
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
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
        ConsumeOrderOutboxCommand singleCommand = ConsumeOrderOutboxCommand.of(List.of(message));

        applicationService.consume(singleCommand);
      } catch (BusinessException exception) {
        failures.add(new BatchItemFailure(message.messageId()));
        if (context != null) {
          context
              .getLogger()
              .log(
                  "Order outbox consume failed. messageId="
                      + message.messageId()
                      + ", error="
                      + exception.getMessage());
        }
      } catch (Exception exception) {
        failures.add(new BatchItemFailure(message.messageId()));
        if (context != null) {
          context
              .getLogger()
              .log(
                  "Order outbox consume failed. messageId="
                      + message.messageId()
                      + ", error="
                      + exception.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
