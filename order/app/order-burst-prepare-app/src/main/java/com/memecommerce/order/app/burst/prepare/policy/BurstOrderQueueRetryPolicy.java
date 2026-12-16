package com.memecommerce.order.app.burst.prepare.policy;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.exception.RetryClassifiedFailure;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

/** HTTP 상태와 구분하여 주문 대기열의 재처리 가능 여부를 판단한다. */
public final class BurstOrderQueueRetryPolicy {
  private BurstOrderQueueRetryPolicy() {}

  public static boolean isRetryable(BusinessException exception) {
    // 외부 BC 오류를 Order 예외로 감싸도 원래 재시도 판정을 유지한다.
    Throwable cause = exception;
    for (int depth = 0; cause != null && depth < 32; depth++, cause = cause.getCause()) {
      if (cause instanceof RetryClassifiedFailure classified) return classified.isRetryable();
    }
    return exception.getStatus() >= 500
        || OrderExceptionCode.CONFLICT.getErrorCode().equals(exception.getErrorCode());
  }
}
