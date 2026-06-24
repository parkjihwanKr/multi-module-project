package com.memecommerce.user.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserIdentitySnapshot {
  private final String id;
  private final String sub;
  private final String role;
  private final String nickname;

  @Builder
  private UserIdentitySnapshot(String id, String sub, String role, String nickname){
    this.id = id;
    this.sub = sub;
    this.role = role;
    this.nickname = nickname;
  }

  public static UserIdentitySnapshot of(String id, String sub, String role, String nickname){
    return UserIdentitySnapshot.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .nickname(nickname)
        .build();
  }
}
