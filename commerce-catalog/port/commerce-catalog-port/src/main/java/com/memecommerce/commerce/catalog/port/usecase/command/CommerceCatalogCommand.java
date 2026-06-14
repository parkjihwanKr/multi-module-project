package com.memecommerce.commerce.catalog.port.usecase.command;

import com.memecommerce.common.contract.ValidationAssert;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public final class CommerceCatalogCommand {

  private static final String STATUS_ACTIVE = "ACTIVE";
  private static final String STATUS_REJECTED = "REJECTED";
  private static final String STATUS_DELETED = "DELETED";

  private final String id;
  private final String sourceType;
  private final String catalogType;
  private final String name;
  private final String description;
  private final String price;
  private final String color;
  private final String size;
  private final String ownerSub;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String status;
  private final String createdAt;
  private final String projectedAt;
  private final String saleStartAt;
  private final String saleEndAt;

  @Builder(toBuilder = true)
  private CommerceCatalogCommand(
      String id,
      String sourceType,
      String catalogType,
      String name,
      String description,
      String price,
      String color,
      String size,
      String ownerSub,
      String ownerNickname,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String status,
      String createdAt,
      String projectedAt,
      String saleStartAt,
      String saleEndAt
  ) {
    this.id = ValidationAssert.requireNonBlank("id", id);
    this.sourceType = ValidationAssert.requireNonBlank("sourceType", sourceType);
    this.catalogType = ValidationAssert.requireNonBlank("catalogType", catalogType);
    this.name = ValidationAssert.requireNonBlank("name", name);
    this.description = ValidationAssert.normalizeBlankToNull(description);
    this.price = ValidationAssert.requireNonBlank("price", price);
    this.color = ValidationAssert.normalizeBlankToNull(color);
    this.size = ValidationAssert.normalizeBlankToNull(size);
    this.ownerSub = ValidationAssert.requireNonBlank("ownerSub", ownerSub);
    this.ownerNickname = ValidationAssert.requireNonBlank("ownerNickname", ownerNickname);
    this.coverImageKey = ValidationAssert.normalizeBlankToNull(coverImageKey);
    this.tags = normalizeTags(tags);
    this.searchable = searchable;
    this.searchBoostScore = ValidationAssert.requireNonNegative(
        "searchBoostScore",
        searchBoostScore == null ? 0L : searchBoostScore
    );
    this.status = ValidationAssert.requireNonBlank("status", status);
    this.createdAt = ValidationAssert.requireNonBlank("createdAt", createdAt);
    this.projectedAt = ValidationAssert.requireNonBlank("projectedAt", projectedAt);
    this.saleStartAt = ValidationAssert.requireNonBlank("saleStartAt", saleStartAt);
    this.saleEndAt = ValidationAssert.requireNonBlank("saleEndAt", saleEndAt);
  }

  public static CommerceCatalogCommand of(
      String id,
      String sourceType,
      String catalogType,
      String name,
      String description,
      String price,
      String color,
      String size,
      String ownerSub,
      String ownerNickname,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String status,
      String createdAt,
      String projectedAt,
      String saleStartAt,
      String saleEndAt
  ) {
    return CommerceCatalogCommand.builder()
        .id(id)
        .sourceType(sourceType)
        .catalogType(catalogType)
        .name(name)
        .description(description)
        .price(price)
        .color(color)
        .size(size)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .status(status)
        .createdAt(createdAt)
        .projectedAt(projectedAt)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .build();
  }

  public static CommerceCatalogCommand patch(
      CommerceCatalogCommand before,
      String name,
      String description,
      String price,
      String color,
      String size,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String saleStartAt,
      String saleEndAt
  ) {
    ValidationAssert.requireNonNull("before", before);

    return before.toBuilder()
        .name(name)
        .description(description)
        .price(price)
        .color(color)
        .size(size)
        .coverImageKey(coverImageKey)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .saleStartAt(saleStartAt)
        .saleEndAt(saleEndAt)
        .build();
  }

  public static CommerceCatalogCommand approve(
      CommerceCatalogCommand before
  ) {
    ValidationAssert.requireNonNull("before", before);

    return before.toBuilder()
        .status(STATUS_ACTIVE)
        .build();
  }

  public static CommerceCatalogCommand reject(
      CommerceCatalogCommand before
  ) {
    ValidationAssert.requireNonNull("before", before);

    return before.toBuilder()
        .status(STATUS_REJECTED)
        .build();
  }

  public static CommerceCatalogCommand softDelete(
      CommerceCatalogCommand before
  ) {
    ValidationAssert.requireNonNull("before", before);

    return before.toBuilder()
        .status(STATUS_DELETED)
        .searchable(false)
        .build();
  }

  public static CommerceCatalogCommand restore(
      CommerceCatalogCommand before
  ) {
    ValidationAssert.requireNonNull("before", before);

    return before.toBuilder()
        .status(STATUS_ACTIVE)
        .build();
  }

  private static List<String> normalizeTags(List<String> tags) {
    List<String> normalizedTags = ValidationAssert.normalizeList(tags);
    ValidationAssert.requireNoBlankElements("tags", normalizedTags);
    return List.copyOf(normalizedTags);
  }
}
