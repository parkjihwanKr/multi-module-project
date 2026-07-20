package com.memecommerce.product.port.stream.event.usecase.command;

import java.time.Instant;

public record ProductSaleScheduleQueueMessage(
    String productId,
    String action,
    Instant saleStartAt,
    Instant saleEndAt) {
  public static ProductSaleScheduleQueueMessage of(
      String productId, String action, Instant saleStartAt, Instant saleEndAt) {
    return new ProductSaleScheduleQueueMessage(productId, action, saleStartAt, saleEndAt);
  }
}
