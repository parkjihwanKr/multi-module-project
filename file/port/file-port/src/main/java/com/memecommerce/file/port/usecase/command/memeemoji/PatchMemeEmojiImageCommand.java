package com.memecommerce.file.port.usecase.command.memeemoji;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.file.domain.exception.FileCustomException;
import com.memecommerce.file.domain.exception.FileExceptionCode;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiImageCommand {

  private final String userSub;
  private final String memeEmojiId;
  private final List<FileItem> fileRequests;

  @Builder
  private PatchMemeEmojiImageCommand(
      String userSub,
      String memeEmojiId,
      List<FileItem> fileRequests) {
    this.userSub = ValidationAssert.requireNonBlank("userSub", userSub);
    this.memeEmojiId = ValidationAssert.requireNonBlank("memeEmojiId", memeEmojiId);
    if (fileRequests == null || fileRequests.isEmpty()) {
      throw new FileCustomException(FileExceptionCode.INVALID_FILES_EMPTY);
    }
    this.fileRequests = List.copyOf(fileRequests);
  }

  public static PatchMemeEmojiImageCommand of(
      String userSub,
      String memeEmojiId,
      List<FileItem> fileRequests) {
    return PatchMemeEmojiImageCommand.builder()
        .userSub(userSub)
        .memeEmojiId(memeEmojiId)
        .fileRequests(fileRequests)
        .build();
  }

  @Getter
  public static class FileItem {
    private final long size;
    private final String mimeType;
    private final String fileKey;
    private final String originalFilename;
    private final Boolean isPrimary;

    @Builder
    private FileItem(
        long size, String mimeType, String fileKey,
        String originalFilename, Boolean isPrimary) {
      ValidationAssert.requireTrue(size > 0, "file size must be greater than 0");
      this.size = size;
      this.mimeType = ValidationAssert.requireNonBlank("mimeType", mimeType);
      this.fileKey = ValidationAssert.requireNonBlank("fileKey", fileKey);
      this.originalFilename =
          ValidationAssert.requireNonBlank("originalFilename", originalFilename);
      this.isPrimary = ValidationAssert.requireNonNull("isPrimary", isPrimary);
    }

    public static FileItem of(
        long size, String mimeType, String fileKey,
        String originalFilename, Boolean isPrimary) {
      return FileItem.builder()
          .size(size)
          .mimeType(mimeType)
          .fileKey(fileKey)
          .originalFilename(originalFilename)
          .isPrimary(isPrimary)
          .build();
    }
  }
}
