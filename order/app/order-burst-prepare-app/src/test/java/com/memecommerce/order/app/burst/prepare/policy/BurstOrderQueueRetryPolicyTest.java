package com.memecommerce.order.app.burst.prepare.policy;

import static org.junit.jupiter.api.Assertions.*;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.exception.RetryClassifiedFailure;
import com.memecommerce.order.domain.exception.OrderCustomException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;
import org.junit.jupiter.api.Test;

class BurstOrderQueueRetryPolicyTest {
  private static final class CatalogFailure extends BusinessException implements RetryClassifiedFailure {
    private final boolean retryable;
    CatalogFailure(boolean retryable) {
      super("CATALOG", "lookup failed", 500);
      this.retryable = retryable;
    }
    @Override public boolean isRetryable() { return retryable; }
  }

  @Test void preservesForeignDomainRetryClassificationThroughOrderWrapping() {
    assertFalse(BurstOrderQueueRetryPolicy.isRetryable(OrderCustomException.from(new CatalogFailure(false))));
    assertTrue(BurstOrderQueueRetryPolicy.isRetryable(OrderCustomException.from(new CatalogFailure(true))));
    var nested = OrderCustomException.operationFailed("outer", OrderCustomException.from(new CatalogFailure(false)));
    assertFalse(BurstOrderQueueRetryPolicy.isRetryable(nested));
  }

  @Test void preservesExistingStockAndConflictPolicy() {
    assertFalse(BurstOrderQueueRetryPolicy.isRetryable(new OrderCustomException(OrderExceptionCode.OUT_OF_STOCK)));
    assertTrue(BurstOrderQueueRetryPolicy.isRetryable(new OrderCustomException(OrderExceptionCode.CONFLICT)));
    assertTrue(BurstOrderQueueRetryPolicy.isRetryable(OrderCustomException.operationFailed("transient")));
  }
}
