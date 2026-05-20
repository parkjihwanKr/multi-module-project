package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiImageRequest {
  private static final long MAX_SIZE = 10 * 1024 * 1024L;
  private static final int MAX_MIME_TYPE_LENGTH = 100;
  private static final int MAX_FILE_KEY_LENGTH = 500;
  private static final int MAX_ORIGINAL_FILENAME_LENGTH = 255;

  private final String id;
  private final long size;
  private final String mimeType;
  private final String fileKey;
  private final String originalFilename;
  private final Boolean isPrimary;

  @Builder
  private PatchEmojiImageRequest(
      String id, long size, String mimeType, String fileKey,
      String originalFilename, Boolean isPrimary) {

    ValidationAssert.requireTrue(
        size > 0, "size must be greater than 0");
    ValidationAssert.requireTrue(
        size <= MAX_SIZE, "size must be less than or equal to 10MB");

    String normalizedMimeType = trimToNull(mimeType);
    String normalizedFileKey = trimToNull(fileKey);
    String normalizedOriginalFilename = trimToNull(originalFilename);

    ValidationAssert.requireNonBlank(
        "normalizedMimeType", normalizedMimeType);
    ValidationAssert.requireNonBlank(
        "normalizedFileKey", normalizedFileKey);
    ValidationAssert.requireNonBlank(
        "normalizedOriginalFilename", normalizedOriginalFilename);

    ValidationAssert.requireTrue(
        normalizedMimeType.length() <= MAX_MIME_TYPE_LENGTH,
        "mimeType length must be less than or equal to 100");

    ValidationAssert.requireTrue(
        normalizedFileKey.length() <= MAX_FILE_KEY_LENGTH,
        "fileKey length must be less than or equal to 500");

    ValidationAssert.requireTrue(
        normalizedOriginalFilename.length() <= MAX_ORIGINAL_FILENAME_LENGTH,
        "originalFilename length must be less than or equal to 255");

    this.id = trimToNull(id);
    this.size = size;
    this.mimeType = normalizedMimeType;
    this.fileKey = normalizedFileKey;
    this.originalFilename = normalizedOriginalFilename;
    this.isPrimary = isPrimary;
  }

  public static PatchEmojiImageRequest of(
      String id, long size, String mimeType,
      String fileKey, String originalFilename, Boolean isPrimary) {
    return PatchEmojiImageRequest.builder()
        .id(id)
        .size(size)
        .mimeType(mimeType)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .isPrimary(isPrimary)
        .build();
  }

  private static String trimToNull(String value) {
    if (value == null) {
      return null;
    }
    String trimmed = value.trim();
    return trimmed.isEmpty() ? null : trimmed;
  }
}
