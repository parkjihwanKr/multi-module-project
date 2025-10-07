package com.memecommerce.user.api.auth.dto;

import java.util.Objects;

public record Tokens(
    String accessToken, String idToken, String refreshToken, int expiresInSec) {

  public boolean hasNewRefreshToken(String previousRefreshToken) {
    if (refreshToken == null || previousRefreshToken == null) return false;
    return !Objects.equals(refreshToken, previousRefreshToken);
  }
}
