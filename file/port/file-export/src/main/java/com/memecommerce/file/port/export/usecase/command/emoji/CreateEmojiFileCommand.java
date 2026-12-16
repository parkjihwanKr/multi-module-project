package com.memecommerce.file.port.export.usecase.command.emoji;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateEmojiFileCommand {

  private final String userSub;
  private final String pubId;
  private final String nickname;
  private final List<CreateEmojiFileItemCommand> fileRequests;

  @Builder
  private CreateEmojiFileCommand(
      String userSub,
      String pubId,
      String nickname,
      List<CreateEmojiFileItemCommand> fileRequests) {

    this.userSub = userSub;
    this.pubId = pubId;
    this.nickname = nickname;
    this.fileRequests = fileRequests;
  }

  public static CreateEmojiFileCommand of(
      String userSub,
      String pubId,
      String nickname,
      List<CreateEmojiFileItemCommand> fileRequests) {
    return CreateEmojiFileCommand.builder()
        .userSub(userSub)
        .pubId(pubId)
        .nickname(nickname)
        .fileRequests(fileRequests)
        .build();
  }
}
