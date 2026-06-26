package com.memecommerce.file.port.export.usecase.command.emoji;

import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateEmojiFileItemCommand {

  private final long size;
  private final String mimeType;
  private final String fileKey;
  private final String originalFilename;

  @Builder
  private CreateEmojiFileItemCommand(long size, String mimeType, String fileKey,
      String originalFilename) {
    this.size = size;
    this.mimeType = mimeType;
    this.fileKey = fileKey;
    this.originalFilename = originalFilename;
  }


  public static CreateEmojiFileItemCommand of(
      long size,
      String mimeType,
      String fileKey,
      String originalFilename) {
    return CreateEmojiFileItemCommand.builder()
        .size(size)
        .mimeType(mimeType)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .build();
  }
}