package com.memecommerce.order.port.service;

import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;

public interface OrderPaidProcessorServiceV1 {
  void process(OrderPaidMessageSpec message);
}
