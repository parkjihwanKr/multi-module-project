package com.memecommerce.file.port.export.usecase.command.emoji;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiFileCommand {

  private final String userSub;
  private final String pubId;
  private final String nickname;
  private final List<String> deleteFileKeys;
  private final List<PatchEmojiFileItemCommand> fileRequests;

  @Builder
  public PatchEmojiFileCommand(
      String userSub,
      String pubId,
      String nickname,
      List<String> deleteFileKeys,
      List<PatchEmojiFileItemCommand> fileRequests) {
    this.userSub = userSub;
    this.pubId = pubId;
    this.nickname = nickname;
    this.deleteFileKeys = deleteFileKeys;
    this.fileRequests = fileRequests;
  }

  public static PatchEmojiFileCommand of(
      String userSub,
      String pubId,
      String nickname,
      List<String> deleteFileKeys,
      List<PatchEmojiFileItemCommand> fileRequests) {
    return PatchEmojiFileCommand.builder()
        .userSub(userSub)
        .pubId(pubId)
        .nickname(nickname)
        .deleteFileKeys(deleteFileKeys)
        .fileRequests(fileRequests)
        .build();
  }
}
