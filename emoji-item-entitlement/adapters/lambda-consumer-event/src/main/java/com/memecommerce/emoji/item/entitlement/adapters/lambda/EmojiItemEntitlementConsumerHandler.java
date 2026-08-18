package com.memecommerce.emoji.item.entitlement.adapters.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.emoji.item.entitlement.adapters.lambda.converter.EmojiItemEntitlementConsumerConverter;
import com.memecommerce.emoji.item.entitlement.port.consumer.event.EmojiItemEntitlementConsumeProcessorServiceV1;
import com.memecommerce.emoji.item.entitlement.wiring.consumer.event.EmojiItemEntitlementConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;

public class EmojiItemEntitlementConsumerHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final EmojiItemEntitlementConsumeProcessorServiceV1 consumeProcessorService;

  public EmojiItemEntitlementConsumerHandler() {
    this(EmojiItemEntitlementConsumerEventWiring.consumeProcessorService());
  }

  public EmojiItemEntitlementConsumerHandler(
      EmojiItemEntitlementConsumeProcessorServiceV1 consumeProcessorService) {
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
      if (record == null) continue;
      try {
        consumeProcessorService.consume(
            EmojiItemEntitlementConsumerConverter.toMessage(record.getBody()));
      } catch (RuntimeException exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(context, "이모지 아이템 소유권 처리 실패. messageId=" + record.getMessageId()
            + ", error=" + exception.getMessage());
      }
    }
    return new SQSBatchResponse(failures);
  }

  private static void log(Context context, String message) {
    if (context != null) context.getLogger().log(message);
  }
}
