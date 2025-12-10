package com.memecommerce.order.infra.factory;

import com.memecommerce.order.domain.converter.OrderCancelledMessageSpec;
import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import com.memecommerce.order.port.factory.OrderMessageFactoryV1;
import java.util.Objects;

public class OrderMessageFactoryImplV1 implements OrderMessageFactoryV1 {
  private static final String EVENT_TYPE_ORDER_REQUEST = "ORDER_REQUEST";

  private static final String EVENT_TYPE_ORDER_PAID = "ORDER_PAID";
  private static final String EVENT_TYPE_ORDER_CANCELLED = "ORDER_CANCELLED";
  @Override
  public OrderPaidMessageSpec toOrderPaidMessageSpec(Order paidOrder) {
    Objects.requireNonNull(paidOrder, "paidOrder");

    if (paidOrder.getStatus() != OrderStatus.PAID)
      throw new IllegalArgumentException(
          "PAID 상태의 주문만 OrderPaidMessageSpec 으로 변환할 수 있습니다. orderId="
              + paidOrder.getId() + ", status=" + paidOrder.getStatus());

    return OrderPaidMessageSpec.builder()
        .eventType(EVENT_TYPE_ORDER_PAID)
        .orderId(paidOrder.getId())
        .orderStatus(paidOrder.getStatus().name())
        .productId(paidOrder.getProductId())
        .price(paidOrder.getPrice())
        .totalPrice(paidOrder.getTotalPrice())
        .paidAt(paidOrder.getPaidAt())
        .createdAt(paidOrder.getCreatedAt())
        .updatedAt(paidOrder.getUpdatedAt())
        .build();
  }

  @Override
  public OrderEventMessageSpec toOrderEventMessageSpec(Order paidOrder) {
    Objects.requireNonNull(paidOrder, "paidOrder");

    if(OrderStatus.isAllowedPaid(paidOrder.getStatus()))
      throw new OrderCustomException(
          OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PAID,
          "PAID 상태의 주문만 OrderEventMessageSpec 으로 변환할 수 있습니다. orderId="
              + paidOrder.getId() + ", status=" + paidOrder.getStatus());

    return OrderEventMessageSpec.builder()
        .eventType(EVENT_TYPE_ORDER_REQUEST)
        .orderId(paidOrder.getId())
        .orderStatus(paidOrder.getStatus().name())
        .productId(paidOrder.getProductId())
        .price(paidOrder.getPrice())
        .totalPrice(paidOrder.getTotalPrice())
        .paidAt(paidOrder.getPaidAt())
        .createdAt(paidOrder.getCreatedAt())
        .updatedAt(paidOrder.getUpdatedAt())
        .build();
  }

  @Override
  public OrderCancelledMessageSpec toOrderCancelledMessageSpec(
      Order updated, String reason) {
    if(!OrderStatus.isPrepare(updated.getStatus()))
      throw new OrderCustomException(
          OrderExceptionCode.ALLOWED_PRODUCT_STATUS_PREPARE,
          " 상태의 주문만 OrderCancelledMessageSpec 으로 변환할 수 있습니다. orderId="
              + updated.getId() + ", status=" + updated.getStatus());

    return OrderCancelledMessageSpec.builder()
        .eventType(EVENT_TYPE_ORDER_CANCELLED)
        .orderId(updated.getId())
        .orderStatus(updated.getStatus().name())
        .productId(updated.getProductId())
        .reason(reason)
        .build();
  }
}
