package com.memecommerce.payment.port.export.usecase.command;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RequestRefundPaymentCommand {
  private final String targetType;
  private final String targetId;
  private final String cancelReason;
  private final String idempotencyKey;
  private final String requestedBy;

  @Builder
  private RequestRefundPaymentCommand(
      String targetType,
      String targetId,
      String cancelReason,
      String idempotencyKey,
      String requestedBy) {
    requireNonBlank("targetType", targetType);
    requireNonBlank("targetId", targetId);
    requireNonBlank("cancelReason", cancelReason);
    requireNonBlank("idempotencyKey", idempotencyKey);
    requireNonBlank("requestedBy", requestedBy);
    this.targetType = targetType;
    this.targetId = targetId;
    this.cancelReason = cancelReason;
    this.idempotencyKey = idempotencyKey;
    this.requestedBy = requestedBy;
  }

  public static RequestRefundPaymentCommand of(
      String targetType,
      String targetId,
      String cancelReason,
      String idempotencyKey,
      String requestedBy) {
    return RequestRefundPaymentCommand.builder()
        .targetType(targetType)
        .targetId(targetId)
        .cancelReason(cancelReason)
        .idempotencyKey(idempotencyKey)
        .requestedBy(requestedBy)
        .build();
  }

  private static void requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
  }
}
