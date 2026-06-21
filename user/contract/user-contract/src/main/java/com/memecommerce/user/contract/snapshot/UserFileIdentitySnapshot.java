package com.memecommerce.user.contract.snapshot;

import com.memecommerce.user.domain.entity.Role;
import lombok.Builder;
import lombok.Getter;

@Getter
public class UserFileIdentitySnapshot {

  private final String sub;
  private final String nickname;
  private final String pubId;
  private final String role;

  @Builder
  private UserFileIdentitySnapshot(
      String sub, String nickname, String pubId, Role role){
    this.sub = sub;
    this.nickname = nickname;
    this.pubId = pubId;
    this.role = UserSnapshotSupport.getNormalizedRole(role);
  }

  public static UserFileIdentitySnapshot of(
      String sub, String nickname, String pubId, Role role){
    return UserFileIdentitySnapshot.builder()
        .sub(sub)
        .nickname(nickname)
        .pubId(pubId)
        .role(role)
        .build();
  }

}
