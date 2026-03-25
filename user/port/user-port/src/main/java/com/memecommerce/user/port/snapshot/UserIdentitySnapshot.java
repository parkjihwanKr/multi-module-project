package com.memecommerce.user.port.snapshot;

import lombok.Builder;
import lombok.Getter;

@Getter
public class UserIdentitySnapshot {
  private final String id;
  private final String sub;

  @Builder
  private UserIdentitySnapshot(String id, String sub){
    this.id = id;
    this.sub = sub;
  }

  public static UserIdentitySnapshot of(String id, String sub){
    return UserIdentitySnapshot.builder()
        .id(id)
        .sub(sub)
        .build();
  }
}
