package com.memecommerce.product.port.stream.event.usecase.result;

import java.time.Instant;

public record ProductSaleScheduleWindow(
    String productId,
    Instant saleStartAt,
    Instant saleEndAt) {
  public static ProductSaleScheduleWindow of(
      String productId, Instant saleStartAt, Instant saleEndAt) {
    return new ProductSaleScheduleWindow(productId, saleStartAt, saleEndAt);
  }
}
