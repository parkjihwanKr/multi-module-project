package com.memecommerce.order.port.usecase.general.response;

import com.memecommerce.order.port.usecase.txn.result.PatchTxnResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchOrderResponse {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;
  private final Instant expiresAt;

  public static PatchOrderResponse from(PatchTxnResult patchTxnResult){
    return PatchOrderResponse.builder()
        .orderId(patchTxnResult.getOrderId())
        .productId(patchTxnResult.getProductId())
        .quantity(patchTxnResult.getQuantity())
        //.orderedSub(patchTxnResult.getOrderedSub())
        //.productOwnerSub(patchTxnResult.getProductOwnerSub())
        .idempotencyKey(patchTxnResult.getIdempotencyKey())
        .orderStatus(patchTxnResult.getOrderStatus())
        .expiresAt(patchTxnResult.getExpiresAt())
        .build();
  }
}
