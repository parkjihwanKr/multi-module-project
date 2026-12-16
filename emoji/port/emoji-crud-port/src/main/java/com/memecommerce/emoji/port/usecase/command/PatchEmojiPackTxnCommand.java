package com.memecommerce.emoji.port.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class PatchEmojiPackTxnCommand {
  private final String id;
  private final String name;
  private final String description;
  private final String ownerSub;
  private final boolean isDerivative;
  private final List<PatchEmojiImageCommand> emojiImageRefList;
  private final List<CatalogTag> tags;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final Long expectedVer;
  private final String catalogPayload;

  @Builder
  private PatchEmojiPackTxnCommand(
      String id, String name, String description, String ownerSub,
      boolean isDerivative, List<PatchEmojiImageCommand> emojiImageRefList,
      List<CatalogTag> tags, BigDecimal price, Instant saleStartAt, Instant saleEndAt,
      boolean searchable, Long searchBoostScore, Long expectedVer, String catalogPayload) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name", name);
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    if (emojiImageRefList == null || emojiImageRefList.isEmpty()) {
      throw new IllegalArgumentException("emojiImageRefList must not be empty");
    }
    this.emojiImageRefList = List.copyOf(emojiImageRefList);
    this.isDerivative = isDerivative;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.price = ValidationAssert.requirePositive("price", price);
    this.saleStartAt = ValidationAssert.requireNonNull("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireNonNull("saleEndAt", saleEndAt);
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore == null ? 0L : searchBoostScore;
    this.expectedVer = expectedVer;
    this.catalogPayload = ValidationAssert.requireNonBlank("catalogPayload", catalogPayload);
  }

  public static PatchEmojiPackTxnCommand of(
      String id, String name, String description, String ownerSub,
      boolean isDerivative, List<PatchEmojiImageCommand> emojiImageRefList,
      List<CatalogTag> tags, BigDecimal price, Instant saleStartAt, Instant saleEndAt,
      boolean searchable, Long searchBoostScore, Long expectedVer, String catalogPayload) {
    return PatchEmojiPackTxnCommand.builder()
        .id(id)
        .name(name)
        .description(description)
        .ownerSub(ownerSub)
        .isDerivative(isDerivative)
        .emojiImageRefList(emojiImageRefList)
        .tags(tags)
        .price(price)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .expectedVer(expectedVer)
        .catalogPayload(catalogPayload)
        .build();
  }
}
