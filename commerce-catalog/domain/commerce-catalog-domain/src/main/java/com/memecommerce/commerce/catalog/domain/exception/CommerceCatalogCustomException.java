package com.memecommerce.commerce.catalog.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.common.error.exception.RetryClassifiedFailure;

public class CommerceCatalogCustomException extends BusinessException implements RetryClassifiedFailure {
  private final boolean retryable;

  public CommerceCatalogCustomException(CommerceCatalogExceptionCode code) {
    this(code, code.getMessage());
  }

  public CommerceCatalogCustomException(CommerceCatalogExceptionCode code, String message) {
    super(code.getCode(), message, code.getStatus());
    this.retryable = code.getStatus() >= 500
        && code != CommerceCatalogExceptionCode.DDB_PERMANENT_FAILURE
        && code != CommerceCatalogExceptionCode.INVALID_STORED_CATALOG;
  }

  public CommerceCatalogCustomException(CommerceCatalogExceptionCode code, Throwable cause, boolean retryable) {
    super(code.getCode(), code.getMessage(), code.getStatus());
    this.retryable = retryable;
    initCause(cause);
  }

  @Override
  public boolean isRetryable() { return retryable; }
}
