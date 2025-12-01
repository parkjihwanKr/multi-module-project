package com.memecommerce.order.domain.service;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.converter.OrderPaymentSpec;
import com.memecommerce.order.domain.entity.Order;

public interface OrderServiceV1 {
  Order prepare();
  Order createOne(OrderCreateSpec spec);
  Order findById(String id);
  void markPaid(OrderPaymentSpec orderPaymentSpec);
}
