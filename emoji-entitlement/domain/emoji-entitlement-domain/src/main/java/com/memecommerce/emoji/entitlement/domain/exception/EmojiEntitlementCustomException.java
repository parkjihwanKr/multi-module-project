package com.memecommerce.emoji.entitlement.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class EmojiEntitlementCustomException extends BusinessException {
  private final EmojiEntitlementExceptionCode code;
  public EmojiEntitlementCustomException(EmojiEntitlementExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public EmojiEntitlementCustomException(EmojiEntitlementExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public EmojiEntitlementExceptionCode getCode() {
    return code;
  }
}
