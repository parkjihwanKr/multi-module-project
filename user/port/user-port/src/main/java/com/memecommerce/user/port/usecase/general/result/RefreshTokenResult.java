package com.memecommerce.user.port.usecase.general.result;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.port.usecase.general.common.Outcome;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshTokenResult {

  private final String outcome;
  private final String idToken;
  private final String accessToken;
  private final String refreshToken;
  private final long refreshTtl;
  private final String cookieDomain;
  private final String message;

  @Builder
  private RefreshTokenResult(
      Outcome outcome,
      String idToken,
      String accessToken,
      String refreshToken,
      long refreshTtl,
      String cookieDomain,
      String message
  ) {
    ValidationAssert.requireNonNull("outcome", outcome);

    if (isSuccessOutcome(outcome)) {
      ValidationAssert.requireNonBlank("idToken", idToken);
      ValidationAssert.requireNonBlank("accessToken", accessToken);
      ValidationAssert.requireNonBlank("refreshToken", refreshToken);
      ValidationAssert.requirePositive("refreshTtl", refreshTtl);
      ValidationAssert.requireNonBlank("cookieDomain", cookieDomain);
    } else {
      ValidationAssert.requireNonBlank("message", message);
    }

    this.outcome = outcome.getCode();
    this.idToken = idToken;
    this.accessToken = accessToken;
    this.refreshToken = refreshToken;
    this.refreshTtl = refreshTtl;
    this.cookieDomain = cookieDomain;
    this.message = message;
  }

  public static RefreshTokenResult success(
      String idToken,
      String accessToken,
      String refreshToken,
      long refreshTtl,
      String cookieDomain
  ) {
    return RefreshTokenResult.builder()
        .outcome(Outcome.REDIRECT)
        .idToken(idToken)
        .accessToken(accessToken)
        .refreshToken(refreshToken)
        .refreshTtl(refreshTtl)
        .cookieDomain(cookieDomain)
        .message(null)
        .build();
  }

  public static RefreshTokenResult badRequest(String message) {
    return RefreshTokenResult.builder()
        .outcome(Outcome.BAD_REQUEST)
        .idToken(null)
        .accessToken(null)
        .refreshToken(null)
        .refreshTtl(0L)
        .cookieDomain(null)
        .message(message)
        .build();
  }

  public static RefreshTokenResult forbidden(String message) {
    return RefreshTokenResult.builder()
        .outcome(Outcome.FORBIDDEN)
        .idToken(null)
        .accessToken(null)
        .refreshToken(null)
        .refreshTtl(0L)
        .cookieDomain(null)
        .message(message)
        .build();
  }

  private static boolean isSuccessOutcome(Outcome outcome) {
    return Outcome.REDIRECT == outcome || Outcome.OK == outcome;
  }
}