package com.memecommerce.memeemoji.entitlement.domain.exception;

import com.memecommerce.common.error.exception.BusinessException;

public class MemeEmojiEntitlementCustomException extends BusinessException {
  private final MemeEmojiEntitlementExceptionCode code;
  public MemeEmojiEntitlementCustomException(MemeEmojiEntitlementExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public MemeEmojiEntitlementCustomException(MemeEmojiEntitlementExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

  public MemeEmojiEntitlementExceptionCode getCode() {
    return code;
  }

}
