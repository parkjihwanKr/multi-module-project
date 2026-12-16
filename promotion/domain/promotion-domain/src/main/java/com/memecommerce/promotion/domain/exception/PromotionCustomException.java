package com.memecommerce.promotion.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class PromotionCustomException extends BusinessException {
  public static PromotionCustomException operationFailed(String message, Throwable cause) {
    var exception = new PromotionCustomException(PromotionExceptionCode.OPERATION_FAILED, message);
    if (cause != null) exception.initCause(cause);
    return exception;
  }

  private final PromotionExceptionCode code;
  public PromotionCustomException(PromotionExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public PromotionCustomException(PromotionExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public PromotionExceptionCode getCode() {
    return code;
  }
}

