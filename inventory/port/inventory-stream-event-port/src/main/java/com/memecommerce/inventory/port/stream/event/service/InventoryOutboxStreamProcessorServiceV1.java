package com.memecommerce.inventory.port.stream.event.service;

import com.memecommerce.inventory.port.stream.event.usecase.message.InventoryOutboxMessage;
import java.util.List;

public interface InventoryOutboxStreamProcessorServiceV1 {
  default void recordStockChanges(List<com.memecommerce.inventory.port.stream.event.usecase.message.InventoryStockChangedMessage> messages) {
    if (!messages.isEmpty()) throw new IllegalStateException("재고 변경 Outbox 저장이 구성되지 않았습니다.");
  }
  void publishToQueue(List<InventoryOutboxMessage> messages);
}
