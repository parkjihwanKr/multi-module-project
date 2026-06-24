package com.memecommerce.user.port.export.snapshot;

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
      String sub, String nickname, String pubId, String role){
    this.sub = sub;
    this.nickname = nickname;
    this.pubId = pubId;
    this.role = role;
  }

  public static UserFileIdentitySnapshot of(
      String sub, String nickname, String pubId, String role){
    return UserFileIdentitySnapshot.builder()
        .sub(sub)
        .nickname(nickname)
        .pubId(pubId)
        .role(role)
        .build();
  }

}
