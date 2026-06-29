package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiFinalImageRequest {

  private final String sub;
  private final String memeEmojiId;
  private final String memeEmojiImageId;
  private final String fileId;
  private final String bucket;
  private final String key;
  private final String contentType;
  private final Long size;
  private final boolean primary;

  @Builder
  private PatchMemeEmojiFinalImageRequest(
      String sub, String memeEmojiId, String memeEmojiImageId,
      String fileId, String bucket, String key, String contentType,
      Long size, Boolean primary) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.memeEmojiId = ValidationAssert.requireNonBlank("memeEmojiId", memeEmojiId);
    this.memeEmojiImageId
        = ValidationAssert.requireNonBlank("memeEmojiImageId", memeEmojiImageId);
    this.fileId = ValidationAssert.requireNonBlank("fileId", fileId);
    this.bucket = ValidationAssert.requireNonBlank("bucket", bucket);
    this.key = ValidationAssert.requireNonBlank("key", key);
    this.contentType = ValidationAssert.requireNonBlank("contentType", contentType);
    this.size = ValidationAssert.requirePositive("size", size);
    this.primary = ValidationAssert.requireNonNull("primary", primary);
  }

  public static PatchMemeEmojiFinalImageRequest of(
      String sub, String memeEmojiId, String memeEmojiImageId,
      String fileId, String bucket, String key, String contentType,
      Long size, Boolean primary) {
    return PatchMemeEmojiFinalImageRequest.builder()
        .sub(sub)
        .memeEmojiId(memeEmojiId)
        .memeEmojiImageId(memeEmojiImageId)
        .fileId(fileId)
        .bucket(bucket)
        .key(key)
        .contentType(contentType)
        .size(size)
        .primary(primary)
        .build();
  }
}
