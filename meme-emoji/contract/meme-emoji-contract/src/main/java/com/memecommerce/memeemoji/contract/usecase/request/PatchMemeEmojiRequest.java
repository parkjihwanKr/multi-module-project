package com.memecommerce.memeemoji.contract.usecase.request;

import com.memecommerce.common.contract.ContentTextAssert;
import com.memecommerce.common.contract.ValidationAssert;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchMemeEmojiRequest {

  private final String sub;
  private final String id;
  private final String name;
  private final String description;
  private final String details;
  private final List<CatalogTag> tags;
  private final BigDecimal price;
  private final Instant saleStartAt;
  private final Instant saleEndAt;
  private final Boolean searchable;

  @Builder
  private PatchMemeEmojiRequest(
      String sub,
      String id,
      String name,
      String description,
      String details,
      List<String> tags,
      String price,
      String saleStartAt,
      String saleEndAt,
      Boolean searchable) {
    this.sub = ValidationAssert.requireNonBlank("sub", sub);
    this.id = ValidationAssert.requireNonBlank("id", id);
    ContentTextAssert.requireTitle("이름", name);
    this.name = ValidationAssert.requireNonBlank("name", name);
    ContentTextAssert.requireDescription("설명", description);
    this.description = ValidationAssert.requireNonBlank("description", description);
    this.details = ValidationAssert.trimToNull(details);
    this.tags = CatalogTag.listOf(tags);
    this.price = ValidationAssert.requirePositivePrice(price);

    if (saleStartAt != null) this.saleStartAt = ValidationAssert.requireInstant("saleStartAt", saleStartAt);
    else this.saleStartAt = null;
    if (saleEndAt != null) this.saleEndAt = ValidationAssert.requireInstant("saleEndAt", saleEndAt);
    else this.saleEndAt = null;

    this.searchable = searchable;

    // MemeEmojiAssert.validatePatchRequest(name, description, description, tags, price, saleStartAt, saleEndAt, searchable);
  }

  public static PatchMemeEmojiRequest of(
      String sub,
      String id,
      String name,
      String description,
      String details,
      List<String> tags,
      String price,
      String saleStartAt,
      String saleEndAt,
      Boolean searchable) {
    return PatchMemeEmojiRequest.builder()
        .sub(sub)
        .id(id)
        .name(name)
        .description(description)
        .details(details)
        .tags(tags)
        .price(price)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .searchable(searchable)
        .build();
  }
}
