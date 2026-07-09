package com.memecommerce.commerce.catalog.outbox.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateCommerceCatalogOutboxCommand {

  private final String outboxId;
  private final String sourceDomain;
  private final String sourceId;
  private final String sourceEventType;
  private final String payloadJson;

  @Builder
  private CreateCommerceCatalogOutboxCommand(
      String outboxId, String sourceDomain, String sourceId, String sourceEventType,
      String payloadJson) {
    this.outboxId = outboxId;
    this.sourceDomain = sourceDomain;
    this.sourceId = sourceId;
    this.sourceEventType = sourceEventType;
    this.payloadJson = payloadJson;
  }

  public static CreateCommerceCatalogOutboxCommand of(
      String outboxId, String sourceDomain, String sourceId, String sourceEventType,
      String payloadJson) {
    return CreateCommerceCatalogOutboxCommand.builder()
        .outboxId(outboxId)
        .sourceDomain(sourceDomain)
        .sourceId(sourceId)
        .sourceEventType(sourceEventType)
        .payloadJson(payloadJson)
        .build();
  }
}
