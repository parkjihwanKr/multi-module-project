package com.memecommerce.inventory.port.event.export.service;

import com.memecommerce.inventory.port.event.export.command.CompensatePrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.ConfirmPaymentInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.PrepareInventoryEventCommand;
import com.memecommerce.inventory.port.event.export.command.RefundInventoryEventCommand;

public interface InventoryOutboxOutboundPortV1 {
  void prepare(PrepareInventoryEventCommand command);
  void confirmPayment(ConfirmPaymentInventoryEventCommand command);
  void compensatePrepare(CompensatePrepareInventoryEventCommand command);
  void refund(RefundInventoryEventCommand command);
}
