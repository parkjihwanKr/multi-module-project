package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiImageStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiImageResponse {
  private final String id;
  private final String fileId;
  private final String fileKey;
  private final String originalFilename;
  private final String mimeType;
  private final Long size;
  private final boolean primary;
  private final String status;
  private final String rejectReason;

  @Builder
  private PatchEmojiImageResponse(
      String id,
      String fileId,
      String fileKey,
      String originalFilename,
      String mimeType,
      Long size,
      boolean primary,
      String status,
      String rejectReason) {
    this.id = id;
    this.fileId = fileId;
    this.fileKey = fileKey;
    this.originalFilename = originalFilename;
    this.mimeType = mimeType;
    this.size = size;
    this.primary = primary;
    this.status = status;
    this.rejectReason = rejectReason;
  }

  public static PatchEmojiImageResponse from(EmojiImageRef emojiImageRef){
    EmojiImageStatus status = emojiImageRef.getStatus();
    return PatchEmojiImageResponse.builder()
        .id(emojiImageRef.getId())
        .fileId(emojiImageRef.getFileId())
        .fileKey(emojiImageRef.getFileKey())
        .originalFilename(emojiImageRef.getOriginalFilename())
        .mimeType(emojiImageRef.getMimeType())
        .size(emojiImageRef.getSize())
        .primary(Boolean.TRUE.equals(emojiImageRef.isPrimary()))
        .status(status == null ? null : status.getCode())
        .rejectReason(emojiImageRef.getRejectReason())
        .build();
  }
}
