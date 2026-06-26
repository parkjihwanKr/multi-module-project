package com.memecommerce.file.port.export.usecase.command.memeemoji;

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
      String userSub, String memeEmojiId, List<FileItem> fileRequests) {
    this.userSub = userSub;
    this.memeEmojiId = memeEmojiId;
    this.fileRequests = fileRequests;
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
    private FileItem(long size, String mimeType, String fileKey, String originalFilename,
        Boolean isPrimary) {
      this.size = size;
      this.mimeType = mimeType;
      this.fileKey = fileKey;
      this.originalFilename = originalFilename;
      this.isPrimary = isPrimary;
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
