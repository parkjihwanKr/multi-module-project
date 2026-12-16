package com.memecommerce.order.app.prepare.policy;

import static org.junit.jupiter.api.Assertions.*;

import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class OrderQueueRetryPolicyTest {
  @ParameterizedTest
  @EnumSource(
      value = OrderExceptionCode.class,
      names = {
        "OUT_OF_STOCK",
        "BURST_ORDER_LIMIT_EXCEEDED",
        "LINE_ITEM_CHANGED",
        "ORDER_IS_NOT_ON_SALE"
      })
  void terminalBusinessConflictIsNotRetried(OrderExceptionCode code) {
    var exception = new OrderCustomException(code);
    assertEquals(409, exception.getStatus());
    assertFalse(OrderQueueRetryPolicy.isRetryable(exception));
  }

  @Test
  void transientWriteConflictIsRetried() {
    assertTrue(
        OrderQueueRetryPolicy.isRetryable(new OrderCustomException(OrderExceptionCode.CONFLICT)));
  }

  @Test
  void infrastructureFailureIsRetried() {
    assertTrue(
        OrderQueueRetryPolicy.isRetryable(
            new OrderCustomException(OrderExceptionCode.OPERATION_FAILED)));
  }
}
