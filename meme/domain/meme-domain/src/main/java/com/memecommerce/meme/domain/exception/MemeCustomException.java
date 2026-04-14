package com.memecommerce.meme.domain.exception;

import com.memecommerce.common.domain.exception.DomainException;
import lombok.Getter;

@Getter
public class MemeCustomException extends DomainException {
  private final MemeExceptionCode code;
  public MemeCustomException(MemeExceptionCode code) {
    super(code.getErrorCode(), code.getMessage(), code.getHttpStatus());
    this.code = code;
  }

  public MemeCustomException(MemeExceptionCode code, String customMessage) {
    super(code.getErrorCode(), customMessage, code.getHttpStatus());
    this.code = code;
  }

}
