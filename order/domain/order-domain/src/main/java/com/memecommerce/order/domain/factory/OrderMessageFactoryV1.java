package com.memecommerce.order.domain.factory;

import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.entity.Order;

public interface OrderMessageFactoryV1 {
  OrderPaidMessageSpec toOrderPaidMessageSpec(Order paidOrder);
  OrderEventMessageSpec toOrderEventMessageSpec(Order paidOrder);
}
