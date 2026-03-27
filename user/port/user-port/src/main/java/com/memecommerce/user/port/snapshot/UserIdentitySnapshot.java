package com.memecommerce.user.port.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserIdentitySnapshot {
  private final String id;
  private final String sub;
  private final String role;
  @Builder
  private UserIdentitySnapshot(String id, String sub, String role){
    this.id = id;
    this.sub = sub;
    this.role = role;
  }

  public static UserIdentitySnapshot of(String id, String sub, String role){
    return UserIdentitySnapshot.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .build();
  }
}
