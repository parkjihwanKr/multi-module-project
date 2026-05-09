package com.memecommerce.order.infra.export;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryOutboundPortImplV1 implements OrderQueryOutboundPortV1 {
  private final OrderQueryRepositoryV1 orderQueryRepository;

  @Override
  public OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey) {
    Order order = findById(id);
    if (!order.getStatus().equals(OrderStatus.PREPARE))
      throw new OrderCustomException(OrderExceptionCode.STATUS_IS_NOT_PREPARE);
    return OrderSnapshot.from(order);
  }

  @Override
  public OrderSnapshot getById(String id) {
    Order order = findById(id);
    return OrderSnapshot.from(order);
  }

  private Order findById(String id){
    return orderQueryRepository.findById(id).orElseThrow(
        () -> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }
}
