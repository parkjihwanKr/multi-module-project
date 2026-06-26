package com.memecommerce.file.port.export.usecase.command.emoji;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteEmojiFileCommand {
  private final String userSub;
  private final List<String> fileKeys;

  @Builder
  private DeleteEmojiFileCommand(String userSub, List<String> fileKeys) {
    this.userSub = userSub;
    this.fileKeys = fileKeys;
  }

  public boolean isEmpty() {
    return fileKeys.isEmpty();
  }

  public static DeleteEmojiFileCommand of(String userSub, List<String> fileKeys) {
    return DeleteEmojiFileCommand.builder()
        .userSub(userSub)
        .fileKeys(fileKeys)
        .build();
  }
}
