package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductImageFilesCommand {

  private final List<S3ObjectMeta> fileMetaList;
  private final String bucketName;
  private final String userSub;
  private final String pubId;

  @Builder
  private CreateProductImageFilesCommand(
      List<S3ObjectMeta> fileMetaList, String bucketName, String userSub, String pubId) {

    ValidationAssert.requireNonNull("fileMetaList", fileMetaList);
    ValidationAssert.requireNonBlank("userSub", userSub);
    ValidationAssert.requireNonBlank("pubId", pubId);

    if (bucketName.equals("memecommerce-public-bucket"))
      throw new FileCustomException(FileExceptionCode.INVALID_FILE_META);
    this.fileMetaList = List.copyOf(fileMetaList);
    this.userSub = userSub;
    this.pubId = pubId;
    this.bucketName = bucketName;
  }

  public static CreateProductImageFilesCommand of(
      List<S3ObjectMeta> fileMetaList, String bucketName, String userSub, String pubId) {
    return CreateProductImageFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .bucketName(bucketName)
        .userSub(userSub)
        .pubId(pubId)
        .build();
  }
}