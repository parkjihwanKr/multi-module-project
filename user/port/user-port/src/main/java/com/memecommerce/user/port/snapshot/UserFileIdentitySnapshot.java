package com.memecommerce.user.port.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserFileIdentitySnapshot {

  private final String sub;
  private final String nickname;
  private final String pubId;

  @Builder
  private UserFileIdentitySnapshot(String sub, String nickname, String pubId){
    this.sub = sub;
    this.nickname = nickname;
    this.pubId = pubId;
  }

  public static UserFileIdentitySnapshot of(String sub, String nickname, String pubId){
    return UserFileIdentitySnapshot.builder()
        .sub(sub)
        .nickname(nickname)
        .pubId(pubId)
        .build();
  }

}
