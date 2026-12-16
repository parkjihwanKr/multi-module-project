package com.memecommerce.file.port.export.usecase.command.post;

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
    this.fileMetaList = fileMetaList;
    this.userSub = userSub;
    this.nickname = nickname;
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
