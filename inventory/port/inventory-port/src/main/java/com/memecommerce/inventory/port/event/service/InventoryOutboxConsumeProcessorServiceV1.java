package com.memecommerce.inventory.port.event.service;

import com.memecommerce.inventory.port.event.usecase.message.InventoryOutboxMessage;

public interface InventoryOutboxConsumeProcessorServiceV1 {
  void consume(InventoryOutboxMessage message);
}
