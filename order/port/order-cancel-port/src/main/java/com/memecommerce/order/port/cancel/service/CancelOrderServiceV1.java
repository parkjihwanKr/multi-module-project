package com.memecommerce.order.port.cancel.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.cancel.usecase.command.CancelTxnCommand;

public interface CancelOrderServiceV1 {
  Order cancel(CancelTxnCommand command);
}
