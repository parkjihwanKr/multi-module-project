package com.memecommerce.common.api.exception;

import lombok.Getter;

@Getter
public class CustomException extends RuntimeException {

  private final int httpStatus;
  private final String errorCode;
  private final String message;

  public CustomException(int httpStatus, String errorCode, String message) {
    super(message);
    this.httpStatus = httpStatus;
    this.errorCode = errorCode;
    this.message = message;
  }

  public CustomException(int httpStatus, String errorCode, String message, Throwable cause) {
    super(message, cause);
    this.httpStatus = httpStatus;
    this.errorCode = errorCode;
    this.message = message;
  }
}