package com.memecommerce.memeemoji.port.usecase.result;

import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiPackTxnResult {
  private final String id;
  private final String ownerSub;
  private final String name;
  private final String description;
  private final String details;
  private final List<CatalogTag> tags;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Boolean searchable;
  private final MemeEmojiPackStatus status;
  private final Instant updatedAt;

  @Builder
  private PatchMemeEmojiPackTxnResult(
      String id, String ownerSub, String name, String description, String details,
      List<CatalogTag> tags, BigDecimal price, Instant saleStartAt, Instant saleEndAt,
      Boolean searchable,
      MemeEmojiPackStatus status, Instant updatedAt) {
    this.id = id;
    this.ownerSub = ownerSub;
    this.name = name;
    this.description = description;
    this.details = details;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.price = price;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.searchable = searchable;
    this.status = status;
    this.updatedAt = updatedAt;
  }

  public static PatchMemeEmojiPackTxnResult of(
      String id, String ownerSub, String name, String description, String details,
      List<CatalogTag> tags, BigDecimal price, Instant saleStartAt, Instant saleEndAt,
      Boolean searchable, MemeEmojiPackStatus status, Instant updatedAt) {
    return PatchMemeEmojiPackTxnResult.builder()
        .id(id)
        .ownerSub(ownerSub)
        .name(name)
        .description(description)
        .details(details)
        .tags(tags)
        .price(price)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .searchable(searchable)
        .status(status)
        .updatedAt(updatedAt)
        .build();
  }
}
