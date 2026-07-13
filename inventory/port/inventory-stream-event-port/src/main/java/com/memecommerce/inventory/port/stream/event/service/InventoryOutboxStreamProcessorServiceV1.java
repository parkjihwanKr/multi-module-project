package com.memecommerce.inventory.port.stream.event.service;

import com.memecommerce.inventory.port.stream.event.usecase.message.InventoryOutboxMessage;
import java.util.List;

public interface InventoryOutboxStreamProcessorServiceV1 {
  void publishToQueue(List<InventoryOutboxMessage> messages);
}
