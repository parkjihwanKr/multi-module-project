package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.converter.OrderCancelledMessageSpec;
import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;

public interface OrderQueueServiceV1 {
  void publish(OrderEventMessageSpec orderEventMessageSpec);
  void publish(OrderPaidMessageSpec orderPaidMessageSpec);
  void publish(OrderCancelledMessageSpec orderCancelledMessageSpec);
}
