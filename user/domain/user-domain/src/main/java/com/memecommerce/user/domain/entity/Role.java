package com.memecommerce.user.domain.entity;

import java.util.Locale;
import lombok.Getter;

@Getter
public enum Role {

  USER(Authority.USER),
  ADMIN(Authority.ADMIN),
  SELLER(Authority.SELLER),
  ILLUSTRATOR(Authority.ILLUSTRATOR),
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
    public static final String ILLUSTRATOR = "ROLE_ILLUSTRATOR";
  }

  public static Role fromAuthority(String authority) {
    if (authority == null) throw new IllegalArgumentException("권한이 공란입니다.");
    String norm = authority.trim();                  // 앞뒤 공백 제거
    if (norm.isEmpty()) throw new IllegalArgumentException("권한이 공란입니다.");
    norm = norm.toUpperCase(Locale.ROOT);            // 대문자 통일
    if (!norm.startsWith("ROLE_")) norm = "ROLE_" + norm;

    for (Role r : Role.values()) {
      if (r.getAuthority().equals(norm)) return r;
    }
    throw new IllegalArgumentException("알 수 없는 권한입니다. : " + authority);
  }

  public static String toAuthority(String role) {
    if (role == null) throw new IllegalArgumentException("권한이 공란입니다.");
    String norm = role.trim();
    if (norm.isEmpty()) throw new IllegalArgumentException("권한이 공란입니다.");
    norm = norm.toUpperCase(Locale.ROOT);
    if (!norm.startsWith(ROLE_PREFIX)) norm = ROLE_PREFIX + norm;

    // 존재하는 Role인지 검증 (오타 방지)
    for (Role r : Role.values()) {
      if (r.getAuthority().equals(norm)) return norm;
    }
    throw new IllegalArgumentException("알 수 없는 권한입니다. : " + role);
  }

  public static boolean isRole(String requestRole){
    try {
      fromAuthority(requestRole);
      return true;
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }

  public boolean matchesAuthority(String authority) {
    try {
      return this == fromAuthority(authority);
    } catch (IllegalArgumentException exception) {
      return false;
    }
  }
}
