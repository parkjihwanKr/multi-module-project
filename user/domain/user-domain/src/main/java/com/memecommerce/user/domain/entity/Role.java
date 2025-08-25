package com.memecommerce.user.domain.entity;

import lombok.Getter;

@Getter
public enum Role {

  USER(Authority.USER),
  ADMIN(Authority.ADMIN),
  SELLER(Authority.SELLER),
  ;

  private final String authority;

  Role(String authority) {
    this.authority = authority;
  }

  public static class Authority {

    public static final String ADMIN = "ROLE_ADMIN";
    public static final String USER = "ROLE_USER";
    public static final String SELLER = "ROLE_SELLER";
  }

  public static Role fromAuthority(String authority) {
    for (Role role : Role.values()) {
      if (role.getAuthority().equals(authority)) {
        return role;
      }
    }
    throw new RuntimeException("해당 권한이 존재하지 않음.");
  }
}
