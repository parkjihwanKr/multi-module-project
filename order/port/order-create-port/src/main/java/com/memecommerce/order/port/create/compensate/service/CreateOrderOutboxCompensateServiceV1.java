package com.memecommerce.order.port.create.compensate.service;

import com.memecommerce.order.port.create.compensate.command.CreateOrderOutboxPrepareCompensateCommand;

public interface CreateOrderOutboxCompensateServiceV1 {
  void request(CreateOrderOutboxPrepareCompensateCommand command);
}
