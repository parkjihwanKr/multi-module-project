package com.memecommerce.commerce.catalog.contract.usecase.command;

import java.time.Instant;
import java.util.Objects;

public final class CommerceCatalogStreamEventCommand {

  private final String outboxId;
  private final String sourceType;
  private final String sourceId;
  private final String eventType;
  private final String payloadJson;
  private final Instant occurredAt;

  private CommerceCatalogStreamEventCommand(
      String outboxId,
      String sourceType,
      String sourceId,
      String eventType,
      String payloadJson,
      Instant occurredAt) {
    this.outboxId = requireText("outboxId", outboxId);
    this.sourceType = requireText("sourceType", sourceType);
    this.sourceId = requireText("sourceId", sourceId);
    this.eventType = requireText("eventType", eventType);
    this.payloadJson = requireText("payloadJson", payloadJson);
    this.occurredAt = Objects.requireNonNull(occurredAt, "occurredAt must not be null");
  }

  public static CommerceCatalogStreamEventCommand of(
      String outboxId,
      String sourceType,
      String sourceId,
      String eventType,
      String payloadJson,
      Instant occurredAt) {
    return new CommerceCatalogStreamEventCommand(
        outboxId, sourceType, sourceId, eventType, payloadJson, occurredAt);
  }

  public String getOutboxId() { return outboxId; }
  public String getSourceType() { return sourceType; }
  public String getSourceId() { return sourceId; }
  public String getEventType() { return eventType; }
  public String getPayloadJson() { return payloadJson; }
  public Instant getOccurredAt() { return occurredAt; }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }
}
