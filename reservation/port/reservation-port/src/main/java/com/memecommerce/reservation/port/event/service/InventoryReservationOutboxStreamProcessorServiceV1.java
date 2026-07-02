package com.memecommerce.reservation.port.event.service;

import com.memecommerce.reservation.port.event.usecase.message.InventoryReservationOutboxMessage;
import java.util.List;

public interface InventoryReservationOutboxStreamProcessorServiceV1 {
  void publishToQueue(List<InventoryReservationOutboxMessage> messages);
  void consume(InventoryReservationOutboxMessage message);
}
