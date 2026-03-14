package com.memecommerce.user.api.dto;

import java.util.Objects;

@Deprecated
public record Tokens(
    String accessToken, String idToken, String refreshToken, int expiresInSec) {

  public boolean hasNewRefreshToken(String previousRefreshToken) {
    if (refreshToken == null || previousRefreshToken == null) return false;
    return !Objects.equals(refreshToken, previousRefreshToken);
  }
}
