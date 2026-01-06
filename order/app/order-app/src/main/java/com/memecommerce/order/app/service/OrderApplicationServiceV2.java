package com.memecommerce.order.app.service;

import com.memecommerce.order.app.usecase.command.CancelOrderCommand;
import com.memecommerce.order.app.usecase.command.CreateOrderCommand;
import com.memecommerce.order.app.usecase.command.PrepareOrderCommand;
import com.memecommerce.order.app.usecase.result.CreateOrderResult;
import com.memecommerce.order.app.usecase.result.PrepareOrderResult;
import com.memecommerce.order.domain.entity.Order;

public interface OrderApplicationServiceV2 {
  PrepareOrderResult prepareOrder(PrepareOrderCommand command);
  CreateOrderResult create(CreateOrderCommand command);
  Order cancel(CancelOrderCommand command);
}
