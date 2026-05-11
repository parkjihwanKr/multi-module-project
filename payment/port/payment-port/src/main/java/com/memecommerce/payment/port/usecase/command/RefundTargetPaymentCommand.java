package com.memecommerce.payment.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefundTargetPaymentCommand {

  private final String targetType;
  private final String targetId;
  private final String cancelReason;
  private final String idempotencyKey;
  
  @Builder
  private RefundTargetPaymentCommand(
      String targetType, String targetId, String cancelReason, String idempotencyKey){
    this.targetType 
        = ValidationAssert.requireNonBlank("targetType", targetType);
    this.targetId 
        = ValidationAssert.requireNonBlank("targetId", targetId);
    this.cancelReason 
        = ValidationAssert.requireNonBlank("cancelReason", cancelReason);
    this.idempotencyKey 
        = ValidationAssert.requireNonBlank("idempotencyKey", idempotencyKey);
  }
  
  public static RefundTargetPaymentCommand of(
      String targetType, String targetId, String cancelReason, String idempotencyKey){
    return RefundTargetPaymentCommand.builder()
        .targetType(targetType)
        .targetId(targetId)
        .cancelReason(cancelReason)
        .idempotencyKey(idempotencyKey)
        .build();
  }
}
