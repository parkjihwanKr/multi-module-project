package com.memecommerce.order.contract.queue;

public record QueuedProductOrder(
    String requestId, String orderedSub, String productId, String requestBody,
    Long acceptedAtEpochMillis, String campaignId) {
  public QueuedProductOrder(String requestId, String orderedSub, String productId, String requestBody) {
    this(requestId, orderedSub, productId, requestBody, null, null);
  }
  public static QueuedProductOrder of(String requestId, String orderedSub, String productId, String requestBody) {
    return new QueuedProductOrder(requestId, orderedSub, productId, requestBody);
  }
}
