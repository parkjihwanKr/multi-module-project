package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductImageFilesCommand {

  private final List<S3ObjectMeta> fileMetaList;
  private final String userSub;
  private final String pubId;

  @Builder
  private CreateProductImageFilesCommand(
      List<S3ObjectMeta> fileMetaList,
      String userSub,
      String pubId) {

    ValidationAssert.requireNonNull("fileMetaList", fileMetaList);
    ValidationAssert.requireNonBlank("userSub", userSub);
    ValidationAssert.requireNonBlank("pubId", pubId);

    this.fileMetaList = List.copyOf(fileMetaList);
    this.userSub = userSub;
    this.pubId = pubId;
  }

  public static CreateProductImageFilesCommand of(
      List<S3ObjectMeta> fileMetaList,
      String userSub,
      String pubId) {
    return CreateProductImageFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .userSub(userSub)
        .pubId(pubId)
        .build();
  }
}