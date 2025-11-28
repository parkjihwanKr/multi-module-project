package com.memecommerce.infra.order.service;

import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.port.InventoryPortV1;
import com.memecommerce.order.domain.service.OrderPaidProcessorServiceV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class OrderPaidProcessorServiceImplV1 implements OrderPaidProcessorServiceV1 {

  private final InventoryPortV1 inventoryPort;
  // private final NotificationService notificationService;

  @Override
  public void process(OrderPaidMessageSpec message) {
    // 여기서 재고 감소, 통계, 알림 발송 등 실제 후속 처리
    inventoryPort.decreaseStock(
        message.getProductId(), message.getRequestQuantity());
    // notificationService.notifyOrderPaid(...);

    // Idempotency 체크
  }
}
