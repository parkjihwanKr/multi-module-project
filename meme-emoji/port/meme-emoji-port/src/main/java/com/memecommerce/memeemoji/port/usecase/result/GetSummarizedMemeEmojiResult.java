package com.memecommerce.memeemoji.port.usecase.result;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.time.Instant;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetSummarizedMemeEmojiResult {
  private final String id;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final MemeEmojiPackStatus status;
  private final Instant createdAt;

  @Builder
  private GetSummarizedMemeEmojiResult(
      String id, String memeId, String emojiId,
      String name, String description, MemeEmojiPackStatus status, Instant createdAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.trimToNull(description);
    this.status = ValidationAssert.requireNonNull("status", status);
    this.createdAt = ValidationAssert.requireNonNull("createdAt", createdAt);
  }

  public static GetSummarizedMemeEmojiResult from(MemeEmojiPack memeEmojiPack) {
    ValidationAssert.requireNonNull("memeEmojiPack", memeEmojiPack);

    return GetSummarizedMemeEmojiResult.builder()
        .id(memeEmojiPack.getId())
        .memeId(memeEmojiPack.getMemeId())
        .emojiId(memeEmojiPack.getEmojiId())
        .name(memeEmojiPack.getName())
        .description(memeEmojiPack.getDescription())
        .status(memeEmojiPack.getStatus())
        .createdAt(memeEmojiPack.getCreatedAt())
        .build();
  }
}
