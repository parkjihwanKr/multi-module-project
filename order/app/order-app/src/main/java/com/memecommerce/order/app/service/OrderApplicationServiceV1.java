package com.memecommerce.order.app.service;

import com.memecommerce.order.app.usecase.CancelOrderCommand;
import com.memecommerce.order.app.usecase.CreateOrderCommand;
import com.memecommerce.order.app.usecase.PrepareOrderCommand;
import com.memecommerce.order.app.usecase.PrepareOrderResult;
import com.memecommerce.order.domain.entity.Order;

public interface OrderApplicationServiceV1 {
  PrepareOrderResult prepareOrder(PrepareOrderCommand command);
  Order create(CreateOrderCommand command);
  Order cancel(CancelOrderCommand command);
}
