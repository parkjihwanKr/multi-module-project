package com.memecommerce.file.port.export.usecase.command.product;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductImageFilesCommand {

  private final List<S3ObjectMeta> fileMetaList;
  private final String publicBucket;
  private final String userSub;
  private final String pubId;

  @Builder
  private CreateProductImageFilesCommand(
      List<S3ObjectMeta> fileMetaList, String publicBucket, String userSub, String pubId) {
    this.fileMetaList = fileMetaList;
    this.publicBucket = publicBucket;
    this.userSub = userSub;
    this.pubId = pubId;
  }

  public static CreateProductImageFilesCommand of(
      List<S3ObjectMeta> fileMetaList, String publicBucket, String userSub, String pubId) {
    return CreateProductImageFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .publicBucket(publicBucket)
        .userSub(userSub)
        .pubId(pubId)
        .build();
  }
}
