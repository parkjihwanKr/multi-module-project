package com.memecommerce.order.port.usecase.general.request;

import com.memecommerce.order.domain.spec.OrderSpec;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public final class CancelOrderRequest {
  private final String orderedSub;
  private final String id;
  private final String productId;
  private final String idempotencyKey;
  private final String paymentKey;
  private final Long quantity;
  private final String reason;
  private final String reasonCode;
  private final Long amount;
  // private final BigDecimal price;
  // private final String status;

  @Deprecated(since = "2026-01-24", forRemoval = true)
  public static OrderSpec.Cancel toCancelSpec(CancelOrderRequest command){
    return OrderSpec.Cancel.builder()
        .id(command.getId())
        .productId(command.getProductId())
        .idempotencyKey(command.getIdempotencyKey())
        .amount(command.getAmount())
        .orderedSub(command.getOrderedSub())
        .reason(command.getReason())
        .paymentKey(command.getPaymentKey())
        .reasonCode(command.getReasonCode())
        .build();
  }
}
