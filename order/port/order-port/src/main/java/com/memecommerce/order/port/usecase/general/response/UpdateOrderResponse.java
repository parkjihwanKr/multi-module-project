package com.memecommerce.order.port.usecase.general.response;

import com.memecommerce.order.port.usecase.txn.result.UpdateTxnResult;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateOrderResponse {
  private final String orderId;
  private final String productId;
  private final Long quantity;
  private final String productOwnerSub;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String orderStatus;
  private final Instant expiresAt;

  public static UpdateOrderResponse from(UpdateTxnResult updateTxnResult){
    return UpdateOrderResponse.builder()
        .orderId(updateTxnResult.getOrderId())
        .productId(updateTxnResult.getProductId())
        .quantity(updateTxnResult.getQuantity())
        //.orderedSub(updateTxnResult.getOrderedSub())
        //.productOwnerSub(updateTxnResult.getProductOwnerSub())
        .idempotencyKey(updateTxnResult.getIdempotencyKey())
        .orderStatus(updateTxnResult.getOrderStatus())
        .expiresAt(updateTxnResult.getExpiresAt())
        .build();
  }
}
