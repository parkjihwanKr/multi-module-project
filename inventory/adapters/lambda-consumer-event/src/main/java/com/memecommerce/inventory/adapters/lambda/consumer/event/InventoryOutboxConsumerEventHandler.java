package com.memecommerce.inventory.adapters.lambda.consumer.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.inventory.port.consumer.event.service.InventoryOutboxConsumeProcessorServiceV1;
import com.memecommerce.inventory.wiring.consumer.event.InventoryConsumerEventWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class InventoryOutboxConsumerEventHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final InventoryOutboxConsumeProcessorServiceV1 applicationService;

  public InventoryOutboxConsumerEventHandler() {
    this(InventoryConsumerEventWiring.consumeProcessorService());
  }

  public InventoryOutboxConsumerEventHandler(
      InventoryOutboxConsumeProcessorServiceV1 applicationService) {
    if (applicationService == null) {
      throw new IllegalArgumentException("consumeProcessorService is required");
    }
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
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
        applicationService.consume(InventoryOutboxConsumeConverter.toMessage(record.getBody()));
      } catch (BusinessException exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(
            context,
            "Inventory outbox consume failed. messageId="
                + record.getMessageId()
                + ", error="
                + exception.getMessage());
      } catch (Exception exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(
            context,
            "Inventory outbox consume failed. messageId="
                + record.getMessageId()
                + ", error="
                + exception.getMessage());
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
