package com.memecommerce.reservation.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse;
import com.amazonaws.services.lambda.runtime.events.SQSBatchResponse.BatchItemFailure;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.reservation.adapters.lambda.event.converter.InventoryReservationOutboxConsumeConverter;
import com.memecommerce.reservation.port.event.service.InventoryReservationOutboxStreamProcessorServiceV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class InventoryReservationOutboxConsumerHandler
    implements RequestHandler<SQSEvent, SQSBatchResponse> {
  private final InventoryReservationOutboxStreamProcessorServiceV1 applicationService;

  public InventoryReservationOutboxConsumerHandler() {
    this(InventoryReservationWiring.consumeProcessorService());
  }

  public InventoryReservationOutboxConsumerHandler(
      InventoryReservationOutboxStreamProcessorServiceV1 applicationService) {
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
        applicationService.consume(
            InventoryReservationOutboxConsumeConverter.toMessage(record.getBody()));
      } catch (BusinessException exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(
            context,
            "Reservation outbox consume failed. messageId="
                + record.getMessageId()
                + ", error="
                + exception.getMessage());
      } catch (Exception exception) {
        failures.add(new BatchItemFailure(record.getMessageId()));
        log(
            context,
            "Reservation outbox consume failed. messageId="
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
