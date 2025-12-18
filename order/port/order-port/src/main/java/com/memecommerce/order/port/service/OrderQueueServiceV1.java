package com.memecommerce.order.port.service;

import com.memecommerce.order.port.spec.OrderMessageSpec;

public interface OrderQueueServiceV1 {
  // void publish(OrderEventMessageSpec orderEventMessageSpec);
  void publish(OrderMessageSpec.Paid orderPaidMessageSpec);
  void publish(OrderMessageSpec.Cancelled orderCancelledMessageSpec);
}
