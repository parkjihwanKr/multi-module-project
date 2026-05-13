package com.memecommerce.promotion.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class PromotionCustomException extends BusinessException {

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

