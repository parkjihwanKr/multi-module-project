package com.memecommerce.order.port.usecase.general.result;

import com.memecommerce.order.domain.entity.Order;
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
  private final String expiresAt;

  public static CreateOrderResult from(Order order){
    return CreateOrderResult.builder()
        .orderId(order.getId())
        .productId(order.getProductId())
        .quantity(order.getQuantity())
        .orderedSub(order.getOrderedSub())
        .productOwnerSub(order.getProductOwnerSub())
        .idempotencyKey(order.getIdempotencyKey())
        .orderStatus(order.getStatus().getCode())
        .build();
  }
}
