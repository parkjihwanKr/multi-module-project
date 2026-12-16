package com.memecommerce.inventory.adapters.lambda.stream.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.DynamodbEvent;
import com.memecommerce.inventory.port.stream.event.service.InventoryOutboxStreamProcessorServiceV1;
import com.memecommerce.inventory.wiring.stream.event.InventoryStreamEventWiring;
import java.util.Objects;

public class InventoryOutboxStreamEventHandler implements RequestHandler<DynamodbEvent, Void> {
  private final InventoryOutboxStreamProcessorServiceV1 applicationService;

  public InventoryOutboxStreamEventHandler() {
    this(InventoryStreamEventWiring.service());
  }

  public InventoryOutboxStreamEventHandler(
      InventoryOutboxStreamProcessorServiceV1 applicationService) {
    if (applicationService == null) {
      throw new IllegalArgumentException("streamProcessorService is required");
    }
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  @Override
  public Void handleRequest(DynamodbEvent event, Context context) {
    if (event == null || event.getRecords() == null || event.getRecords().isEmpty()) {
      return null;
    }

    applicationService.recordStockChanges(InventoryOutboxStreamConverter.toStockChanges(event));
    applicationService.publishToQueue(InventoryOutboxStreamConverter.toMessages(event));
    return null;
  }
}
