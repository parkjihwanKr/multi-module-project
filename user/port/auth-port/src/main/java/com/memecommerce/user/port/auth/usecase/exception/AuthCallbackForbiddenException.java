package com.memecommerce.user.port.auth.usecase.exception;

public class AuthCallbackForbiddenException extends RuntimeException {
  public AuthCallbackForbiddenException(String message) {
    super(message == null || message.isBlank() ? "auth callback is forbidden" : message);
  }
}
