package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchEmojiImageCommand {
  private final String id;
  private final String fileId;
  private final String fileKey;
  private final String originalFilename;
  private final String contentType;
  private final Long size;
  private final Boolean isPrimary;
  private final EmojiImageStatus status;
  private final String rejectReason;

  @Builder
  private PatchEmojiImageCommand(
      String id, String fileId, String fileKey, String originalFilename,
      String contentType, Long size, Boolean isPrimary,
      EmojiImageStatus status, String rejectReason) {
    this.id = id == null || id.isBlank() ? fileId : id;
    this.fileId = ValidationAssert.requireNonBlank("fileId", fileId);
    this.fileKey = ValidationAssert.requireNonBlank("fileKey", fileKey);
    this.originalFilename = ValidationAssert.requireNonBlank("originalFilename", originalFilename);
    this.contentType = ValidationAssert.requireNonBlank("contentType", contentType);
    this.size = size;
    this.isPrimary = isPrimary;
    this.status = status == null ? EmojiImageStatus.PENDING : status;
    this.rejectReason = rejectReason;
  }

  public static PatchEmojiImageCommand of(
      String id, String fileId, String fileKey, String originalFilename,
      String contentType, Long size, Boolean isPrimary) {
    return of(id, fileId, fileKey, originalFilename, contentType, size, isPrimary, null, null);
  }

  public static PatchEmojiImageCommand of(
      String id, String fileId, String fileKey, String originalFilename,
      String contentType, Long size, Boolean isPrimary,
      EmojiImageStatus status, String rejectReason) {
    return PatchEmojiImageCommand.builder()
        .id(id)
        .fileId(fileId)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .contentType(contentType)
        .size(size)
        .isPrimary(isPrimary)
        .status(status)
        .rejectReason(rejectReason)
        .build();
  }
}
