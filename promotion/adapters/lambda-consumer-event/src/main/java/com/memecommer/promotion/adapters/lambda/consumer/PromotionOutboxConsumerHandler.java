package com.memecommer.promotion.adapters.lambda.consumer;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommer.promotion.adapters.lambda.consumer.converter.PromotionOutboxConsumeConverter;
import com.memecommerce.promotion.port.consumer.event.service.PromotionConsumerEventServiceV1;
import com.memecommerce.promotion.port.consumer.event.usecase.command.ConsumePromotionOutboxCommand;
import com.memecommerce.promotion.port.consumer.event.usecase.message.PromotionOutboxConsumeCommandMessage;
import com.memecommerce.promotion.wiring.consumer.event.PromotionConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;

public class PromotionOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final PromotionConsumerEventServiceV1 consumerEventService;

  public PromotionOutboxConsumerHandler() {
    this(PromotionConsumerEventWiring.consumerEventService());
  }

  public PromotionOutboxConsumerHandler(
      PromotionConsumerEventServiceV1 consumerEventService) {
    if (consumerEventService == null) {
      throw new IllegalArgumentException("consumerEventService is required");
    }
    this.consumerEventService = consumerEventService;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    ConsumePromotionOutboxCommand command = PromotionOutboxConsumeConverter.toCommand(event);
    if (command.messages() == null || command.messages().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    for (PromotionOutboxConsumeCommandMessage message : command.messages()) {
      try {
        ConsumePromotionOutboxCommand singleCommand =
            new ConsumePromotionOutboxCommand(List.of(message));

        consumerEventService.consume(singleCommand);
      } catch (Exception e) {
        failures.add(new BatchItemFailure(message.messageId()));
        if (context != null) {
          context.getLogger().log(
              "Promotion outbox consume failed. messageId="
                  + message.messageId()
                  + ", error="
                  + e.getMessage());
        }
      }
    }

    return new SQSBatchResponse(failures);
  }
}
