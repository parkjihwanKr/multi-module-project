package com.memecommerce.file.port.usecase.command.emoji;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateEmojiFileItemCommand {

  private final long size;
  private final String mimeType;
  private final String fileKey;
  private final String originalFilename;

  @Builder
  private CreateEmojiFileItemCommand(
      long size,
      String mimeType,
      String fileKey,
      String originalFilename) {

    ValidationAssert.requireTrue(size > 0, "size must be greater than 0");
    this.size = size;
    this.mimeType = ValidationAssert.requireNonBlank("mimeType", mimeType);
    this.fileKey = ValidationAssert.requireNonBlank("fileKey", fileKey);
    this.originalFilename =
        ValidationAssert.requireNonBlank("originalFilename", originalFilename);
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