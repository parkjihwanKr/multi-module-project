package com.memecommerce.memeemoji.port.usecase.request.image;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class ImageOneRequest {

  private final long size;
  private final String mimeType;
  private final String fileKey;
  private final String originalFilename;
  private final Boolean isPrimary;

  @Builder
  private ImageOneRequest(
      long size,
      String mimeType,
      String fileKey,
      String originalFilename,
      Boolean isPrimary) {
    MemeEmojiAssert.requireImageFileSize(size);

    String normalizedMimeType = ValidationAssert.trimToNull(mimeType);
    String normalizedFileKey = ValidationAssert.trimToNull(fileKey);
    String normalizedOriginalFilename = ValidationAssert.trimToNull(originalFilename);

    ValidationAssert.requireNonNull("isPrimary", isPrimary);
    MemeEmojiAssert.requireImageMetadata(
        normalizedMimeType, normalizedFileKey, normalizedOriginalFilename);

    this.size = size;
    this.mimeType = normalizedMimeType;
    this.fileKey = normalizedFileKey;
    this.originalFilename = normalizedOriginalFilename;
    this.isPrimary = isPrimary;
  }

  public static ImageOneRequest of(
      long size,
      String mimeType,
      String fileKey,
      String originalFilename,
      Boolean isPrimary) {
    return ImageOneRequest.builder()
        .size(size)
        .mimeType(mimeType)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .isPrimary(isPrimary)
        .build();
  }

  public boolean isPrimary() {
    return Boolean.TRUE.equals(isPrimary);
  }
}
