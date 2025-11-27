package com.memecommerce.infra.order.factory;

import com.memecommerce.order.domain.converter.OrderEventMessageSpec;
import com.memecommerce.order.domain.converter.OrderPaidMessageSpec;
import com.memecommerce.order.domain.entity.Order;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.factory.OrderMessageFactoryV1;
import java.util.Objects;

public class OrderMessageFactoryImplV1 implements OrderMessageFactoryV1 {
  private static final String EVENT_TYPE_ORDER_REQUEST = "ORDER_REQUEST";

  private static final String EVENT_TYPE_ORDER_PAID = "ORDER_PAID";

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
      throw new IllegalArgumentException(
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
}
