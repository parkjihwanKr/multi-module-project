package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.usecase.result.GetSummarizedMemeEmojiResult;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetSummarizedMemeEmojiResponse {
  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final String status;
  private final String createdAt;

  @Builder
  private GetSummarizedMemeEmojiResponse(
      String id, String memeId, String emojiId, String name,
      String description, String ownerSub, String status, Instant createdAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.trimToNull(description);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.createdAt = DateTimeFormatter.ISO_INSTANT.format(
        ValidationAssert.requireNonNull("createdAt", createdAt));
  }

  public static GetSummarizedMemeEmojiResponse from(GetSummarizedMemeEmojiResult result) {
    ValidationAssert.requireNonNull("result", result);

    return GetSummarizedMemeEmojiResponse.builder()
        .id(result.getId())
        .memeId(result.getMemeId())
        .emojiId(result.getEmojiId())
        .name(result.getName())
        .description(result.getDescription())
        .ownerSub(result.getOwnerSub())
        .status(result.getStatus().getCode())
        .createdAt(result.getCreatedAt())
        .build();
  }
}
