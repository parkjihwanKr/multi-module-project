package com.memecomerce.order.domain.service;

import com.memecomerce.order.domain.converter.OrderCreateSpec;
import com.memecomerce.order.domain.entity.Order;

public interface OrderServiceV1 {
  Order createOne(OrderCreateSpec spec);
}
