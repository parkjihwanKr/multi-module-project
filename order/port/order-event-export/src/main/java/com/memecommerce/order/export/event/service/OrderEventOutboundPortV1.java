package com.memecommerce.order.export.event.service;

import com.memecommerce.order.export.event.usecase.command.PutPaymentConfirmedOrderOutboxCommand;

public interface OrderEventOutboundPortV1 {
  void putPaymentConfirmedOutbox(PutPaymentConfirmedOrderOutboxCommand command);
}
