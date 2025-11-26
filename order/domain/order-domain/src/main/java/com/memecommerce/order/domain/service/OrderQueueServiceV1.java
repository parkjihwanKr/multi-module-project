package com.memecommerce.order.domain.service;

import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;

public interface OrderQueueServiceV1 {
  void publish(OrderPaidMessageSpec orderPaidMessageSpec);
}
