package com.memecommerce.product.port.stream.event.usecase.command;

public record ProductStreamEventQueueMessage(
    String type,
    String eventType,
    String outboxId,
    String productId,
    String userSub,
    String productName,
    String ownerNickname,
    String catalogOutboxId,
    String catalogPayloadJson
) {
  public static ProductStreamEventQueueMessage of(
      String type,
      String eventType,
      String outboxId,
      String productId,
      String userSub,
      String productName,
      String ownerNickname,
      String catalogOutboxId,
      String catalogPayloadJson) {
    return new ProductStreamEventQueueMessage(
        type,
        eventType,
        outboxId,
        productId,
        userSub,
        productName,
        ownerNickname,
        catalogOutboxId,
        catalogPayloadJson);
  }
}
