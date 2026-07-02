package com.memecommerce.reservation.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.reservation.adapters.lambda.event.converter.InventoryReservationOutboxStreamConverter;
import com.memecommerce.reservation.port.event.service.InventoryReservationOutboxStreamProcessorServiceV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;

public class InventoryReservationOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {
  private final InventoryReservationOutboxStreamProcessorServiceV1 streamProcessorService;

  public InventoryReservationOutboxStreamHandler() {
    this(InventoryReservationWiring.streamProcessorService());
  }

  public InventoryReservationOutboxStreamHandler(
      InventoryReservationOutboxStreamProcessorServiceV1 streamProcessorService) {
    if (streamProcessorService == null) {
      throw new IllegalArgumentException("streamProcessorService is required");
    }
    this.streamProcessorService = streamProcessorService;
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return null;
    }

    streamProcessorService.publishToQueue(InventoryReservationOutboxStreamConverter.toMessages(event));
    return null;
  }
}
