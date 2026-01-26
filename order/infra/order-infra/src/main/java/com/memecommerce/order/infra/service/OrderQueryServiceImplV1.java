package com.memecommerce.order.infra.service;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.repository.OrderCrudRepositoryV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryServiceImplV1 implements OrderQueryServiceV1 {

  private final OrderCrudRepositoryV1 orderCrudRepository;
  @Override
  public Optional<Order> findPrepareByProductIdAndSub(
      String productId, String orderedSub) {
    Optional<Order> orderOpt
        = orderCrudRepository.existingOrderOpt(productId, orderedSub);
    boolean b = orderOpt.isPresent()
        && orderOpt.get().getStatus().equals(OrderStatus.PREPARE);
    return b ? orderOpt : Optional.empty();
  }

  @Override
  public Order findByIdAndSub(String id, String sub){
    Order order = findById(id);
    if (!order.getOrderedSub().equals(sub))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDERED_SUB);
    return order;
  }

  @Override
  public Order findById(String id){
    return orderCrudRepository.findById(id).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }
}
