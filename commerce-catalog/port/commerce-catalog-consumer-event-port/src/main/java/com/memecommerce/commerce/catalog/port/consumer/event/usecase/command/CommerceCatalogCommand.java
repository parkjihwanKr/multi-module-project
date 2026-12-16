package com.memecommerce.commerce.catalog.port.consumer.event.usecase.command;

import com.memecommerce.common.contract.ContentTextAssert;
import java.util.Collections;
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
  private final String category;
  private final List<String> color;
  private final List<String> size;
  private final List<String> certificatesToString;
  private final boolean certVisibility;
  private final String ownerSub;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String status;
  private final String sourceStatus;
  private final String createdAt;
  private final String projectedAt;
  private final String saleStartAt;
  private final String saleEndAt;

  @Builder(toBuilder = true)
  private CommerceCatalogCommand(String id, String sourceType, String catalogType, String name,
      String description, String price, String category, List<String> color, List<String> size,
      List<String> certificatesToString, boolean certVisibility, String ownerSub,
      String ownerNickname, String coverImageKey, List<String> tags, boolean searchable,
      Long searchBoostScore, String status, String sourceStatus, String createdAt, String projectedAt,
      String saleStartAt,
      String saleEndAt, List<String> imageKeyList) {
    this.id = id;
    this.sourceType = sourceType;
    this.catalogType = catalogType;
    ContentTextAssert.requireTitle("이름", name);
    this.name = name;
    ContentTextAssert.requireDescription("설명", description);
    this.description = description;
    this.price = price;
    this.category = category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.certificatesToString = normalizeTags(certificatesToString);
    this.certVisibility = certVisibility;
    this.ownerSub = ownerSub;
    this.ownerNickname = ownerNickname;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = normalizeTags(imageKeyList);
    this.tags = tags;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.status = status;
    this.sourceStatus = sourceStatus == null || sourceStatus.isBlank() ? status : sourceStatus;
    this.createdAt = createdAt;
    this.projectedAt = projectedAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
  }

  public static CommerceCatalogCommand of(
      String id,
      String sourceType,
      String catalogType,
      String name,
      String description,
      String price, String category,
      List<String> color,
      List<String> size, List<String> certificatesToString, boolean certVisibility,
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
    return of(id, sourceType, catalogType, name, description, price, category, color, size,
        certificatesToString, certVisibility, ownerSub, ownerNickname, coverImageKey, tags,
        searchable, searchBoostScore, status, createdAt, projectedAt, saleStartAt, saleEndAt,
        List.of());
  }

  public static CommerceCatalogCommand of(
      String id,
      String sourceType,
      String catalogType,
      String name,
      String description,
      String price, String category,
      List<String> color,
      List<String> size, List<String> certificatesToString, boolean certVisibility,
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
      String saleEndAt,
      List<String> imageKeyList
  ) {
    return CommerceCatalogCommand.builder()
        .id(id)
        .sourceType(sourceType)
        .catalogType(catalogType)
        .name(name)
        .description(description)
        .price(price)
        .category(category)
        .color(color)
        .size(size)
        .certificatesToString(certificatesToString)
        .certVisibility(certVisibility)
        .ownerSub(ownerSub)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .status(status)
        .sourceStatus(status)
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
      String price, String category,
      List<String> color,
      List<String> size, List<String> certificatesToString, boolean certVisibility,
      String coverImageKey,
      List<String> tags,
      boolean searchable,
      Long searchBoostScore,
      String saleStartAt,
      String saleEndAt
  ) {
    return before.toBuilder()
        .name(name)
        .description(description)
        .price(price)
        .category(category)
        .color(color)
        .size(size)
        .certificatesToString(certificatesToString)
        .certVisibility(certVisibility)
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
    return before;
  }

  public static CommerceCatalogCommand reject(
      CommerceCatalogCommand before
  ) {

    return before.toBuilder()
        .status(STATUS_REJECTED)
        .build();
  }

  public static CommerceCatalogCommand softDelete(CommerceCatalogCommand before) {
    return before.toBuilder()
        .status(STATUS_DELETED)
        .searchable(false)
        .build();
  }

  public static CommerceCatalogCommand restore(CommerceCatalogCommand before) {

    return before.toBuilder()
        .status(STATUS_ACTIVE)
        .build();
  }

  private static List<String> normalizeTags(List<String> tags) {
    List<String> normalizedTags = normalizeList(tags);
    return List.copyOf(normalizedTags);
  }

  private static <T> List<T> normalizeList(List<T> values) {
    return values == null ? Collections.emptyList() : values;
  }
}
