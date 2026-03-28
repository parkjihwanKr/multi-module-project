package com.memecommerce.file.port.usecase.command.product;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ReplaceProductFilesCommand {

  private final List<S3ObjectMeta> certificates;
  private final List<S3ObjectMeta> images;
  private final String userSub;
  private final String nickname;

  @Builder
  private ReplaceProductFilesCommand(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images,
      String userSub, String nickname) {

    ValidationAssert.requireNonBlank("userSub", userSub);
    ValidationAssert.requireNonBlank("nickname", nickname);

    this.certificates = certificates == null ? List.of() : List.copyOf(certificates);
    this.images = images == null ? List.of() : List.copyOf(images);
    this.userSub = userSub;
    this.nickname = nickname;
  }

  public static ReplaceProductFilesCommand of(
      List<S3ObjectMeta> certificates, List<S3ObjectMeta> images,
      String userSub, String nickname) {
    return ReplaceProductFilesCommand.builder()
        .certificates(certificates)
        .images(images)
        .userSub(userSub)
        .nickname(nickname)
        .build();
  }
}
