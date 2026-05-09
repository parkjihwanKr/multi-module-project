package com.memecommerce.user.port.usecase.general.result;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.user.port.usecase.general.common.AuthProcessStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class RefreshTokenResult {

  private final AuthProcessStatus status;
  private final String idToken;
  private final String accessToken;
  private final String refreshToken;
  private final long refreshTtl;
  private final String cookieDomain;
  private final String message;

  @Builder
  private RefreshTokenResult(
      AuthProcessStatus status,
      String idToken,
      String accessToken,
      String refreshToken,
      long refreshTtl,
      String cookieDomain,
      String message
  ) {
    ValidationAssert.requireNonNull("status", status);

    if (AuthProcessStatus.SUCCESS == status) {
      ValidationAssert.requireNonBlank("idToken", idToken);
      ValidationAssert.requireNonBlank("accessToken", accessToken);
      ValidationAssert.requireNonBlank("refreshToken", refreshToken);
      ValidationAssert.requirePositive("refreshTtl", refreshTtl);
    } else {
      ValidationAssert.requireNonBlank("message", message);
    }

    this.status = status;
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
        .status(AuthProcessStatus.SUCCESS)
        .idToken(idToken)
        .accessToken(accessToken)
        .refreshToken(refreshToken)
        .refreshTtl(refreshTtl)
        .cookieDomain(cookieDomain)
        .message(null)
        .build();
  }

  public static RefreshTokenResult invalidRequest(String message) {
    return RefreshTokenResult.builder()
        .status(AuthProcessStatus.INVALID_REQUEST)
        .idToken(null)
        .accessToken(null)
        .refreshToken(null)
        .refreshTtl(0L)
        .cookieDomain(null)
        .message(message)
        .build();
  }

  public static RefreshTokenResult rejected(String message) {
    return RefreshTokenResult.builder()
        .status(AuthProcessStatus.REJECTED)
        .idToken(null)
        .accessToken(null)
        .refreshToken(null)
        .refreshTtl(0L)
        .cookieDomain(null)
        .message(message)
        .build();
  }

  public static RefreshTokenResult failed(String message) {
    return RefreshTokenResult.builder()
        .status(AuthProcessStatus.FAILED)
        .idToken(null)
        .accessToken(null)
        .refreshToken(null)
        .refreshTtl(0L)
        .cookieDomain(null)
        .message(message)
        .build();
  }
}
