package com.memecommerce.file.port.export.usecase.command.memeemoji;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeEmojiImageCommand {
  private final String userSub;
  private final List<String> fileKeys;

  @Builder
  private DeleteMemeEmojiImageCommand(String userSub, List<String> fileKeys) {
    this.userSub = userSub;
    this.fileKeys = fileKeys;
  }

  public boolean isEmpty() {
    return fileKeys.isEmpty();
  }

  public static DeleteMemeEmojiImageCommand of(String userSub, List<String> fileKeys) {
    return DeleteMemeEmojiImageCommand.builder()
        .userSub(userSub)
        .fileKeys(fileKeys)
        .build();
  }
}
