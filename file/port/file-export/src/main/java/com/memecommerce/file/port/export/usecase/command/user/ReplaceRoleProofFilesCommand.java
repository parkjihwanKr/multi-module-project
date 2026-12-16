package com.memecommerce.file.port.export.usecase.command.user;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ReplaceRoleProofFilesCommand {

  private final String sub;
  private final List<S3ObjectMeta> s3ObjectMetas;
  private final String pubId;
  private final String ownerNickname;

  @Builder
  private ReplaceRoleProofFilesCommand(
      String sub, List<S3ObjectMeta> s3ObjectMetas, String pubId, String ownerNickname) {
    this.sub = sub;
    this.s3ObjectMetas = List.copyOf(s3ObjectMetas);
    this.pubId = pubId;
    this.ownerNickname = ownerNickname;
  }

  public static ReplaceRoleProofFilesCommand of(
      String sub, List<S3ObjectMeta> s3ObjectMetas, String pubId, String ownerNickname) {
    return ReplaceRoleProofFilesCommand.builder()
        .sub(sub)
        .s3ObjectMetas(s3ObjectMetas)
        .pubId(pubId)
        .ownerNickname(ownerNickname)
        .build();
  }
}
