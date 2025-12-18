package com.memecommerce.order.infra.service;

import com.memecommerce.order.port.adapter.ProductInventoryAdapterV1;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.spec.OrderMessageSpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class OrderPaidProcessorServiceImplV1 implements OrderPaidProcessorServiceV1 {

  private final ProductInventoryAdapterV1 inventoryPort;
  // private final OrderReadPort orderReadPort;    // 나중에 상태 재검증용
  // private final IdempotencyPort idempotencyPort; // 나중에 멱등 처리용

  @Override
  public void process(OrderMessageSpec.Paid message) {
    if (message == null)
      throw new IllegalArgumentException("message must not be null");
    if (message.getOrderId() == null || message.getProductId() == null)
      throw new IllegalArgumentException("orderId/productId must not be null");

    log.info("ORDER-PAID process start orderId={}, productId={}, qty={}",
        message.getOrderId(), message.getProductId(), message.getRequestQuantity());

    // (옵션) 주문 상태 재검증 예시
    // Order order = orderReadPort.findById(message.getOrderId());
    // if (!order.isPaid())
    //   log.warn("ORDER-PAID skip: order not PAID. orderId={}, status={}",
    //       order.getId(), order.getStatus());
    //   return;

    // 재고 감소 — 여기서 멱등성은 Inventory/Reservation 쪽 구현에 위임
    inventoryPort.decreaseStock(
        message.getProductId(),
        message.getRequestQuantity()
    );

    // notificationService.notifyOrderPaid(...);
    // idempotencyPort.recordIfFirstTime(...);

    log.info("ORDER-PAID process done orderId={}, productId={}",
        message.getOrderId(), message.getProductId());
  }
}
