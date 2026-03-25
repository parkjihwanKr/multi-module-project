package com.memecommerce.meme.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;

public class MemeCustomException extends DomainException {
  private final MemeExceptionCode code;
  public MemeCustomException(MemeExceptionCode code) {
    super(code.getErrorCode(), code.getMessage());
    this.code = code;
  }

  public MemeCustomException(MemeExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage);
    this.code = code;
  }

  public MemeExceptionCode getCode() {
    return code;
  }
}
