package com.memecommerce.user.domain.entity;

import lombok.Getter;

@Getter
public enum Role {

  USER(Authority.USER),
  ADMIN(Authority.ADMIN),
  SELLER(Authority.SELLER),
  ;

  private final String authority;
  private static final String ROLE_PREFIX = "ROLE_";
  Role(String authority) {
    this.authority = authority;
  }

  public static class Authority {

    public static final String ADMIN = "ROLE_ADMIN";
    public static final String USER = "ROLE_USER";
    public static final String SELLER = "ROLE_SELLER";
  }

  // 여기 안바뀜.
  public static Role fromAuthority(String authority) {
    // 공란 체크
    if (authority == null || authority.isBlank()) {
      throw new IllegalArgumentException("권한이 공란입니다.");
    }

    String norm = authority.startsWith(ROLE_PREFIX) ? authority : ROLE_PREFIX + authority;
    for (Role r : Role.values()) {
      if (r.getAuthority().equals(norm)) return r;
    }
    throw new IllegalArgumentException("알 수 없는 권한입니다. : " + authority);
  }
}
