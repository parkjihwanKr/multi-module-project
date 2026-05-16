package com.memecommerce.file.port.usecase.command.post;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class ReplacePostImageFilesCommand {
  private final List<String> deleteFileKeys;
  private final List<S3ObjectMeta> fileMetaList;
  private final String userSub;
  private final String nickname;

  @Builder
  private ReplacePostImageFilesCommand(
      List<String> deleteFileKeys,
      List<S3ObjectMeta> fileMetaList,
      String userSub,
      String nickname) {
    this.deleteFileKeys = deleteFileKeys == null ? List.of() : List.copyOf(deleteFileKeys);
    this.fileMetaList = fileMetaList == null ? List.of() : List.copyOf(fileMetaList);
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.nickname = ValidationAssert.requireNonBlank("nickname", nickname);
  }

  public static ReplacePostImageFilesCommand of(
      List<String> deleteFileKeys,
      List<S3ObjectMeta> fileMetaList,
      String userSub,
      String nickname) {
    return ReplacePostImageFilesCommand.builder()
        .deleteFileKeys(deleteFileKeys)
        .fileMetaList(fileMetaList)
        .userSub(userSub)
        .nickname(nickname)
        .build();
  }
}
