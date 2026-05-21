package com.memecommerce.file.port.usecase.command.emoji;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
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
  private PatchEmojiFileCommand(
      String userSub, String pubId, String nickname,
      List<String> deleteFileKeys, List<PatchEmojiFileItemCommand> fileRequests) {

    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.pubId = ValidationAssert.requireNonBlank("pubId", pubId);
    this.nickname = ValidationAssert.requireNonBlank("nickname", nickname);
    if (deleteFileKeys == null || deleteFileKeys.isEmpty())
      throw new FileCustomException(
          FileExceptionCode.INVALID_FILES_EMPTY, "삭제할 파일 키들이 존재하지 않습니다.");
    this.deleteFileKeys = deleteFileKeys;
    if (fileRequests.isEmpty())
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    this.fileRequests = fileRequests;
  }

  public static PatchEmojiFileCommand of(
      String userSub, String pubId,
      String nickname, List<String> deleteFileKeys,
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