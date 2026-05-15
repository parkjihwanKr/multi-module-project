package com.memecommerce.post.port.usecase.request;

import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteOrRestorePostRequest {

  private final String sub;
  private final String id;
  private final boolean flags;

  @Builder
  private SoftDeleteOrRestorePostRequest(String sub, String id, boolean flags) {
    this.sub = sub;
    this.id = id;
    this.flags = flags;
  }

  public static SoftDeleteOrRestorePostRequest of(
      String sub, String id, boolean flags) {
    return SoftDeleteOrRestorePostRequest.builder()
        .sub(sub)
        .id(id)
        .flags(flags)
        .build();
  }
}
