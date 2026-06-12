package com.memecommerce.file.port.usecase.command.memeemoji;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class DeleteMemeEmojiImageCommand {
  private final String userSub;
  private final List<String> fileKeys;

  @Builder
  private DeleteMemeEmojiImageCommand(String userSub, List<String> fileKeys) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.fileKeys = fileKeys == null ? List.of() : List.copyOf(fileKeys);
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
