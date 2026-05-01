package com.memecommerce.user.port.usecase.general.exception;

public class LogoutForbiddenException extends RuntimeException {
  public LogoutForbiddenException(String message) {
    super(message == null || message.isBlank() ? "logout is forbidden" : message);
  }
}
