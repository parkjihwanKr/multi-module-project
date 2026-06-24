package com.memecommerce.product.contract.usecase.response;

import com.memecommerce.common.contract.response.UseCaseSupport;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.Product;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
public class PatchProductResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String categories;
  private final String color;
  private final String size;
  private final String ownerNickname;
  private final String createdAt;
  private final String updatedAt;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final List<String> productTags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long availableQty;
  private final long totalQty;

  @Builder
  public PatchProductResponse(String id, String name, String description, String price,
      String categories, String color, String size, String ownerNickname, Instant createdAt,
      Instant updatedAt,
      List<String> certificatesToString, List<String> imageListToString, List<String> productTags,
      boolean searchable, Long searchBoostScore, String coverImageKey, List<String> imageKeyList,
      boolean certVisibility, long availableQty, long totalQty) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.price = price;
    this.categories = categories;
    this.color = color;
    this.size = size;
    this.ownerNickname = ownerNickname;
    this.createdAt = UseCaseSupport.isoInstant(createdAt);
    this.updatedAt = UseCaseSupport.isoInstant(updatedAt);
    this.certificatesToString = certificatesToString;
    this.imageListToString = imageListToString;
    this.productTags = productTags;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList;
    this.certVisibility = certVisibility;
    this.availableQty = availableQty;
    this.totalQty = totalQty;
  }

  public static PatchProductResponse of(
      String id, String name, String description, String price,
      String categories, String color, String size, String ownerNickname, Instant createdAt, Instant updatedAt,
      List<String> certificatesToString, List<String> imageListToString, List<String> productTags,
      boolean searchable, Long searchBoostScore, String coverImageKey, List<String> imageKeyList,
      boolean certVisibility, long availableQty, long totalQty) {
    return PatchProductResponse.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .categories(categories)
        .color(color)
        .size(size)
        .ownerNickname(ownerNickname)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .imageKeyList(imageKeyList)
        .certificatesToString(certificatesToString)
        .imageListToString(imageListToString)
        .productTags(productTags)
        .searchable(searchable)
        .coverImageKey(coverImageKey)
        .certVisibility(certVisibility)
        .availableQty(availableQty)
        .searchBoostScore(searchBoostScore)
        .totalQty(totalQty)
        .build();
  }

  public static PatchProductResponse from(Product updated, long availableQty, long totalQty) {
    return PatchProductResponse.builder()
        .id(updated.getId())
        .name(updated.getName())
        .description(updated.getDescription())
        .price(ProductResponseSupport.decimal(updated.getPrice()))
        .categories(updated.getCategory().getCode())
        .color(updated.getColor().getCode())
        .size(updated.getSize().getCode())
        .ownerNickname(updated.getOwnerNickname())
        .createdAt(updated.getCreatedAt())
        .imageKeyList(updated.getImageKeyList())
        .certificatesToString(updated.getCertificateKeyList())
        .imageListToString(updated.getImageKeyList())
        .productTags(toTagCodes(updated.getTags()))
        .searchable(updated.isSearchable())
        .coverImageKey(updated.getCoverImageKey())
        .certVisibility(updated.isCertVisibility())
        .availableQty(availableQty)
        .totalQty(totalQty)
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
}
