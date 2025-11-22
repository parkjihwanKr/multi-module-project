package com.memecommerce.order.domain.service;

import com.memecommerce.order.domain.converter.OrderCreateSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.domain.repository.OrderRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderServiceImplV1 implements OrderServiceV1{
  private final OrderFactory orderFactory;
  private final OrderRepositoryV1 orderRepository;

  @Override
  public Order createOne(OrderCreateSpec spec) {
    Order order = orderFactory.from(spec);
    orderRepository.createOne(order);
    return order;
  }

  @Override
  public Order findById(String id) {
    return orderRepository.findById(id).orElseThrow(
        ()-> new IllegalArgumentException("해당 아이디와 일치하는 주문이 없습니다.")
    );
  }
}
