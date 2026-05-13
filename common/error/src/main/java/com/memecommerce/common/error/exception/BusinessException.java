package com.memecommerce.common.error.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
  private final int status;
  private final String errorCode;

  protected BusinessException(String errorCode, String message, int status) {
    super(message);
    this.errorCode = errorCode;
    this.status = status;
  }
}
