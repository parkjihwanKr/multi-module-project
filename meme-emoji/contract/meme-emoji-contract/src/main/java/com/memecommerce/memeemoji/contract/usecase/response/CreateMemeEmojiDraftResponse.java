package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.memeemoji.domain.entity.MemeEmojiPack;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftResponse {
  private final String id;
  private final String ownerSub;
  private final String emojiIllustrator;
  private final String status;
  private final BigDecimal price;
  private final List<String> tags;
  private final Boolean searchable;
  private final Long searchBoostScore;
  private final String saleStartAt;
  private final String saleEndAt;
  private final Integer requestLimit;
  private final String createdAt;

  @Builder
  private CreateMemeEmojiDraftResponse(
      String id,
      String ownerSub,
      String emojiIllustrator,
      MemeEmojiPackStatus status,
      BigDecimal price,
      List<String> tags,
      Boolean searchable,
      Long searchBoostScore,
      Instant saleStartAt,
      Instant saleEndAt,
      Integer requestLimit,
      Instant createdAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.emojiIllustrator = emojiIllustrator;
    this.status = status == null ? null : status.getCode();
    this.price = price;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.saleStartAt = saleStartAt == null ? null : DateTimeFormatter.ISO_INSTANT.format(saleStartAt);
    this.saleEndAt = saleEndAt == null ? null : DateTimeFormatter.ISO_INSTANT.format(saleEndAt);
    this.requestLimit = requestLimit;
    this.createdAt = createdAt == null ? null : DateTimeFormatter.ISO_INSTANT.format(createdAt);
  }

  public static CreateMemeEmojiDraftResponse from(MemeEmojiPack memeEmojiPack) {
    return CreateMemeEmojiDraftResponse.builder()
        .id(memeEmojiPack.getId())
        .ownerSub(memeEmojiPack.getOwnerSub())
        .emojiIllustrator(memeEmojiPack.getEmojiIllustrator())
        .status(memeEmojiPack.getStatus())
        .price(memeEmojiPack.getPrice())
        .tags(memeEmojiPack.getTags().stream().map(tag -> tag.getCode()).toList())
        .searchable(memeEmojiPack.isSearchable())
        .searchBoostScore(memeEmojiPack.getSearchBoostScore())
        .saleStartAt(memeEmojiPack.getSaleStartAt())
        .saleEndAt(memeEmojiPack.getSaleEndAt())
        .requestLimit(memeEmojiPack.getRequestLimit())
        .createdAt(memeEmojiPack.getCreatedAt())
        .build();
  }
}
