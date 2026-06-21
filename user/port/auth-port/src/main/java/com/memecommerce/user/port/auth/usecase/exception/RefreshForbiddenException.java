package com.memecommerce.user.port.auth.usecase.exception;

public class RefreshForbiddenException extends RuntimeException {
  public RefreshForbiddenException(String message) {
    super(message == null || message.isBlank() ? "refresh is forbidden" : message);
  }
}
