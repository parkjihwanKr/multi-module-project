package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.memecommerce.common.types.ProductInventoryKey;
import lombok.Getter;

@Getter
public final class TimeSaleStockAllocation {
  private final String color;
  private final String size;
  private final long quantity;
  @JsonCreator
  public TimeSaleStockAllocation(@JsonProperty("color") String color, @JsonProperty("size") String size,
      @JsonProperty("quantity") long quantity) {
    this.color = ProductInventoryKey.option(color);
    this.size = ProductInventoryKey.sizeOption(size);
    if ((color == null) != (size == null) || quantity < 1)
      throw new IllegalArgumentException("행사 옵션의 색상·사이즈를 함께 지정하고 배정 수량은 1 이상이어야 합니다.");
    this.quantity = quantity;
  }
  public String inventoryId(String productId) { return ProductInventoryKey.of(productId, color, size); }
}
