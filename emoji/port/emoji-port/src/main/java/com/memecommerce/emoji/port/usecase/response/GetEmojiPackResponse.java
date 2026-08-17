package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiPackStatus;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetEmojiPackResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String status;
  private final String ownerSub;
  private final String createdAt;
  private final String updatedAt;
  private final String price;
  private final String ownerNickname;
  private final String saleStartAt;
  private final String saleEndAt;
  private final List<String> tags;
  private final List<EmojiImageRef> emojiImageRefs;
  private final long viewCount;

  @Builder
  private GetEmojiPackResponse(
      String id, String name, String description, EmojiPackStatus status,
      String ownerSub, Instant createdAt, Instant updatedAt,
      List<EmojiImageRef> emojiImageRefs, long viewCount,
      String price, String ownerNickname, Instant saleStartAt, Instant saleEndAt,
      List<CatalogTag> tags) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.status = status.getCode();
    this.ownerSub = ownerSub;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
    this.emojiImageRefs = emojiImageRefs;
    this.viewCount = viewCount;
    this.price = price;
    this.ownerNickname = ownerNickname;
    this.saleStartAt = UseCaseSupport.isoInstant(saleStartAt);
    this.saleEndAt = UseCaseSupport.isoInstant(saleEndAt);
    this.tags = tags.stream().map(CatalogTag::getCode).toList();
  }

  public static GetEmojiPackResponse from(EmojiPack emojiPack, long viewCount) {
    return GetEmojiPackResponse.builder()
        .id(emojiPack.getId())
        .name(emojiPack.getName())
        .description(emojiPack.getDescription())
        .status(emojiPack.getStatus())
        .ownerSub(emojiPack.getOwnerSub())
        .createdAt(emojiPack.getCreatedAt())
        .updatedAt(emojiPack.getUpdatedAt())
        .emojiImageRefs(emojiPack.getEmojiImageRefs())
        .viewCount(viewCount)
        .price(emojiPack.getPrice().toPlainString())
        .ownerNickname(emojiPack.getOwnerNickname())
        .saleStartAt(emojiPack.getSaleStartAt())
        .saleEndAt(emojiPack.getSaleEndAt())
        .tags(emojiPack.getTags())
        .build();
  }
}
