package com.memecommerce.order.port.usecase.general.result;

import com.memecommerce.order.port.usecase.txn.result.CancelTxnResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelOrderResult {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;
  private final Instant expiresAt;

  public static CancelOrderResult from(CancelTxnResult cancelTxnResult){
    return CancelOrderResult.builder()
        .orderId(cancelTxnResult.getOrderId())
        .productId(cancelTxnResult.getProductId())
        .quantity(cancelTxnResult.getQuantity())
        .orderedSub(cancelTxnResult.getOrderedSub())
        .productOwnerSub(cancelTxnResult.getProductOwnerSub())
        .idempotencyKey(cancelTxnResult.getIdempotencyKey())
        .orderStatus(cancelTxnResult.getOrderStatus())
        .expiresAt(cancelTxnResult.getExpiresAt())
        .build();
  }
}
