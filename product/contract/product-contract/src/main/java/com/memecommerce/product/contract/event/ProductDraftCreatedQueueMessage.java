package com.memecommerce.product.contract.event;

public record ProductDraftCreatedQueueMessage(
    String productId,
    String userSub,
    String productName,
    String ownerNickname
) {
  public static ProductDraftCreatedQueueMessage of(
      String productId, String userSub, String productName, String ownerNickname) {
    return new ProductDraftCreatedQueueMessage(productId, userSub, productName, ownerNickname);
  }
}
