package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.contract.response.UseCaseSupport;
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
        size > 0, "이미지 파일 크기는 0보다 커야합니다.");
    ValidationAssert.requireTrue(
        size <= MAX_SIZE, "이미지 파일 크기는 10MB 이하여야합니다.");

    String normalizedMimeType = UseCaseSupport.trimToNull(mimeType);
    String normalizedFileKey = UseCaseSupport.trimToNull(fileKey);
    String normalizedOriginalFilename = UseCaseSupport.trimToNull(originalFilename);

    ValidationAssert.requireNonBlank(
        "normalizedMimeType", normalizedMimeType);
    ValidationAssert.requireNonBlank(
        "normalizedFileKey", normalizedFileKey);
    ValidationAssert.requireNonBlank(
        "normalizedOriginalFilename", normalizedOriginalFilename);

    ValidationAssert.requireTrue(
        normalizedMimeType.length() <= MAX_MIME_TYPE_LENGTH,
        "이미지 MIME 타입은 100자 이하여야합니다.");

    ValidationAssert.requireTrue(
        normalizedFileKey.length() <= MAX_FILE_KEY_LENGTH,
        "이미지 파일 키는 500자 이하여야합니다.");

    ValidationAssert.requireTrue(
        normalizedOriginalFilename.length() <= MAX_ORIGINAL_FILENAME_LENGTH,
        "이미지 원본 파일명은 255자 이하여야합니다.");

    this.id = UseCaseSupport.trimToNull(id);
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
}