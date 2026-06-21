package com.memecommerce.user.auth.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public final class LogoutResponse {

  private final String message;
  private final String cookieDomain;

  @Builder
  private LogoutResponse(String cookieDomain, String message) {
    this.cookieDomain = cookieDomain;
    this.message = message;
  }

  public static LogoutResponse of(String cookieDomain) {
    return LogoutResponse.builder()
        .message("logout completed")
        .cookieDomain(cookieDomain)
        .build();
  }
}
