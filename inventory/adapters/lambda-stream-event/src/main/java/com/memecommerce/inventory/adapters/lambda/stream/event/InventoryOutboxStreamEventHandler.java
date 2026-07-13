package com.memecommerce.inventory.adapters.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.inventory.port.stream.event.service.InventoryOutboxStreamProcessorServiceV1;
import com.memecommerce.inventory.wiring.stream.event.InventoryStreamEventWiring;

public class InventoryOutboxStreamEventHandler implements RequestHandler<DynamodbEvent, Void> {
  private final InventoryOutboxStreamProcessorServiceV1 streamProcessorService;

  public InventoryOutboxStreamEventHandler() {
    this(InventoryStreamEventWiring.service());
  }

  public InventoryOutboxStreamEventHandler(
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
