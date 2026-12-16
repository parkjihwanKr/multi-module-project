package com.memecommerce.inventory.port.consumer.event.service;

import com.memecommerce.inventory.port.consumer.event.usecase.message.InventoryOutboxMessage;

public interface InventoryOutboxConsumeProcessorServiceV1 {
  void consume(InventoryOutboxMessage message);
}
