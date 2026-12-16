package com.memecommerce.file.port.event.usecase.command;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ReplaceRoleProofFilesEventCommand {
  private final String sub;
  private final String pubId;
  private final String ownerNickname;
  private final List<S3ObjectMeta> fileMetas;

  @Builder
  private ReplaceRoleProofFilesEventCommand(
      String sub, String pubId, String ownerNickname, List<S3ObjectMeta> fileMetas) {
    this.sub = sub;
    this.pubId = pubId;
    this.ownerNickname = ownerNickname;
    this.fileMetas = fileMetas;
  }

  public static ReplaceRoleProofFilesEventCommand of(
      String sub, String pubId, String ownerNickname, List<S3ObjectMeta> fileMetas) {
    return ReplaceRoleProofFilesEventCommand.builder()
        .sub(sub)
        .pubId(pubId)
        .ownerNickname(ownerNickname)
        .fileMetas(List.copyOf(fileMetas))
        .build();
  }
}
