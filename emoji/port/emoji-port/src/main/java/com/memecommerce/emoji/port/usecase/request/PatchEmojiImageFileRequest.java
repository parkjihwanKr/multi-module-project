package com.memecommerce.emoji.port.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.contract.response.UseCaseSupport;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchEmojiImageFileRequest {
  private static final long MAX_SIZE = 10 * 1024 * 1024L;
  private static final int MAX_MIME_TYPE_LENGTH = 100;
  private static final int MAX_FILE_KEY_LENGTH = 500;
  private static final int MAX_ORIGINAL_FILENAME_LENGTH = 255;

  private final String emojiId;
  private final String imageId;
  private final String sub;
  private final String role;
  private final long size;
  private final String mimeType;
  private final String fileKey;
  private final String originalFilename;
  private final Boolean isPrimary;

  @Builder
  private PatchEmojiImageFileRequest(
      String emojiId, String imageId, String sub, String role,
      long size, String mimeType, String fileKey,
      String originalFilename, Boolean isPrimary) {

    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.imageId = ValidationAssert.requireNonBlank("imageId", imageId);
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.role = ValidationAssert.requireNonBlank("role", role);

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

    this.size = size;
    this.mimeType = normalizedMimeType;
    this.fileKey = normalizedFileKey;
    this.originalFilename = normalizedOriginalFilename;
    this.isPrimary = isPrimary;
  }

  public static PatchEmojiImageFileRequest of(
      String emojiId, String imageId, String sub, String role,
      long size, String mimeType,
      String fileKey, String originalFilename, Boolean isPrimary) {
    return PatchEmojiImageFileRequest.builder()
        .emojiId(emojiId)
        .imageId(imageId)
        .sub(sub)
        .role(role)
        .size(size)
        .mimeType(mimeType)
        .fileKey(fileKey)
        .originalFilename(originalFilename)
        .isPrimary(isPrimary)
        .build();
  }
}