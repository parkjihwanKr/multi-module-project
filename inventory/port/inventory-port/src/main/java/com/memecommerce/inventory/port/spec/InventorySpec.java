package com.memecommerce.inventory.port.spec;

import lombok.Builder;
import lombok.Getter;

public class InventorySpec {
  @Getter
  @Builder
  public static class Hold{
    private final String productId;
    private final String orderId;
    private final String orderedSub;
    private final Long orderedQuantity;
    private final Long ttl;
  }
}
