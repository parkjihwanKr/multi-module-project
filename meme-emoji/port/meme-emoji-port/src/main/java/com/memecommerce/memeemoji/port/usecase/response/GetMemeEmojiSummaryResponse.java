package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.memeemoji.port.usecase.result.GetSummarizedMemeEmojiResult;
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
      String id, String memeId, String emojiId, String name,
      String description, String status, Instant createdAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.trimToNull(description);
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
  }

  public static GetMemeEmojiSummaryResponse from(GetSummarizedMemeEmojiResult result) {
    ValidationAssert.requireNonNull("result", result);

    return GetMemeEmojiSummaryResponse.builder()
        .id(result.getId())
        .memeId(result.getMemeId())
        .emojiId(result.getEmojiId())
        .name(result.getName())
        .description(result.getDescription())
        .status(result.getStatus().getCode())
        .createdAt(result.getCreatedAt())
        .build();
  }
}
