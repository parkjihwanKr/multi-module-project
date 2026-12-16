package com.memecommerce.commerce.catalog.port.consumer.event.usecase.command;

import java.time.Instant;
import lombok.Getter;

@Getter
public final class ProjectCommerceCatalogCommand {

  private final String outboxId;
  private final String sourceType;
  private final String sourceId;
  private final String eventType;
  private final String payloadJson;
  private final Instant occurredAt;

  private ProjectCommerceCatalogCommand(
      String outboxId,
      String sourceType,
      String sourceId,
      String eventType,
      String payloadJson,
      Instant occurredAt
  ) {
    this.outboxId = requireText("outboxId", outboxId);
    this.sourceType = requireText("sourceType", sourceType);
    this.sourceId = requireText("sourceId", sourceId);
    this.eventType = requireText("eventType", eventType);
    this.payloadJson = requireText("payloadJson", payloadJson);
    this.occurredAt = requireOccurredAt(occurredAt);
  }

  public static ProjectCommerceCatalogCommand of(
      String outboxId,
      String sourceType,
      String sourceId,
      String eventType,
      String payloadJson,
      Instant occurredAt
  ) {
    return new ProjectCommerceCatalogCommand(
        outboxId,
        sourceType,
        sourceId,
        eventType,
        payloadJson,
        occurredAt
    );
  }

  private static String requireText(
      String fieldName,
      String value
  ) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(
          fieldName + " must not be blank"
      );
    }

    return value;
  }

  private static Instant requireOccurredAt(Instant occurredAt) {
    if (occurredAt == null) {
      throw new IllegalArgumentException(
          "occurredAt must not be null"
      );
    }

    return occurredAt;
  }
}