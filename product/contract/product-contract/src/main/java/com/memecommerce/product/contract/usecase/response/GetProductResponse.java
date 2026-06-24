package com.memecommerce.product.contract.usecase.response;

import com.memecommerce.product.domain.entity.Product;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductResponse {
  private final String id;
  private final String name;
  private final String description;
  private final String price;
  private final String status;
  private final String categories;
  private final String color;
  private final String size;
  private final String ownerNickname;
  private final Instant createdAt;
  private final List<String> certificatesToString;
  private final List<String> imageListToString;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final boolean certVisibility;
  private final long viewCount;

  @Builder
  private GetProductResponse(
      String id, String name, String description, String price, String status,
      String categories, String color, String size, String ownerNickname, Instant createdAt,
      List<String> certificatesToString, List<String> imageListToString, String coverImageKey,
      List<String> imageKeyList, boolean certVisibility, long viewCount) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.price = price;
    this.status = status;
    this.categories = categories;
    this.color = color;
    this.size = size;
    this.ownerNickname = ownerNickname;
    this.createdAt = createdAt;
    this.certificatesToString = certificatesToString;
    this.imageListToString = imageListToString;
    this.coverImageKey = coverImageKey;
    this.imageKeyList = imageKeyList;
    this.certVisibility = certVisibility;
    this.viewCount = viewCount;
  }

  public static GetProductResponse fromOwner(Product product) {
    return fromOwner(product, safeViewCount(product));
  }

  public static GetProductResponse fromOwner(Product product, long viewCount) {
    return GetProductResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(ProductResponseSupport.decimal(product.getPrice()))
        .status(product.getStatus() == null ? null : product.getStatus().getCode())
        .categories(product.getCategory().getCode())
        .color(product.getColor().getCode())
        .size(product.getSize().getCode())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .certificatesToString(product.getCertificateKeyList())
        .imageListToString(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .certVisibility(product.isCertVisibility())
        .viewCount(viewCount)
        .build();
  }

  public static GetProductResponse fromPublic(Product product) {
    return fromPublic(product, safeViewCount(product));
  }

  public static GetProductResponse fromPublic(Product product, long viewCount) {
    return GetProductResponse.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .price(ProductResponseSupport.decimal(product.getPrice()))
        .status(product.getStatus() == null ? null : product.getStatus().getCode())
        .categories(product.getCategory().getCode())
        .color(product.getColor().getCode())
        .size(product.getSize().getCode())
        .ownerNickname(product.getOwnerNickname())
        .createdAt(product.getCreatedAt())
        .imageKeyList(product.getImageKeyList())
        .imageListToString(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .certVisibility(product.isCertVisibility())
        .viewCount(viewCount)
        .build();
  }

  private static long safeViewCount(Product product) {
    return product.getViewCount() == null ? 0L : product.getViewCount();
  }
}
