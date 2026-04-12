package com.memecommerce.memeemoji.usecase.request.image;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.usecase.constants.MemeEmojiImageRequestConstants;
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
    ValidationAssert.requireTrue(size > 0, "파일 크기는 0보다 커야 합니다.");
    ValidationAssert.requireTrue(
        size <= MemeEmojiImageRequestConstants.MAX_SIZE,
        "파일 크기는 10MB 이하여야 합니다.");

    String normalizedMimeType = trimToNull(mimeType);
    String normalizedFileKey = trimToNull(fileKey);
    String normalizedOriginalFilename = trimToNull(originalFilename);

    ValidationAssert.requireNonBlank("mimeType", normalizedMimeType);
    ValidationAssert.requireNonBlank("fileKey", normalizedFileKey);
    ValidationAssert.requireNonBlank("originalFilename", normalizedOriginalFilename);
    ValidationAssert.requireNonNull("isPrimary", isPrimary);

    ValidationAssert.requireTrue(
        normalizedMimeType.length() <= MemeEmojiImageRequestConstants.MAX_MIME_TYPE_LENGTH,
        "mimeType 길이는 100자 이하여야 합니다.");
    ValidationAssert.requireTrue(
        normalizedFileKey.length() <= MemeEmojiImageRequestConstants.MAX_FILE_KEY_LENGTH,
        "fileKey 길이는 500자 이하여야 합니다.");
    ValidationAssert.requireTrue(
        normalizedOriginalFilename.length()
            <= MemeEmojiImageRequestConstants.MAX_ORIGINAL_FILENAME_LENGTH,
        "originalFilename 길이는 255자 이하여야 합니다.");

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

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }

    String trimmed = value.trim();
    return trimmed.isBlank() ? null : trimmed;
  }
}
