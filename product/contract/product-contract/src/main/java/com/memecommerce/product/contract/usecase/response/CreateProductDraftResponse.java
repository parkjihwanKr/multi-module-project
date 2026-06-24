package com.memecommerce.product.contract.usecase.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class CreateProductDraftResponse {

  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String categories;
  private final String color;
  private final String size;
  private final String ownerNickname;
  private final String createdAt;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final List<String> productTags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long availableQty;
  private final long reservedQty;
  private final long totalQty;
  private final String message;

  @Builder
  private CreateProductDraftResponse(
      String id, String name, String description, BigDecimal price,
      String categories, String color, String size, String ownerNickname, String createdAt,
      List<String> certificatesToString, List<String> imageListToString, List<String> productTags,
      boolean searchable, Long searchBoostScore, String coverImageKey, List<String> imageKeyList,
      boolean certVisibility, long availableQty, long reservedQty, long totalQty, String message) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.price = ProductResponseSupport.decimal(price);
    this.categories = categories;
    this.color = color;
    this.size = size;
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.certificatesToString = certificatesToString;
    this.imageListToString = imageListToString;
    this.productTags = productTags;
    this.searchable = searchable;
    this.searchBoostScore = searchBoostScore;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList;
    this.certVisibility = certVisibility;
    this.availableQty = availableQty;
    this.reservedQty = reservedQty;
    this.totalQty = totalQty;
    this.message = message;
  }

  public static CreateProductDraftResponse of(
      String id,
      String name,
      String description,
      BigDecimal price,
      String categories,
      String color,
      String size,
      String ownerNickname,
      Instant createdAt,
      List<String> certificatesToString,
      List<String> imageListToString,
      List<String> productTags,
      boolean searchable,
      Long searchBoostScore,
      String coverImageKey,
      List<String> imageKeyList,
      boolean certVisibility,
      long availableQty,
      long reservedQty,
      long totalQty
  ) {
    return CreateProductDraftResponse.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .categories(categories)
        .color(color)
        .size(size)
        .ownerNickname(ownerNickname)
        .createdAt(ProductResponseSupport.isoInstant(createdAt))
        .certificatesToString(nullToEmpty(certificatesToString))
        .imageListToString(nullToEmpty(imageListToString))
        .productTags(nullToEmpty(productTags))
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .coverImageKey(coverImageKey)
        .imageKeyList(nullToEmpty(imageKeyList))
        .certVisibility(certVisibility)
        .availableQty(availableQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .message("성공적으로 상품 초안 등록을 성공하였습니다.")
        .build();
  }

  private static List<String> nullToEmpty(List<String> values) {
    return values == null ? List.of() : values;
  }
}