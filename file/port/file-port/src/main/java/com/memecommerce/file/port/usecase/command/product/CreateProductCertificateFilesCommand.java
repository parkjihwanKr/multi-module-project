package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductCertificateFilesCommand {

  private final List<S3ObjectMeta> fileMetaList;
  private final String bucketName;
  private final String userSub;
  private final String type;
  private final String pubId;

  @Builder
  private CreateProductCertificateFilesCommand(
      List<S3ObjectMeta> fileMetaList, String bucketName, String userSub, String type, String pubId) {

    ValidationAssert.requireNonNull("fileMetaList", fileMetaList);
    if (!bucketName.equals("memecommerce-private-bucket"))
      throw new FileCustomException(FileExceptionCode.INVALID_FILE_META);
    ValidationAssert.requireNonBlank("userSub", userSub);
    ValidationAssert.requireNonBlank("type", type);
    ValidationAssert.requireNonBlank("pubId", pubId);

    this.fileMetaList = List.copyOf(fileMetaList);
    this.bucketName = bucketName;
    this.userSub = userSub;
    this.type = type;
    this.pubId = pubId;
  }

  public static CreateProductCertificateFilesCommand of(
      List<S3ObjectMeta> fileMetaList, String bucketName, String userSub, String type, String pubId) {
    return CreateProductCertificateFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .bucketName(bucketName)
        .userSub(userSub)
        .type(type)
        .pubId(pubId)
        .build();
  }
}