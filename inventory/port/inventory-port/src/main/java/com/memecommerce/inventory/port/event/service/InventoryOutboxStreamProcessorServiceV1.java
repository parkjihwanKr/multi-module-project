package com.memecommerce.inventory.port.event.service;

import com.memecommerce.inventory.port.event.usecase.message.InventoryOutboxMessage;
import java.util.List;

public interface InventoryOutboxStreamProcessorServiceV1 {
  void publishToQueue(List<InventoryOutboxMessage> messages);
}
