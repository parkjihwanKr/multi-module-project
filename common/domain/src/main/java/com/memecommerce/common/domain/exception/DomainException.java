package com.memecommerce.common.domain.exception;

import lombok.Getter;

@Getter
public class DomainException extends RuntimeException{
  private final int status;
  private final String errorCode;

  protected DomainException(String errorCode, String message, int status) {
    super(message);
    this.errorCode = errorCode;
    this.status = status;
  }
}
