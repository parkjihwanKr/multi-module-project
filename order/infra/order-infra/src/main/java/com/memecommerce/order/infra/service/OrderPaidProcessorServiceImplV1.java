package com.memecommerce.order.infra.service;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.infra.exception.OrderQueuePublishException;
import com.memecommerce.order.port.service.OrderPaidProcessorServiceV1;
import com.memecommerce.order.port.spec.OrderMessageSpec;
import com.memecommerce.product.port.service.ProductServiceV1;
import com.memecommerce.reservation.port.service.InventoryReservationServiceV1;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RequiredArgsConstructor
public class OrderPaidProcessorServiceImplV1 implements OrderPaidProcessorServiceV1 {

  private final ProductServiceV1 productService;
  private final InventoryReservationServiceV1 reservationService;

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

    try {
      reservationService.findByOrderIdHeldStatus(message.getOrderId());
      productService.decreaseStock(
          message.getProductId(), message.getRequestQuantity());
    } catch (IllegalStateException ise) {
      // 임시 ise exception throw 대응
      log.warn("error message : {}",ise.getMessage());
      throw new OrderCustomException(OrderExceptionCode.STOCK_LOCK);
    }

    log.info("ORDER-PAID process done orderId={}, productId={}",
        message.getOrderId(), message.getProductId());
  }
}
