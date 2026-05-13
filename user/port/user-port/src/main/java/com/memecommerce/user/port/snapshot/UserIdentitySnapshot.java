package com.memecommerce.user.port.snapshot;

import com.memecommerce.user.domain.entity.User;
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

  public static UserIdentitySnapshot from(User user){
    return UserIdentitySnapshot.builder()
        .id(user.getId())
        .sub(user.getId())
        .role(user.getRole().getAuthority())
        .nickname(user.getNickname())
        .build();
  }
}
