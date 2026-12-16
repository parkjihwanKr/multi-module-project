package com.memecommerce.file.port.export.usecase.command.product;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreateProductFilesCommand {

  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final String userSub;
  private final String productId;
  private final String ownerPubId;
  private final String productName;
  private final String coverImageKey;

  @Builder
  public CreateProductFilesCommand(
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      String userSub,
      String productId,
      String ownerPubId,
      String productName,
      String coverImageKey) {
    this.certificates = certificates;
    this.images = images;
    this.userSub = userSub;
    this.productId = productId;
    this.ownerPubId = ownerPubId;
    this.productName = productName;
    this.coverImageKey = coverImageKey;
  }

  public static CreateProductFilesCommand of(
      List<S3ObjectMeta> certificates,
      List<S3ObjectMeta> images,
      String userSub,
      String productId,
      String ownerPubId,
      String productName,
      String coverImageKey) {
    return CreateProductFilesCommand.builder()
        .certificates(certificates)
        .images(images)
        .userSub(userSub)
        .productId(productId)
        .ownerPubId(ownerPubId)
        .productName(productName)
        .coverImageKey(coverImageKey)
        .build();
  }
}
