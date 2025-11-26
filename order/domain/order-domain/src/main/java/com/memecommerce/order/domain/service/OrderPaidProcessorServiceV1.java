package com.memecommerce.order.domain.service;

import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;

public interface OrderPaidProcessorServiceV1 {
  void process(OrderPaidMessageSpec message);
}
