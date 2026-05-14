package com.memecommerce.file.port.usecase.command.post;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CreatePostImageFilesCommand {
  private final List<S3ObjectMeta> fileMetaList;
  private final String userSub;
  private final String nickname;

  @Builder
  private CreatePostImageFilesCommand(
      List<S3ObjectMeta> fileMetaList, String userSub, String nickname) {
    this.fileMetaList = List.copyOf(ValidationAssert.requireNonNull("fileMetaList", fileMetaList));
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.nickname = ValidationAssert.requireNonBlank("nickname", nickname);
  }

  public static CreatePostImageFilesCommand of(
      List<S3ObjectMeta> fileMetaList, String userSub, String nickname) {
    return CreatePostImageFilesCommand.builder()
        .fileMetaList(fileMetaList)
        .userSub(userSub)
        .nickname(nickname)
        .build();
  }
}
