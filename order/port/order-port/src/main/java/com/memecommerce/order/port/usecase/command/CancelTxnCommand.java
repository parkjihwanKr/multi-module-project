package com.memecommerce.order.port.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelTxnCommand {

  private final String id;
  private final String idempotencyKey;
  private final String productId;
  private final Long quantity;
  private final String orderedSub;
  private final String reason;

  public static CancelTxnCommand of(
      String id, String idempotencyKey, String productId, Long quantity, String orderedSub, String reason){
    return CancelTxnCommand.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .reason(reason).build();
  }
}
