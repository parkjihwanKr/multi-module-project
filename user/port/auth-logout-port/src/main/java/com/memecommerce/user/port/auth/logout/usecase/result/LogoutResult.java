package com.memecommerce.user.port.auth.logout.usecase.result;

import com.memecommerce.user.port.auth.logout.usecase.status.AuthProcessStatus;
import lombok.Getter;

@Getter
public class LogoutResult {

  private final AuthProcessStatus status;
  private final String cookieDomain;
  private final String message;

  private LogoutResult(AuthProcessStatus status, String cookieDomain, String message) {
    this.status = status;
    this.cookieDomain = cookieDomain;
    this.message = message;
  }

  public static LogoutResult success(String cookieDomain) {
    return new LogoutResult(AuthProcessStatus.SUCCESS, cookieDomain, null);
  }

  public static LogoutResult invalidRequest(String message) {
    return new LogoutResult(AuthProcessStatus.INVALID_REQUEST, null, message);
  }

  public static LogoutResult rejected(String message) {
    return new LogoutResult(AuthProcessStatus.REJECTED, null, message);
  }

  public static LogoutResult failed(String message) {
    return new LogoutResult(AuthProcessStatus.FAILED, null, message);
  }
}
