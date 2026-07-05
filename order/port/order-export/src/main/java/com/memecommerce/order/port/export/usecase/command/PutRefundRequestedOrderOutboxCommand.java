package com.memecommerce.order.port.export.usecase.command;

import com.memecommerce.order.domain.OrderAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PutRefundRequestedOrderOutboxCommand {
  private static final String REFUNDING_PREFIX = "REFUNDING#";

  private final String targetType;
  private final String targetId;
  private final String orderedSub;
  private final String idempotencyKey;
  private final String reasonCode;

  @Builder
  private PutRefundRequestedOrderOutboxCommand(
      String targetType,
      String targetId,
      String orderedSub,
      String idempotencyKey,
      String reasonCode) {
    this.targetType = requireNonBlank("targetType", targetType);
    this.targetId = requireNonBlank("targetId", targetId);
    this.orderedSub = requireNonBlank("orderedSub", orderedSub);
    this.idempotencyKey = normalizeRefundIdempotencyKey(idempotencyKey);
    this.reasonCode = requireNonBlank("reasonCode", reasonCode);
  }

  public static PutRefundRequestedOrderOutboxCommand of(
      String targetType,
      String targetId,
      String orderedSub,
      String idempotencyKey,
      String reasonCode) {
    return PutRefundRequestedOrderOutboxCommand.builder()
        .targetType(targetType)
        .targetId(targetId)
        .orderedSub(orderedSub)
        .idempotencyKey(idempotencyKey)
        .reasonCode(reasonCode)
        .build();
  }

  private static String normalizeRefundIdempotencyKey(String rawIdempotencyKey) {
    String value = requireNonBlank("idempotencyKey", rawIdempotencyKey).trim();
    if (value.startsWith(REFUNDING_PREFIX)) {
      OrderAssert.assertRefundingIdempotencyKey(value);
      return value;
    }
    if (value.contains("#") || value.contains(":")) {
      OrderAssert.assertRefundingIdempotencyKey(value);
    }
    return REFUNDING_PREFIX + value;
  }

  private static String requireNonBlank(String fieldName, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(fieldName + " must not be blank");
    }
    return value;
  }
}
