package com.memecommerce.file.port.export.usecase.command.product;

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
  private ReplaceProductFilesCommand(List<S3ObjectMeta> certificates, List<S3ObjectMeta> images,
      String userSub, String nickname) {
    this.certificates = certificates;
    this.images = images;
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
