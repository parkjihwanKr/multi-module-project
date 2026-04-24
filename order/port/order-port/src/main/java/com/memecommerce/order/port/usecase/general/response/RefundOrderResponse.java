package com.memecommerce.order.port.usecase.general.response;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.Order;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class RefundOrderResponse {
  private final String orderId;
  private final String outboxId;
  private final String productId;
  private final String idempotencyKey;
  private final String status;

  public static RefundOrderResponse from(Order order) {
    DomainAssert.requireNonNull("order", order);

    return RefundOrderResponse.builder()
        .orderId(order.getId())
        .outboxId(null)
        .productId(order.getProductId())
        .idempotencyKey(order.getIdempotencyKey())
        .status(order.getStatus() == null ? null : order.getStatus().getCode())
        .build();
  }

  public static RefundOrderResponse from() {
    return RefundOrderResponse.builder().build();
  }
}
