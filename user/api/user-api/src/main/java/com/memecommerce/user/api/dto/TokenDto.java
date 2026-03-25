package com.memecommerce.user.api.dto;

import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class TokenDto {

  private final String accessToken;
  private final String idToken;
  private final String refreshToken;
  private final int expiresInSec;

  @Builder
  private TokenDto(
      String accessToken, String idToken, String refreshToken, int expiresInSec) {

    this.accessToken = accessToken;
    this.idToken = idToken;
    this.refreshToken = refreshToken;
    this.expiresInSec = expiresInSec;
  }

  public boolean hasNewRefreshToken(String previousRefreshToken) {
    if (refreshToken == null || previousRefreshToken == null) {
      return false;
    }
    return !Objects.equals(refreshToken, previousRefreshToken);
  }

  @Override
  public String toString() {
    return "TokenDto{" +
        "accessToken='" + mask(accessToken) + '\'' +
        ", idToken='" + mask(idToken) + '\'' +
        ", refreshToken='" + mask(refreshToken) + '\'' +
        ", expiresInSec=" + expiresInSec +
        '}';
  }

  private String mask(String token) {
    if (token == null || token.length() < 10) return "***";
    return token.substring(0, 6) + "...";
  }

  public static TokenDto of(
      String accessToken, String refreshToken, String idToken, int expiresInSec){
    return TokenDto.builder()
        .accessToken(accessToken)
        .refreshToken(refreshToken)
        .idToken(idToken)
        .expiresInSec(expiresInSec)
        .build();
  }
}