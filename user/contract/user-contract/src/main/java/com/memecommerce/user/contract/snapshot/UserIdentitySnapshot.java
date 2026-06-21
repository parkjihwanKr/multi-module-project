package com.memecommerce.user.contract.snapshot;

import com.memecommerce.user.domain.entity.Role;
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
  private UserIdentitySnapshot(String id, String sub, Role role, String nickname){
    this.id = id;
    this.sub = sub;
    this.role = UserSnapshotSupport.getNormalizedRole(role);
    this.nickname = nickname;
  }

  public static UserIdentitySnapshot from(User user){
    return UserIdentitySnapshot.builder()
        .id(user.getId())
        .sub(user.getSub())
        .role(user.getRole())
        .nickname(user.getNickname())
        .build();
  }
}
