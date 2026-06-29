package com.memecommerce.memeemoji.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.memeemoji.domain.entity.MemeEmojiPackStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiResponse {

  private final String id;
  private final String name;
  private final String description;
  private final String details;
  private final List<String> tags;
  private final String price;
  private final String saleStartAt;
  private final String saleEndAt;
  private final Boolean searchable;
  private final String status;
  private final String updatedAt;

  @Builder
  private PatchMemeEmojiResponse(
      String id,
      String name,
      String description,
      String details,
      List<CatalogTag> tags,
      BigDecimal price,
      Instant saleStartAt,
      Instant saleEndAt,
      Boolean searchable,
      MemeEmojiPackStatus status,
      Instant updatedAt) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.details = details;
    this.tags = toTagCodes(tags);
    this.price = decimal(price);
    this.saleStartAt = UseCaseSupport.isoInstant(saleStartAt);
    this.saleEndAt = UseCaseSupport.isoInstant(saleEndAt);
    this.searchable = searchable;
    this.status = status.getCode();
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
  }

  public static PatchMemeEmojiResponse of(
      String id,
      String name,
      String description,
      String details,
      List<CatalogTag> tags,
      BigDecimal price,
      Instant saleStartAt,
      Instant saleEndAt,
      Boolean searchable,
      MemeEmojiPackStatus status,
      Instant updatedAt) {
    return PatchMemeEmojiResponse.builder()
        .id(id)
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

  private static List<String> toTagCodes(List<CatalogTag> tags) {
    if (tags == null || tags.isEmpty()) {
      return List.of();
    }
    return tags.stream()
        .filter(Objects::nonNull)
        .map(CatalogTag::getCode)
        .toList();
  }

  private static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }
}