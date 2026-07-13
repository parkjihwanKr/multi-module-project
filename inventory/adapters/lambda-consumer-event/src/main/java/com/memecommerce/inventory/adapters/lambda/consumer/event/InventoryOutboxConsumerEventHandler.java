package com.memecommerce.inventory.adapters.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.inventory.port.consumer.event.service.InventoryOutboxConsumeProcessorServiceV1;
import com.memecommerce.inventory.wiring.consumer.event.InventoryConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;

public class InventoryOutboxConsumerEventHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final InventoryOutboxConsumeProcessorServiceV1 consumeProcessorService;

  public InventoryOutboxConsumerEventHandler() {
    this(InventoryConsumerEventWiring.consumeProcessorService());
  }

  public InventoryOutboxConsumerEventHandler(
      InventoryOutboxConsumeProcessorServiceV1 consumeProcessorService) {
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
        consumeProcessorService.consume(InventoryOutboxConsumeConverter.toMessage(record.getBody()));
      } catch (Exception e) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(context, "Inventory outbox consume failed. messageId=" + record.getMessageId()
            + ", error=" + e.getMessage());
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
