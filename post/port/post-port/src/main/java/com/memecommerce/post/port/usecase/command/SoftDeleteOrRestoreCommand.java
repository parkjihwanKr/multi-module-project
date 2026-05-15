package com.memecommerce.post.port.usecase.command;

import com.memecommerce.post.port.usecase.request.SoftDeleteOrRestorePostRequest;
import lombok.Builder;
import lombok.Getter;

@Getter
public class SoftDeleteOrRestoreCommand {
  private final String sub;
  private final String id;
  private final boolean flags;

  @Builder
  private SoftDeleteOrRestoreCommand(String sub, String id, boolean flags) {
    this.sub = sub;
    this.id = id;
    this.flags = flags;
  }

  public static SoftDeleteOrRestoreCommand from(
      SoftDeleteOrRestorePostRequest request) {
    return SoftDeleteOrRestoreCommand.builder()
        .sub(request.getSub())
        .id(request.getId())
        .flags(request.isFlags())
        .build();
  }
}
