package com.memecommerce.order.domain.repository;

import com.memecommerce.order.domain.entity.Order;

public interface OrderRepositoryV1 {
  void createOne(Order order);
}
