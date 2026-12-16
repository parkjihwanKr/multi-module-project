package com.memecommerce.user.port.export.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserIdentitySnapshot {
  private final String id;
  private final String sub;
  private final String name;
  private final String role;
  private final String nickname;
  private final String pubId;

  @Builder
  private UserIdentitySnapshot(String id, String sub, String name, String role, String nickname, String pubId){
    this.id = id;
    this.sub = sub;
    this.name = name;
    this.role = role;
    this.nickname = nickname;
    this.pubId = pubId;
  }

  public static UserIdentitySnapshot of(String id, String sub, String role, String nickname){
    return UserIdentitySnapshot.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .nickname(nickname)
        .build();
  }

  public static UserIdentitySnapshot of(
      String id, String sub, String role, String nickname, String pubId) {
    return UserIdentitySnapshot.builder()
        .id(id)
        .sub(sub)
        .role(role)
        .nickname(nickname)
        .pubId(pubId)
        .build();
  }

  public static UserIdentitySnapshot of(
      String id, String sub, String name, String role, String nickname, String pubId) {
    return UserIdentitySnapshot.builder()
        .id(id)
        .sub(sub)
        .name(name)
        .role(role)
        .nickname(nickname)
        .pubId(pubId)
        .build();
  }
}
