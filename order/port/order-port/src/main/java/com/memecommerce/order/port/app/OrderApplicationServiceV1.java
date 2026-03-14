package com.memecommerce.order.port.app;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.usecase.general.request.CancelOrderRequest;
import com.memecommerce.order.port.usecase.general.command.CreateOrderCommand;
import com.memecommerce.order.port.usecase.general.request.PrepareOrderRequest;
import com.memecommerce.order.port.usecase.general.response.PrepareOrderResponse;

public interface OrderApplicationServiceV1 {
  PrepareOrderResponse prepareOrder(PrepareOrderRequest command);
  Order create(CreateOrderCommand command);
  Order cancel(CancelOrderRequest command);
}
