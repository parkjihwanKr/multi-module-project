package com.memecommerce.order.port.usecase.general.result;

import com.memecommerce.order.port.usecase.txn.result.CreateTxnResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateOrderResult {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;
  private final Instant expiresAt;

  public static CreateOrderResult from(CreateTxnResult createTxnResult){
    return CreateOrderResult.builder()
        .orderId(createTxnResult.getOrderId())
        .productId(createTxnResult.getProductId())
        .quantity(createTxnResult.getQuantity())
        .orderedSub(createTxnResult.getOrderedSub())
        .productOwnerSub(createTxnResult.getProductOwnerSub())
        .idempotencyKey(createTxnResult.getIdempotencyKey())
        .orderStatus(createTxnResult.getOrderStatus())
        .expiresAt(createTxnResult.getExpiresAt())
        .build();
  }
}
