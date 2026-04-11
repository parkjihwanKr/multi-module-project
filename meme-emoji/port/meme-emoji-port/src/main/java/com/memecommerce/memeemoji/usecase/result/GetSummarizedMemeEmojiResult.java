package com.memecommerce.memeemoji.usecase.result;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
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
  private final String ownerSub;
  private final MemeEmojiStatus status;
  private final Instant createdAt;

  @Builder
  private GetSummarizedMemeEmojiResult(
      String id, String memeId, String emojiId,
      String name, String description, String ownerSub,
      MemeEmojiStatus status, Instant createdAt) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.trimToNull(description);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.status = ValidationAssert.requireNonNull("status", status);
    this.createdAt = ValidationAssert.requireNonNull("createdAt", createdAt);
  }

  public static GetSummarizedMemeEmojiResult from(MemeEmoji memeEmoji) {
    ValidationAssert.requireNonNull("memeEmoji", memeEmoji);

    return GetSummarizedMemeEmojiResult.builder()
        .id(memeEmoji.getId())
        .memeId(memeEmoji.getMemeId())
        .emojiId(memeEmoji.getEmojiId())
        .name(memeEmoji.getName())
        .description(memeEmoji.getDescription())
        .ownerSub(memeEmoji.getOwnerSub())
        .status(memeEmoji.getStatus())
        .createdAt(memeEmoji.getCreatedAt())
        .build();
  }
}
