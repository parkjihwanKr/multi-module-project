package com.memecommerce.inventory.port.stream.event.usecase.message;

public record InventoryStockChangedMessage(String eventId, String inventoryId, long occurredAt) {
  public InventoryStockChangedMessage {
    if (eventId == null || eventId.isBlank() || inventoryId == null || inventoryId.isBlank())
      throw new IllegalArgumentException("재고 변경 이벤트 식별자는 필수입니다.");
  }
}
