package com.memecommerce.inventory.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.inventory.adapters.lambda.event.converter.InventoryOutboxStreamConverter;
import com.memecommerce.inventory.port.event.service.InventoryOutboxStreamProcessorServiceV1;
import com.memecommerce.inventory.wiring.event.InventoryEventWiring;

public class InventoryOutboxStreamHandler implements RequestHandler<DynamodbEvent, Void> {
  private final InventoryOutboxStreamProcessorServiceV1 streamProcessorService;

  public InventoryOutboxStreamHandler() {
    this(InventoryEventWiring.streamProcessorService());
  }

  public InventoryOutboxStreamHandler(
      InventoryOutboxStreamProcessorServiceV1 streamProcessorService) {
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

    streamProcessorService.publishToQueue(InventoryOutboxStreamConverter.toMessages(event));
    return null;
  }
}
