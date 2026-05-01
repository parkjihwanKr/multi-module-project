package com.memecommerce.user.port.usecase.general.exception;

public class AuthCallbackForbiddenException extends RuntimeException {
  public AuthCallbackForbiddenException(String message) {
    super(message == null || message.isBlank() ? "auth callback is forbidden" : message);
  }
}
