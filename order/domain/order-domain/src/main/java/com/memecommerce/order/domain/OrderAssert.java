package com.memecommerce.order.domain;

import com.memecommerce.common.domain.DomainAssert;
import com.memecommerce.order.domain.entity.OrderStatus;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

public final class OrderAssert {
  private OrderAssert() {}

  private static final String PREPARE_PREFIX = "PREPARE";
  private static final String REFUNDING_PREFIX = "REFUNDING";

  public static String normalizeStatusOrNull(String rawStatus) {
    if (rawStatus == null) return null;

    String trimmed = rawStatus.trim();
    if (trimmed.isEmpty()) return null;

    return OrderStatus.findByCodeOrName(trimmed)
        .map(OrderStatus::getCode)
        .orElseThrow(
            () ->
                new OrderCustomException(
                    OrderExceptionCode.INVALID_STATUS, "invalid status: " + rawStatus));
  }

  public static String requireIdempotencyKey(String fieldName, String rawIdempotencyKey) {
    return DomainAssert.requireNonBlank(fieldName, rawIdempotencyKey).trim();
  }

  public static void assertPrepareIdempotencyKey(String idemKey) {
    assertIdempotencyKeyPrefix(
        idemKey, PREPARE_PREFIX, OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
  }

  public static String normalizePrepareIdempotencyKey(String rawIdempotencyKey) {
    String idempotencyKey =
        DomainAssert.requireNonBlank("idempotencyKey", rawIdempotencyKey).trim();
    if (idempotencyKey.startsWith(PREPARE_PREFIX + "#")) {
      assertPrepareIdempotencyKey(idempotencyKey);
      return idempotencyKey;
    }
    if (hasProcessPrefix(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
    return PREPARE_PREFIX + "#" + idempotencyKey;
  }

  public static void assertRefundingIdempotencyKey(String idemKey) {
    assertIdempotencyKeyPrefix(
        idemKey, REFUNDING_PREFIX, OrderExceptionCode.NOT_ALLOWED_TO_REFUND_STATUS);
  }

  /** HTTP 요청에서 받은 환불 멱등 키를 내부 처리 키로 정규화한다. client는 원본 키만 전달하고, 프로세스 접두어는 서버가 소유한다. */
  public static String normalizeRefundingIdempotencyKey(String rawIdempotencyKey) {
    String idempotencyKey =
        DomainAssert.requireNonBlank("idempotencyKey", rawIdempotencyKey).trim();
    if (idempotencyKey.startsWith(REFUNDING_PREFIX + "#")) {
      assertRefundingIdempotencyKey(idempotencyKey);
      return idempotencyKey;
    }
    if (hasProcessPrefix(idempotencyKey)) {
      throw new OrderCustomException(OrderExceptionCode.NOT_MATCH_IDEMPOTENCY_KEY);
    }
    return REFUNDING_PREFIX + "#" + idempotencyKey;
  }

  public static void assertPositiveQuantity(long quantity) {
    if (quantity <= 0L) {
      throw new OrderCustomException(OrderExceptionCode.QUANTITY_IS_POSITIVE);
    }
  }

  public static Long requirePositiveQuantity(String fieldName, Long quantity) {
    DomainAssert.requireNonNull(fieldName, quantity);
    assertPositiveQuantity(quantity);
    return quantity;
  }

  public static long requirePositiveQuantity(long quantity) {
    assertPositiveQuantity(quantity);
    return quantity;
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

  private static boolean hasProcessPrefix(String idempotencyKey) {
    int hashIndex = idempotencyKey.indexOf('#');
    int colonIndex = idempotencyKey.indexOf(':');

    if (hashIndex > 0) {
      return true;
    }
    return colonIndex > 0;
  }
}
