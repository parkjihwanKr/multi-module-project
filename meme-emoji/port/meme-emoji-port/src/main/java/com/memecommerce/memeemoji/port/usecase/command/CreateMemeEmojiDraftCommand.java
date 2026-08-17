package com.memecommerce.memeemoji.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiImageRef;
import com.memecommerce.memeemoji.port.usecase.support.MemeEmojiAssert;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateMemeEmojiDraftCommand {
  private final String ownerSub;
  private final String memeEmojiPackId;
  private final String memeId;
  private final String emojiId;
  private final String emojiIllustrator;
  private final String name;
  private final String description;
  private final String details;
  private final BigDecimal price;
  private final List<MemeEmojiImageRef> memeEmojiImageRefs;
  private final Instant now;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final List<CatalogTag> tags;
  private final Boolean searchable;
  private final Long searchBoostScore;
  private final String catalogOutboxId;
  private final String catalogPayloadToJson;

  @Builder
  private CreateMemeEmojiDraftCommand(
      String ownerSub, String memeEmojiPackId, String memeId,
      String emojiId, String emojiIllustrator, String name,
      String description, String details, BigDecimal price,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      Instant now, Instant saleStartAt, Instant saleEndAt,
      List<CatalogTag> tags, Boolean searchable, Long searchBoostScore,
      String catalogOutboxId, String catalogPayloadToJson) {
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.memeEmojiPackId
        = ValidationAssert.requireNonBlank("memeEmojiPackId", memeEmojiPackId);
    this.memeId = ValidationAssert.requireNonBlank("memeId", memeId);
    this.emojiId = ValidationAssert.requireNonBlank("emojiId", emojiId);
    this.emojiIllustrator = ValidationAssert.requireNonBlank("emojiIllustrator", emojiIllustrator);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.price = ValidationAssert.requirePositive("price", price);
    this.memeEmojiImageRefs = MemeEmojiAssert.requireMemeEmojiImageRefs(memeEmojiImageRefs);
    this.now = now;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.searchable = ValidationAssert.requireNonNull("searchable", searchable);
    this.searchBoostScore = ValidationAssert.requireNonNegative(
        "searchBoostScore",
        searchBoostScore == null ? 0L : searchBoostScore);
    this.catalogOutboxId = ValidationAssert.requireNonNull("catalogOutboxId", catalogOutboxId);
    this.catalogPayloadToJson
        = ValidationAssert.requireNonNull("catalogPayloadToJson", catalogPayloadToJson);
  }

  public static CreateMemeEmojiDraftCommand of(
      String ownerSub, String memeEmojiPackId, String memeId,
      String emojiId, String emojiIllustrator, String name,
      String description, String details, BigDecimal price,
      List<MemeEmojiImageRef> memeEmojiImageRefs,
      Instant now, Instant saleStartAt, Instant saleEndAt,
      List<CatalogTag> tags, Boolean searchable, Long searchBoostScore,
      String catalogOutboxId, String catalogPayloadToJson) {
    return CreateMemeEmojiDraftCommand.builder()
        .ownerSub(ownerSub)
        .memeEmojiPackId(memeEmojiPackId)
        .memeId(memeId)
        .emojiId(emojiId)
        .emojiIllustrator(emojiIllustrator)
        .name(name)
        .description(description)
        .details(details)
        .memeEmojiImageRefs(memeEmojiImageRefs)
        .price(price)
        .catalogPayloadToJson(catalogPayloadToJson)
        .now(now)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .catalogOutboxId(catalogOutboxId)
        .build();
  }
}
