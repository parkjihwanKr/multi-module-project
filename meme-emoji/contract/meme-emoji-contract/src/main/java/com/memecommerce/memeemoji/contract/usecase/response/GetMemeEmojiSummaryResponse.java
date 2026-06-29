package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.contract.response.UseCaseSupport;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetMemeEmojiSummaryResponse {
  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String status;
  private final String createdAt;

  @Builder
  private GetMemeEmojiSummaryResponse(
      String id,
      String memeId,
      String emojiId,
      String name,
      String description,
      String status,
      Instant createdAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.trimToNull(description);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
  }

  public static GetMemeEmojiSummaryResponse of(
      String id,
      String memeId,
      String emojiId,
      String name,
      String description,
      String status,
      Instant createdAt) {
    return GetMemeEmojiSummaryResponse.builder()
        .id(id)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .status(status)
        .createdAt(createdAt)
        .build();
  }
}