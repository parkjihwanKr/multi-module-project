package com.memecommerce.emoji.entitlement.adapters.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.emoji.entitlement.adapters.lambda.consumer.event.converter.EmojiEntitlementOutboxConsumeConverter;
import com.memecommerce.emoji.entitlement.port.consumer.event.service.EmojiEntitlementOutboxConsumeProcessorServiceV1;
import com.memecommerce.emoji.entitlement.wiring.event.EmojiEntitlementConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;

public class EmojiEntitlementOutboxConsumerHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final EmojiEntitlementOutboxConsumeProcessorServiceV1 consumeProcessorService;

  public EmojiEntitlementOutboxConsumerHandler() {
    this(EmojiEntitlementConsumerEventWiring.consumeProcessorService());
  }

  public EmojiEntitlementOutboxConsumerHandler(
      EmojiEntitlementOutboxConsumeProcessorServiceV1 consumeProcessorService) {
    if (consumeProcessorService == null) {
      throw new IllegalArgumentException("consumeProcessorService is required");
    }
    this.consumeProcessorService = consumeProcessorService;
  }

  @Override
  public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return new SQSBatchResponse(List.of());
    }

    List<BatchItemFailure> failures = new ArrayList<>();
    for (SQSEvent.SQSMessage record : event.getRecords()) {
      if (record == null) {
        continue;
      }

      try {
        consumeProcessorService.consume(EmojiEntitlementOutboxConsumeConverter.toMessage(record.getBody()));
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(context, "EmojiEntitlement outbox consume failed. messageId="
            + record.getMessageId()
            + ", error="
            + e.getMessage());
      }
    }

    return new SQSBatchResponse(failures);
  }

  private void log(Context context, String message) {
    if (context != null) {
      context.getLogger().log(message);
    }
  }
}
