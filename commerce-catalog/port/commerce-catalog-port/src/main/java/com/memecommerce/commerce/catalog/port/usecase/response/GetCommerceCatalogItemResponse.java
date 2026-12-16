package com.memecommerce.commerce.catalog.port.usecase.response;

import com.memecommerce.commerce.catalog.domain.entity.CommerceCatalog;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetCommerceCatalogItemResponse {
  private final String id;
  private final String sourceType;
  private final String sourceId;
  private final String name;
  private final String description;
  private final String price;
  private final String status;
  private final String category;
  private final String categories;
  private final List<String> color;
  private final List<String> size;
  private final String ownerNickname;
  private final String createdAt;
  private final String saleStartAt;
  private final String saleEndAt;
  private final List<String> tags;
  private final List<String> certificatesToString;
  private final String thumbnailImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long viewCount;
  private final boolean searchable;
  private final Long searchBoostScore;

  @Builder
  private GetCommerceCatalogItemResponse(String id, String sourceType, String sourceId, String name,
      String description, String price, String status, String category, List<String> color, List<String> size,
      String ownerNickname, String createdAt, String saleStartAt, String saleEndAt,
      List<String> tags, List<String> certificatesToString,
      String thumbnailImageKey, List<String> imageKeyList,
      boolean certVisibility, long viewCount, boolean searchable, Long searchBoostScore) {
    this.id = id;
    this.sourceType = sourceType;
    this.sourceId = sourceId;
    this.name = name;
    this.description = description;
    this.price = price;
    this.status = status;
    this.category = category;
    this.categories = category;
    this.color = color == null ? List.of() : List.copyOf(color);
    this.size = size == null ? List.of() : List.copyOf(size);
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.saleStartAt = saleStartAt;
    this.saleEndAt = saleEndAt;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.certificatesToString = certificatesToString;
    this.thumbnailImageKey = thumbnailImageKey;
    this.imageKeyList = imageKeyList;
    this.certVisibility = certVisibility;
    this.viewCount = viewCount;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore == null ? 0L : searchBoostScore;
  }

  public static GetCommerceCatalogItemResponse of(){
    return GetCommerceCatalogItemResponse.builder().build();
  }

  public static GetCommerceCatalogItemResponse from(
      CommerceCatalog catalog,
      long viewCount
  ) {
    GetCommerceCatalogItemResponseBuilder builder = GetCommerceCatalogItemResponse.builder()
        .id(catalog.getId())
        .sourceId(catalog.getSourceId())
        .sourceType(catalog.getSourceType().getCode())
        .name(catalog.getName())
        .description(catalog.getDescription())
        .price(decimal(catalog.getPrice()))
        .status(catalog.getStatus().getCode())
        .category(catalog.getCategory().getCode())
        .color(catalog.getColor() == null ? null : catalog.getColor().stream().map(value -> value.getCode()).toList())
        .size(catalog.getSize() == null ? null : catalog.getSize().stream().map(value -> value.getCode()).toList())
        .ownerNickname(catalog.getOwnerNickname())
        .createdAt(isoInstant(catalog.getCreatedAt()))
        .saleStartAt(isoInstant(catalog.getSaleStartAt()))
        .saleEndAt(isoInstant(catalog.getSaleEndAt()))
        .tags(catalog.getTags().stream().map(CatalogTag::getCode).toList())
        .certificatesToString(
            catalog.getCertificatesToString() == null ? null : catalog.getCertificatesToString())
        .certVisibility(
            catalog.getCertificatesToString() != null && catalog.isCertVisibility())
        .thumbnailImageKey(catalog.getThumbnailImageKey())
        .imageKeyList(catalog.getImageKeyList())
        .searchable(catalog.isSearchable())
        .searchBoostScore(catalog.getSearchBoostScore())
        .viewCount(viewCount);

    return builder.build();
  }

  private static String decimal(BigDecimal value) {
    return value == null ? null : value.toPlainString();
  }

  private static String isoInstant(Instant value) {
    return value == null ? null : value.toString();
  }
}
