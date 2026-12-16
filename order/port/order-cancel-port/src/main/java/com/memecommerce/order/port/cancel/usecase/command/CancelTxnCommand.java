package com.memecommerce.order.port.cancel.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CancelTxnCommand {

  private final String id;
  private final String idempotencyKey;
  private final Long expectedVer;
  private final String targetId;
  private final Long quantity;
  private final String orderedSub;
  private final String reason;
  private final String reasonCode;
  private final String sellerSub;

  @Builder
  private CancelTxnCommand(
      String id,
      String idempotencyKey,
      Long expectedVer,
      String targetId,
      Long quantity,
      String orderedSub,
      String reason,
      String reasonCode,
      String sellerSub) {
    this.id = id;
    this.idempotencyKey = idempotencyKey;
    this.expectedVer = expectedVer;
    this.targetId = targetId;
    this.quantity = quantity;
    this.orderedSub = orderedSub;
    this.reason = reason;
    this.reasonCode = reasonCode;
    this.sellerSub = sellerSub;
  }

  public static CancelTxnCommand of(
      String id,
      String idempotencyKey,
      String targetId,
      Long quantity,
      String orderedSub,
      String reason,
      String reasonCode) {
    return of(id, idempotencyKey, null, targetId, quantity, orderedSub, reason, reasonCode);
  }

  public static CancelTxnCommand of(
      String id,
      String idempotencyKey,
      Long expectedVer,
      String targetId,
      Long quantity,
      String orderedSub,
      String reason,
      String reasonCode) {
    return CancelTxnCommand.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .expectedVer(expectedVer)
        .targetId(targetId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .reason(reason)
        .reasonCode(reasonCode)
        .build();
  }

  public static CancelTxnCommand sellerCancel(
      String id,
      String idempotencyKey,
      Long expectedVer,
      String targetId,
      Long quantity,
      String orderedSub,
      String sellerSub,
      String reason,
      String reasonCode) {
    return CancelTxnCommand.builder()
        .id(id)
        .idempotencyKey(idempotencyKey)
        .expectedVer(expectedVer)
        .targetId(targetId)
        .quantity(quantity)
        .orderedSub(orderedSub)
        .sellerSub(sellerSub)
        .reason(reason)
        .reasonCode(reasonCode)
        .build();
  }
}
