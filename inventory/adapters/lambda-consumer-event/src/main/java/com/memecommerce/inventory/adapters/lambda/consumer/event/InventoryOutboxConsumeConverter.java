package com.memecommerce.inventory.adapters.lambda.consumer.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.port.consumer.event.usecase.message.InventoryOutboxMessage;

public final class InventoryOutboxConsumeConverter {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private InventoryOutboxConsumeConverter() {}

  public static InventoryOutboxMessage toMessage(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS body is required");
    }
    try {
      return MAPPER.readValue(body, InventoryOutboxMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid inventory outbox message", e);
    }
  }
}
