package com.memecommerce.file.port.usecase.command.emoji;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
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
      String userSub, String pubId,
      String nickname, List<CreateEmojiFileItemCommand> fileRequests) {

    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.pubId = ValidationAssert.requireNonBlank("pubId", pubId);
    this.nickname = ValidationAssert.requireNonBlank("nickname", nickname);
    if (fileRequests.isEmpty())
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    this.fileRequests = fileRequests;
  }

  public static CreateEmojiFileCommand of(
      String userSub, String pubId,
      String nickname, List<CreateEmojiFileItemCommand> fileRequests) {
    return CreateEmojiFileCommand.builder()
        .userSub(userSub)
        .pubId(pubId)
        .nickname(nickname)
        .fileRequests(fileRequests)
        .build();
  }
}