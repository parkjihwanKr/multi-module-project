package com.memecommerce.domain.user.entity;

public enum OpenIdProvider {
  NAVER(Provider.NAVER),
  KAKAO(Provider.KAKAO),
  GOOGLE(Provider.GOOGLE),;

  private final String provider;
  OpenIdProvider(String provider) {
    this.provider = provider;
  }

  public static class Provider{
    private static final String NAVER = "NAVER";
    private static final String KAKAO = "KAKAO";
    private static final String GOOGLE = "GOOGLE";
  }
  // #1 테스트

  public String getProvider() {
    return provider;
  }

  // String → Enum 변환
  public static OpenIdProvider fromString(String value) {
    for (OpenIdProvider p : OpenIdProvider.values()) {
      if (p.getProvider().equalsIgnoreCase(value)) {
        return p;
      }
    }
    throw new IllegalArgumentException("Unknown provider: " + value);
  }
}
