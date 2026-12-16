package com.memecommerce.order.app.prepare.policy;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.order.domain.exception.OrderExceptionCode;

/** HTTP 상태와 구분하여 주문 대기열의 재처리 가능 여부를 판단한다. */
public final class OrderQueueRetryPolicy {
  private OrderQueueRetryPolicy() {}

  public static boolean isRetryable(BusinessException exception) {
    return exception.getStatus() >= 500
        || OrderExceptionCode.CONFLICT.getErrorCode().equals(exception.getErrorCode());
  }
}
