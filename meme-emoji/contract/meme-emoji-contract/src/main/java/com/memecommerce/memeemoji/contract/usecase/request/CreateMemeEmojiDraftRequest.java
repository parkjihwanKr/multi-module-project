package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftRequest {
  private final String sub;
  private final String memeId;
  private final String emojiId;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final List<CatalogTag> tags;
  private final Boolean searchable;

  @Builder
  private CreateMemeEmojiDraftRequest(
      String sub, String memeId, String emojiId, String name,
      String description, String details, String price,
      String saleStartAt, String saleEndAt,
      List<String> tags, Boolean searchable) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.price = ValidationAssert.requirePositivePrice(price);

    this.saleStartAt = ValidationAssert.requireInstant("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireInstant("saleEndAt", saleEndAt);
    this.tags = CatalogTag.listOf(tags);
    this.searchable = ValidationAssert.requireNonNull("searchable", searchable);
  }

  public static CreateMemeEmojiDraftRequest of(
      String sub, String memeId, String emojiId, String name,
      String description, String details, String price,
      String saleStartAt, String saleEndAt,
      List<String> tags, Boolean searchable) {
    return CreateMemeEmojiDraftRequest.builder()
        .sub(sub)
        .memeId(memeId)
        .emojiId(emojiId)
        .name(name)
        .description(description)
        .details(details)
        .price(price)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .tags(tags)
        .searchable(searchable)
        .build();
  }
}
