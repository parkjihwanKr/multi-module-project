package com.memecommerce.order.port.usecase.txn.command;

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
  private final String reasonCode;

  @Builder
  private CancelTxnCommand(
      String id, String idempotencyKey, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    this.id = id;
    this.idempotencyKey = idempotencyKey;
    this.productId = productId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.reason = reason;
    this.reasonCode = reasonCode;
  }

  public static CancelTxnCommand of(
      String id, String idempotencyKey, String productId,
      Long quantity, String orderedSub, String reason, String reasonCode){
    return CancelTxnCommand.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .productId(productId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .reason(reason)
        .reasonCode(reasonCode)
        .build();
  }
}
