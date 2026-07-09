package com.memecommerce.product.port.consumer.event.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class ProductConsumerEventQueueCommand {
  private final String type;
  private final String eventType;
  private final String outboxId;
  private final String recipientSub;
  private final String productId;
  private final String productName;
  private final String ownerNickname;
  private final String catalogOutboxId;
  private final String catalogPayloadJson;

  @Builder
  public ProductConsumerEventQueueCommand(
      String type,
      String eventType,
      String outboxId,
      String recipientSub,
      String productId,
      String productName,
      String ownerNickname,
      String catalogOutboxId,
      String catalogPayloadJson) {
    this.type = type;
    this.eventType = eventType;
    this.outboxId = outboxId;
    this.recipientSub = recipientSub;
    this.productId = productId;
    this.productName = productName;
    this.ownerNickname = ownerNickname;
    this.catalogOutboxId = catalogOutboxId;
    this.catalogPayloadJson = catalogPayloadJson;
  }

  public static ProductConsumerEventQueueCommand productDraftCreated(
      String type,
      String eventType,
      String outboxId,
      String recipientSub,
      String productId,
      String productName,
      String ownerNickname,
      String catalogOutboxId,
      String catalogPayloadJson) {
    return ProductConsumerEventQueueCommand.builder()
        .type(type)
        .eventType(eventType)
        .outboxId(outboxId)
        .recipientSub(recipientSub)
        .productId(productId)
        .productName(productName)
        .ownerNickname(ownerNickname)
        .catalogOutboxId(catalogOutboxId)
        .catalogPayloadJson(catalogPayloadJson)
        .build();
  }

  public static ProductConsumerEventQueueCommand of(
      String type,
      String eventType,
      String outboxId,
      String recipientSub,
      String productId,
      String productName,
      String ownerNickname,
      String catalogOutboxId,
      String catalogPayloadJson) {
    return productDraftCreated(
        type,
        eventType,
        outboxId,
        recipientSub,
        productId,
        productName,
        ownerNickname,
        catalogOutboxId,
        catalogPayloadJson);
  }
}
