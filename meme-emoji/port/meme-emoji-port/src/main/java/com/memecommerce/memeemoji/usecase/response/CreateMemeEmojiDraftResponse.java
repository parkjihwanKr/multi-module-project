package com.memecommerce.memeemoji.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmoji;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftResponse {
  private final String id;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final String status;
  private final BigDecimal amount;
  private final BigDecimal price;
  private final String createdAt;

  @Builder
  private CreateMemeEmojiDraftResponse(
      String id,
      String ownerSub,
      String emojiIllustrator,
      MemeEmojiStatus status,
      BigDecimal amount,
      BigDecimal price,
      Instant createdAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.status = status == null ? null : status.getCode();
    this.amount = amount;
    this.price = price;
    this.createdAt = createdAt == null ? null : DateTimeFormatter.ISO_INSTANT.format(createdAt);
  }

  public static CreateMemeEmojiDraftResponse from(MemeEmoji memeEmoji) {
    return CreateMemeEmojiDraftResponse.builder()
        .id(memeEmoji.getId())
        .ownerSub(memeEmoji.getOwnerSub())
        .emojiIllustrator(memeEmoji.getEmojiIllustrator())
        .status(memeEmoji.getStatus())
        .amount(memeEmoji.getAmount())
        .price(memeEmoji.getPrice())
        .createdAt(memeEmoji.getCreatedAt())
        .build();
  }
}
