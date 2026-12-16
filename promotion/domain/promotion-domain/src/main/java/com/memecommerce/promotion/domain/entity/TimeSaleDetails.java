package com.memecommerce.promotion.domain.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Getter;

@Getter
public final class TimeSaleDetails {
  private final List<TimeSaleStockAllocation> stockAllocations;
  private final String unitPrice;
  private final Long salesLimit;
  public TimeSaleDetails(List<TimeSaleStockAllocation> allocations, String unitPrice) {
    this(allocations, unitPrice, null);
  }
  @JsonCreator
  public TimeSaleDetails(@JsonProperty("stockAllocations") List<TimeSaleStockAllocation> allocations,
      @JsonProperty("unitPrice") String unitPrice, @JsonProperty("salesLimit") Long salesLimit) {
    if (salesLimit != null && salesLimit < 1) throw new IllegalArgumentException("판매 한도는 1 이상이어야 합니다.");
    this.stockAllocations = allocations == null ? List.of() : List.copyOf(allocations);
    this.unitPrice = unitPrice == null ? "" : unitPrice;
    this.salesLimit = salesLimit;
  }
  public static TimeSaleDetails none() { return new TimeSaleDetails(List.of(), ""); }
}
