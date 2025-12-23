package com.memecommerce.order.infra.factory;

import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.factory.OrderMessageFactoryV1;
import com.memecommerce.order.port.spec.OrderMessageSpec;
import java.util.Objects;

public class OrderMessageFactoryImplV1 implements OrderMessageFactoryV1 {
  private static final String EVENT_TYPE_ORDER_REQUEST = "ORDER_REQUEST";

  private static final String EVENT_TYPE_ORDER_PAID = "ORDER_PAID";
  private static final String EVENT_TYPE_ORDER_CANCELLED = "ORDER_CANCELLED";
  @Override
  public OrderMessageSpec.Paid toOrderPaidMessageSpec(Order paidOrder) {
    Objects.requireNonNull(paidOrder, "paidOrder");

    if (paidOrder.getStatus() != OrderStatus.PAID)
      throw new IllegalArgumentException(
          "PAID 상태의 주문만 OrderPaidMessageSpec 으로 변환할 수 있습니다. orderId="
              + paidOrder.getId() + ", status=" + paidOrder.getStatus());

    return OrderMessageSpec.Paid.builder()
        .eventType(EVENT_TYPE_ORDER_PAID)
        .orderId(paidOrder.getId())
        .orderStatus(paidOrder.getStatus().name())
        .productId(paidOrder.getProductId())
        .requestQuantity(paidOrder.getQuantity())
        .totalPrice(paidOrder.getTotalPrice())
        .price(paidOrder.getPrice())
        .paidAt(paidOrder.getPaidAt())
        .createdAt(paidOrder.getCreatedAt())
        .updatedAt(paidOrder.getUpdatedAt())
        .build();
  }

  @Override
  public OrderMessageSpec.Cancelled toOrderCancelledMessageSpec(
      Order updated, String reason) {
    if(!OrderStatus.isPrepare(updated.getStatus()))
      throw new OrderCustomException(
          OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE,
          " 상태의 주문만 OrderCancelledMessageSpec 으로 변환할 수 있습니다. orderId="
              + updated.getId() + ", status=" + updated.getStatus());

    return OrderMessageSpec.Cancelled.builder()
        .eventType(EVENT_TYPE_ORDER_CANCELLED)
        .orderId(updated.getId())
        .orderStatus(updated.getStatus().name())
        .productId(updated.getProductId())
        .reason(reason)
        .build();
  }
}
