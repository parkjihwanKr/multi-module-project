package com.memecommerce.common.error.exception;

/** HTTP 상태와 별도로 재시도 가능 여부를 전달한다. */
public interface RetryClassifiedFailure {
  boolean isRetryable();
}
