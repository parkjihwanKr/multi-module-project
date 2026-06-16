package com.memecommerce.order.infra.export;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.usecase.snapshot.OrderSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderCommandOutboundPortImplV1 implements OrderCommandOutboundPortV1 {
  private final OrderAtomicRepositoryV1 orderAtomicRepository;

  @Override
  public OrderSnapshot markPaid(String orderId) {
    Order order = orderAtomicRepository.markPaidIfAwaitingPayment(orderId);
    return OrderSnapshot.from(order);
  }
}
