package com.memecommerce.order.domain;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

public final class OrderAssert {
  private OrderAssert() {}

  public static String normalizeStatusOrNull(String rawStatus) {
    if (rawStatus == null) return null;

    String trimmed = rawStatus.trim();
    if (trimmed.isEmpty()) return null;

    return OrderStatus.findByCodeOrName(trimmed)
        .map(OrderStatus::getCode)
        .orElseThrow(
            () -> new OrderCustomException(
                OrderExceptionCode.INVALID_STATUS, "invalid status: " + rawStatus));
  }

  public static void assertPrepareIdempotencyKey(String idemKey) {
    assertIdempotencyKeyPrefix(idemKey, "PREPARE", OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
  }

  public static String normalizePrepareIdempotencyKey(String rawIdempotencyKey) {
    String idempotencyKey = DomainAssert.requireNonBlank("idempotencyKey", rawIdempotencyKey);
    return idempotencyKey.startsWith("PREPARE#")
        ? idempotencyKey
        : "PREPARE#" + idempotencyKey;
  }

  public static void assertRefundingIdempotencyKey(String idemKey) {
    assertIdempotencyKeyPrefix(
        idemKey, "REFUNDING", OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
  }

  public static void assertPositiveQuantity(long quantity) {
    if (quantity <= 0L) {
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
    }
  }

  public static void assertMatchedIdempotencyKey(
      String actualIdempotencyKey, String requestIdempotencyKey) {
    if (actualIdempotencyKey == null
        || requestIdempotencyKey == null
        || !actualIdempotencyKey.equals(requestIdempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
  }

  private static void assertIdempotencyKeyPrefix(
      String idemKey, String expectedPrefix, OrderExceptionCode exceptionCode) {
    if (idemKey == null || idemKey.isBlank()) {
      throw new OrderCustomException(exceptionCode);
    }

    int separatorIndex = idemKey.indexOf('#');
    if (separatorIndex <= 0) {
      throw new OrderCustomException(exceptionCode);
    }

    String prefix = idemKey.substring(0, separatorIndex);
    String suffix = idemKey.substring(separatorIndex + 1);

    if (!expectedPrefix.equals(prefix) || suffix.isBlank()) {
      throw new OrderCustomException(exceptionCode);
    }
  }
}
