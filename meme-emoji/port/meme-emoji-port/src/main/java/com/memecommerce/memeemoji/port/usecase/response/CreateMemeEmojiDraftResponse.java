package com.memecommerce.memeemoji.port.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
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
      MemeEmojiPackStatus status,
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

  public static CreateMemeEmojiDraftResponse from(MemeEmojiPack memeEmojiPack) {
    return CreateMemeEmojiDraftResponse.builder()
        .id(memeEmojiPack.getId())
        .ownerSub(memeEmojiPack.getOwnerSub())
        .emojiIllustrator(memeEmojiPack.getEmojiIllustrator())
        .status(memeEmojiPack.getStatus())
        .amount(memeEmojiPack.getAmount())
        .price(memeEmojiPack.getPrice())
        .createdAt(memeEmojiPack.getCreatedAt())
        .build();
  }
}
