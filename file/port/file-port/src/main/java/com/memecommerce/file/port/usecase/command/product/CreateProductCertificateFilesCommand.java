package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductCertificateFilesCommand {

  private final List<S3ObjectMeta> fileMetaList;
  private final String userSub;
  private final String type;
  private final String pubId;

  @Builder
  private CreateProductCertificateFilesCommand(
      List<S3ObjectMeta> fileMetaList, String userSub, String type, String pubId) {

    ValidationAssert.requireNonNull("fileMetaList", fileMetaList);
    ValidationAssert.requireNonBlank("userSub", userSub);
    ValidationAssert.requireNonBlank("type", type);
    ValidationAssert.requireNonBlank("pubId", pubId);

    this.fileMetaList = List.copyOf(fileMetaList);
    this.userSub = userSub;
    this.type = type;
    this.pubId = pubId;
  }

  public static CreateProductCertificateFilesCommand of(
      List<S3ObjectMeta> fileMetaList, String userSub, String type, String pubId) {
    return CreateProductCertificateFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .userSub(userSub)
        .type(type)
        .pubId(pubId)
        .build();
  }
}