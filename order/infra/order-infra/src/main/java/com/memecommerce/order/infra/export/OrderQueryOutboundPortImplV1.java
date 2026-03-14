package com.memecommerce.order.infra.export;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.repository.OrderCrudRepositoryV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderQueryOutboundPortImplV1 implements OrderQueryOutboundPortV1 {
  private final OrderCrudRepositoryV1 orderCrudRepository;
  private final OrderAtomicRepositoryV1 orderAtomicRepository;

  @Override
  public OrderSnapshot findByIdAndValidIdempotencyKey(String id, String idempotencyKey) {
    Order order = findByIdempotencyKey(idempotencyKey);
    if(!order.getId().equals(id))
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_ORDER_ID);
    if (!order.getStatus().equals(OrderStatus.PREPARE))
      throw new OrderCustomException(OrderExceptionCode.STATUS_IS_NOT_PREPARE);
    return OrderSnapshot.of(
        order.getId(), order.getIdempotencyKey(), order.getPrice(),
        order.getProductId(), order.getQuantity(), order.getStatus().getCode());
  }

  @Override
  public OrderSnapshot updateStatus(String orderId) {
    // 1) 주문 아이디 조회
    Order order = orderAtomicRepository.updatePaidStatus(orderId);

    // 2) 주문 스냅샷 반환
    return OrderSnapshot.from(order);
  }

  private Order findById(String id){
    return orderCrudRepository.findById(id).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }

  private Order findByIdempotencyKey(String idempotencyKey){
    return orderCrudRepository.findByIdempotencyKey(idempotencyKey).orElseThrow(
        ()-> new OrderCustomException(OrderExceptionCode.NOT_FOUND));
  }
}
