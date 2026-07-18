package com.memecommerce.product.port.consumer.event.usecase.command;

import java.time.Instant;

public final class ApplyProductSaleScheduleCommand {
  private final String productId;
  private final String action;
  private final Instant saleStartAt;
  private final Instant saleEndAt;

  private ApplyProductSaleScheduleCommand(
      String productId, String action, Instant saleStartAt, Instant saleEndAt) {
    this.productId = requireText("productId", productId);
    this.action = requireText("action", action);
    this.saleStartAt = requireNonNull("saleStartAt", saleStartAt);
    this.saleEndAt = requireNonNull("saleEndAt", saleEndAt);
  }

  public static ApplyProductSaleScheduleCommand of(
      String productId, String action, Instant saleStartAt, Instant saleEndAt) {
    return new ApplyProductSaleScheduleCommand(productId, action, saleStartAt, saleEndAt);
  }

  public String getProductId() { return productId; }
  public String getAction() { return action; }
  public Instant getSaleStartAt() { return saleStartAt; }
  public Instant getSaleEndAt() { return saleEndAt; }

  private static String requireText(String fieldName, String value) {
    if (value == null || value.isBlank()) throw new IllegalArgumentException(fieldName + " must not be blank");
    return value;
  }

  private static <T> T requireNonNull(String fieldName, T value) {
    if (value == null) throw new IllegalArgumentException(fieldName + " must not be null");
    return value;
  }
}
