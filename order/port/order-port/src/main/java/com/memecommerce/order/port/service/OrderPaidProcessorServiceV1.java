package com.memecommerce.order.port.service;

import com.memecommerce.order.port.spec.OrderMessageSpec;

public interface OrderPaidProcessorServiceV1 {
  void process(OrderMessageSpec.Paid message);
}
