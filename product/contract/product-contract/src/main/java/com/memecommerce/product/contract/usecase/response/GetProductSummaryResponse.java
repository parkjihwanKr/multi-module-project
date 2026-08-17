package com.memecommerce.product.contract.usecase.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductSummaryResponse {

  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String categories;
  private final String ownerNickname;
  private final String createdAt;
  private final List<String> certificateKeyList;
  private final List<String> imageKeyList;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final boolean certVisibility;

  @Builder
  private GetProductSummaryResponse(
      String id,
      String name,
      String description,
      BigDecimal price,
      String categories,
      String ownerNickname,
      String createdAt,
      List<String> certificateKeyList,
      List<String> imageKeyList,
      String coverImageKey,
      String thumbnailProductImageKey,
      boolean certVisibility
  ) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.price = price.toPlainString();
    this.categories = categories;
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.certificateKeyList = nullToEmpty(certificateKeyList);
    this.imageKeyList = nullToEmpty(imageKeyList);
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.certVisibility = certVisibility;
  }

  public static GetProductSummaryResponse of(
      String id,
      String name,
      String description,
      BigDecimal price,
      String categories,
      String ownerNickname,
      Instant createdAt,
      List<String> certificateKeyList,
      List<String> imageKeyList,
      String coverImageKey,
      String thumbnailProductImageKey,
      boolean certVisibility
  ) {
    return GetProductSummaryResponse.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .categories(categories)
        .ownerNickname(ownerNickname)
        .createdAt(ProductResponseSupport.isoInstant(createdAt))
        .certificateKeyList(certificateKeyList)
        .imageKeyList(imageKeyList)
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .certVisibility(certVisibility)
        .build();
  }

  public static GetProductSummaryResponse of(
      String id,
      String name,
      String description,
      BigDecimal price,
      String categories,
      String ownerNickname,
      String createdAt,
      List<String> certificateKeyList,
      List<String> imageKeyList,
      String coverImageKey,
      String thumbnailProductImageKey,
      boolean certVisibility
  ) {
    return GetProductSummaryResponse.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .categories(categories)
        .ownerNickname(ownerNickname)
        .createdAt(createdAt)
        .certificateKeyList(certificateKeyList)
        .imageKeyList(imageKeyList)
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .certVisibility(certVisibility)
        .build();
  }

  private static List<String> nullToEmpty(List<String> values) {
    return values == null ? List.of() : values;
  }
}
