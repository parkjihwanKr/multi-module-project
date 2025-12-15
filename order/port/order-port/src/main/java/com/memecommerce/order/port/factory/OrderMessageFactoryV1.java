package com.memecommerce.order.port.factory;

import com.memecommerce.order.domain.converter.OrderCancelledMessageSpec;
import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.entity.Order;

public interface OrderMessageFactoryV1 {
  OrderPaidMessageSpec toOrderPaidMessageSpec(Order paidOrder);
  OrderEventMessageSpec toOrderEventMessageSpec(Order paidOrder);
  OrderCancelledMessageSpec toOrderCancelledMessageSpec(Order updated, String reason);
}
