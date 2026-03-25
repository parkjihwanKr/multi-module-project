package com.memecommerce.order.infra.export;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.snapshot.OrderSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCommandOutboundPortImplV1 implements OrderCommandOutboundPortV1 {
  private final OrderAtomicRepositoryV1 orderAtomicRepository;

  @Override
  public OrderSnapshot updateStatus(String orderId) {
    // 1) 주문 아이디 조회
    Order order = orderAtomicRepository.updatePaidStatus(orderId);

    // 2) 주문 스냅샷 반환
    return OrderSnapshot.from(order);
  }
}
