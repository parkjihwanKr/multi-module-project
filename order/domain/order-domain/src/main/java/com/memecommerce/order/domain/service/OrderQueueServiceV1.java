package com.memecommerce.order.domain.service;

import com.memecommerce.order.domain.entity.Order;

public interface OrderQueueServiceV1 {
  void publishOrderPaid(Order order);
}
