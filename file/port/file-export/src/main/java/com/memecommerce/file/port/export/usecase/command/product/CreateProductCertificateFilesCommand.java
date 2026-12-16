package com.memecommerce.file.port.export.usecase.command.product;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductCertificateFilesCommand {

  private final List<S3ObjectMeta> fileMetaList;
  private final String privateBucket;
  private final String userSub;
  private final String type;
  private final String pubId;

  @Builder
  private CreateProductCertificateFilesCommand(
      List<S3ObjectMeta> fileMetaList,
      String privateBucket,
      String userSub,
      String type,
      String pubId) {
    this.fileMetaList = fileMetaList;
    this.privateBucket = privateBucket;
    this.userSub = userSub;
    this.type = type;
    this.pubId = pubId;
  }

  public static CreateProductCertificateFilesCommand of(
      List<S3ObjectMeta> fileMetaList,
      String privateBucket,
      String userSub,
      String type,
      String pubId) {
    return CreateProductCertificateFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .privateBucket(privateBucket)
        .userSub(userSub)
        .type(type)
        .pubId(pubId)
        .build();
  }
}
