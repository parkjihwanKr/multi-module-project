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
  Role(String authority) {
    this.authority = authority;
  }

  public static class Authority {

    public static final String ADMIN = "ROLE_ADMIN";
    public static final String USER = "ROLE_USER";
    public static final String SELLER = "ROLE_SELLER";
    public static final String ILLUSTRATOR = "ROLE_ILLUSTRATOR";

    /** 과거에 저장된 일러스트레이터 권한 오타와의 호환용 값입니다. */
    public static final String LEGACY_ILLUSTRACTOR = "ROLE_ILLUSTRACTOR";
  }

  public static Role fromAuthority(String authority) {
    if (authority == null) throw new IllegalArgumentException("권한이 공란입니다.");
    String norm = authority.trim();                  // 앞뒤 공백 제거
    if (norm.isEmpty()) throw new IllegalArgumentException("권한이 공란입니다.");
    norm = norm.toUpperCase(Locale.ROOT);            // 대문자 통일
    if (!norm.startsWith("ROLE_")) norm = "ROLE_" + norm;
    if (Authority.LEGACY_ILLUSTRACTOR.equals(norm)) {
      norm = Authority.ILLUSTRATOR;
    }

    for (Role r : Role.values()) {
      if (r.getAuthority().equals(norm)) return r;
    }
    throw new IllegalArgumentException("알 수 없는 권한입니다. : " + authority);
  }

  public static String toAuthority(String role) {
    return fromAuthority(role).getAuthority();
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
