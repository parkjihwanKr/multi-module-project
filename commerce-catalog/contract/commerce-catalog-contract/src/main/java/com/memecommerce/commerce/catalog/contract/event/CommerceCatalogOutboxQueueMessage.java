package com.memecommerce.commerce.catalog.contract.event;

/** Validated transport representation of a commerce-catalog outbox item. */
public record CommerceCatalogOutboxQueueMessage(
    String outboxId,
    String sourceType,
    String sourceId,
    String eventType,
    String payloadJson,
    String occurredAt) {

  public CommerceCatalogOutboxQueueMessage {
    requireText("outboxId", outboxId);
    requireText("sourceType", sourceType);
    requireText("sourceId", sourceId);
    requireText("eventType", eventType);
    requireText("payloadJson", payloadJson);
    requireText("occurredAt", occurredAt);
  }

  private static void requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
  }
}
