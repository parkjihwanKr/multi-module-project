package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.command.CancelOrderCommand;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.command.PrepareOrderCommand;
import com.memecommerce.order.port.usecase.general.result.PrepareOrderResult;

public interface OrderApplicationServiceV1 {
  PrepareOrderResult prepareOrder(PrepareOrderCommand command);
  Order create(CreateOrderCommand command);
  Order cancel(CancelOrderCommand command);
}
