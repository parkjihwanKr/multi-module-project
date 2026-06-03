package com.memecommerce.common.api.exception;

public class GlobalCustomException extends CustomException {

  public GlobalCustomException(GlobalExceptionCode e) {
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage());
  }

  public GlobalCustomException(GlobalExceptionCode e, String customMessage) {
    super(e.getHttpStatus(), e.getErrorCode(), customMessage);
  }

  public GlobalCustomException(GlobalExceptionCode e, Throwable cause) {
    super(e.getHttpStatus(), e.getErrorCode(), e.getMessage(), cause);
  }

  public GlobalCustomException(GlobalExceptionCode e, String customMessage, Throwable cause) {
    super(e.getHttpStatus(), e.getErrorCode(), customMessage, cause);
  }

  // validation error
  public GlobalCustomException(GlobalExceptionCode e, String customErrorCode, String customMessage) {
    super(e.getHttpStatus(), customErrorCode, customMessage);
  }
}