package com.memecommerce.inventory.port.export.usecase.command;

import java.time.Instant;
import java.util.Objects;

public record InventoryOrderTxnCommand(
    String inventoryId, long quantity, String action, String storageScope, String campaignId, Instant now) {
  public InventoryOrderTxnCommand {
    if (inventoryId == null || inventoryId.isBlank() || quantity < 1)
      throw new IllegalArgumentException("재고 ID와 양수 수량이 필요합니다.");
    if (!java.util.Set.of("RESERVE", "RELEASE", "CONSUME", "REFUND").contains(action))
      throw new IllegalArgumentException("지원하지 않는 재고 변경입니다.");
    Objects.requireNonNull(now, "now");
  }
}
