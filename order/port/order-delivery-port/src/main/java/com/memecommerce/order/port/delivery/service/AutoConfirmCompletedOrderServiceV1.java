package com.memecommerce.order.port.delivery.service;

import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import com.memecommerce.order.port.delivery.usecase.result.AutoConfirmCompletedOrderResult;

public interface AutoConfirmCompletedOrderServiceV1 {
  AutoConfirmCompletedOrderResult confirm(AutoConfirmCompletedOrderCommand command);

  void confirmDueProducts();
}
