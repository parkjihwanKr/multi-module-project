package com.memecommerce.user.auth.contract.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class AuthCallbackResponse {

  private final String sessionId;
  private final String redirectUrl;
  private final int refreshTtlSec;
  private final String cookieDomain;

  @Builder
  private AuthCallbackResponse(
      String sessionId,
      String redirectUrl,
      int refreshTtlSec,
      String cookieDomain) {
    this.sessionId = ValidationAssert.requireNonBlank("sessionId", sessionId);
    this.redirectUrl = ValidationAssert.requireNonBlank("redirectUrl", redirectUrl);
    this.refreshTtlSec = requirePositive("refreshTtlSec", refreshTtlSec);
    this.cookieDomain = cookieDomain;
  }

  public static AuthCallbackResponse of(
      String sessionId,
      String redirectUrl,
      int refreshTtlSec,
      String cookieDomain) {
    return AuthCallbackResponse.builder()
        .sessionId(sessionId)
        .redirectUrl(redirectUrl)
        .refreshTtlSec(refreshTtlSec)
        .cookieDomain(cookieDomain)
        .build();
  }

  private static int requirePositive(String fieldName, int value) {
    if (value <= 0) {
      throw new IllegalArgumentException(fieldName + " must be greater than 0");
    }
    return value;
  }
}
