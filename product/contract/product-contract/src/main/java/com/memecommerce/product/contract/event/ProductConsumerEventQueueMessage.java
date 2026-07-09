package com.memecommerce.product.contract.event;

public record ProductConsumerEventQueueMessage(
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
  public static ProductConsumerEventQueueMessage of(
      String type,
      String eventType,
      String outboxId,
      String productId,
      String userSub,
      String productName,
      String ownerNickname,
      String catalogOutboxId,
      String catalogPayloadJson) {
    if (type == null
        || eventType == null
        || outboxId == null
        || productId == null
        || userSub == null
        || productName == null
        || ownerNickname == null) {
      throw new IllegalArgumentException("message fields must not be null");
    }
    return new ProductConsumerEventQueueMessage(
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
