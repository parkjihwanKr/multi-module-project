package com.memecommerce.payment.port.usecase.snapshot;

import com.memecommerce.common.contract.ValidationAssert;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PaymentConfirmTargetSnapshot {
  private final String id;
  private final String targetType;
  private final String itemTargetId;
  private final String idempotencyKey;
  private final BigDecimal amount;
  private final Long quantity;
  private final String status;
  private final String payerSub;

  @Builder
  private PaymentConfirmTargetSnapshot(
      String id,
      String targetType,
      String itemTargetId,
      String idempotencyKey,
      BigDecimal amount,
      Long quantity,
      String status,
      String payerSub) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.targetType = ValidationAssert.requireNonBlank("targetType", targetType);
    this.itemTargetId = ValidationAssert.requireNonBlank("itemTargetId", itemTargetId);
    this.idempotencyKey = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
    this.amount = ValidationAssert.requirePositive("amount", amount);
    this.quantity = ValidationAssert.requirePositive("quantity", quantity);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.payerSub = ValidationAssert.requireNonBlank("payerSub", payerSub);
  }

  public static PaymentConfirmTargetSnapshot of(
      String id,
      String targetType,
      String itemTargetId,
      String idempotencyKey,
      BigDecimal amount,
      Long quantity,
      String status,
      String payerSub) {
    return PaymentConfirmTargetSnapshot.builder()
        .id(id)
        .targetType(targetType)
        .itemTargetId(itemTargetId)
        .idempotencyKey(idempotencyKey)
        .amount(amount)
        .quantity(quantity)
        .status(status)
        .payerSub(payerSub)
        .build();
  }
}
