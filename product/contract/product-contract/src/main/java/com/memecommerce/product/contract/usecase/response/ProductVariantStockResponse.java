package com.memecommerce.product.contract.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Getter;

@Getter
public final class ProductVariantStockResponse {
  private final String inventoryId;
  private final String color;
  private final String size;
  private final long quantity;
  private final long availableQty;
  private final long reservedQty;
  private final long totalQty;

  private ProductVariantStockResponse(
      String inventoryId, String color, String size,
      long availableQty, long reservedQty, long totalQty) {
    ValidationAssert.requireNonBlank("inventoryId", inventoryId);
    ValidationAssert.requireNonBlank("color", color);
    ValidationAssert.requireNonBlank("size", size);
    this.inventoryId = inventoryId;
    this.color = color;
    this.size = size;
    this.quantity = availableQty;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
  }

  public static ProductVariantStockResponse of(
      String inventoryId, String color, String size,
      long availableQty, long reservedQty, long totalQty) {
    return new ProductVariantStockResponse(
        inventoryId, color, size, availableQty, reservedQty, totalQty);
  }
}
