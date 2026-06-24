package com.memecommerce.emoji.port.usecase.response;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.emoji.domain.entity.EmojiPack;
import com.memecommerce.emoji.domain.entity.EmojiImageRef;
import java.util.List;
import lombok.Getter;

@Getter
public final class CreateEmojiPackResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String status;
  private final String ownerSub;
  private final String price;
  private final List<String> tags;
  private final String saleStartAt;
  private final String saleEndAt;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String primaryImageKey;
  private final boolean derivative;
  private final String createdAt;
  private final String updatedAt;
  private final List<EmojiImageRef> emojiImageRefs;

  public CreateEmojiPackResponse(
      String id,
      String name,
      String description,
      String status,
      String ownerSub,
      String price,
      List<String> tags,
      String saleStartAt,
      String saleEndAt,
      boolean searchable,
      Long searchBoostScore,
      String primaryImageKey,
      boolean derivative,
      String createdAt,
      String updatedAt,
      List<EmojiImageRef> emojiImageRefs
  ) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.status = status;
    this.ownerSub = ownerSub;
    this.price = price;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.primaryImageKey = primaryImageKey;
    this.derivative = derivative;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
    this.emojiImageRefs = emojiImageRefs == null ? List.of() : List.copyOf(emojiImageRefs);
  }

  public static CreateEmojiPackResponse from(EmojiPack emojiPack) {
    return new CreateEmojiPackResponse(
        emojiPack.getId(),
        emojiPack.getName(),
        emojiPack.getDescription(),
        emojiPack.getStatus() == null ? null : emojiPack.getStatus().getCode(),
        emojiPack.getOwnerSub(),
        emojiPack.getPrice() == null ? null : emojiPack.getPrice().toPlainString(),
        emojiPack.getTags().stream().map(CatalogTag::getCode).toList(),
        UseCaseSupport.isoInstant(emojiPack.getSaleStartAt()),
        UseCaseSupport.isoInstant(emojiPack.getSaleEndAt()),
        emojiPack.isSearchable(),
        emojiPack.getSearchBoostScore(),
        emojiPack.getPrimaryImageKey(),
        emojiPack.isDerivative(),
        UseCaseSupport.isoInstant(emojiPack.getCreatedAt()),
        UseCaseSupport.isoInstant(emojiPack.getUpdatedAt()),
        emojiPack.getEmojiImageRefs()
    );
  }
}
