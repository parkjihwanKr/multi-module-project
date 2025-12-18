package com.memecommerce.order.port.factory;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.spec.OrderMessageSpec;

public interface OrderMessageFactoryV1 {
  OrderMessageSpec.Paid toOrderPaidMessageSpec(Order paidOrder);
  // OrderMessageSpec toOrderEventMessageSpec(Order paidOrder);
  OrderMessageSpec.Cancelled toOrderCancelledMessageSpec(
      Order updated, String reason);
}
