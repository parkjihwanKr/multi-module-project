package com.memecommerce.user.auth.contract.usecase.response;

import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshResponse {

  private final String message;
  private final String sessionId;
  private final int refreshTtlSec;
  private final String cookieDomain;

  @Builder
  private RefreshResponse(
      String message,
      String sessionId,
      int refreshTtlSec,
      String cookieDomain
  ) {
    this.message = message;
    this.sessionId = sessionId;
    this.refreshTtlSec = refreshTtlSec;
    this.cookieDomain = cookieDomain;
  }

  public static RefreshResponse of(
      String message,
      String sessionId,
      int refreshTtlSec,
      String cookieDomain
  ) {
    return RefreshResponse.builder()
        .message(message)
        .sessionId(sessionId)
        .refreshTtlSec(refreshTtlSec)
        .cookieDomain(cookieDomain)
        .build();
  }
}
