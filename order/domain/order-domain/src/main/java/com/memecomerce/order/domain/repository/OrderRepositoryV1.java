package com.memecomerce.order.domain.repository;

import com.memecomerce.order.domain.entity.Order;

public interface OrderRepositoryV1 {
  void createOne(Order order);
}
