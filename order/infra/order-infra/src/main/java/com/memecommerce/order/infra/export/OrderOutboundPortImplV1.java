package com.memecommerce.order.infra.export;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.export.OrderOutboundPortV1;
import com.memecommerce.order.port.export.snapshot.OrderSnapshot;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderOutboundPortImplV1 implements OrderOutboundPortV1 {
  private final OrderRepositoryV1 orderRepository;

  @Override
  public OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey) {
    Order order = orderRepository.findByIdempotencyKey(idempotencyKey).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
    if(!order.getId().equals(id))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    return OrderSnapshot.of(
        order.getId(), order.getIdempotencyKey(),
        order.getProductId(), order.getQuantity());
  }
}
