package com.memecommerce.reservation.adapters.lambda.event.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.reservation.port.event.usecase.message.InventoryReservationOutboxMessage;

public final class InventoryReservationOutboxConsumeConverter {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private InventoryReservationOutboxConsumeConverter() {}

  public static InventoryReservationOutboxMessage toMessage(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS body is required");
    }
    try {
      return MAPPER.readValue(body, InventoryReservationOutboxMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid InventoryReservation outbox message", e);
    }
  }
}
