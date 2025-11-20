package com.memecomerce.order.domain.service;

import com.memecomerce.order.domain.converter.OrderCreateSpec;
import com.memecomerce.order.domain.entity.Order;
import com.memecomerce.order.domain.factory.OrderFactory;
import com.memecomerce.order.domain.repository.OrderRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderServiceImplV1 implements OrderServiceV1{
  private final OrderFactory orderFactory;
  private final OrderRepositoryV1 orderRepository;

  @Override
  public Order createOne(OrderCreateSpec spec) {
    Order order = OrderFactory.from(spec);
    orderRepository.createOne(order);
    return order;
  }
}
