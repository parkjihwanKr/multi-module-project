package com.memecommerce.product.port.query.usecase.result;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
public class GetProductSummaryResult {
  private final String id;
  private final String name;
  private final String description;
  private final ProductStatus status;
  private final BigDecimal price;
  private final ProductCategory category;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final String ownerNickname;
  private final List<String> certificateKeyList;
  private final List<String> imageKeyList;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final boolean certVisibility;
  private final Instant createdAt;
  private final Instant updatedAt;

  @Builder
  private GetProductSummaryResult(
      String id,
      String name,
      String description,
      ProductStatus status,
      BigDecimal price,
      ProductCategory category,
      List<CatalogTag> tags,
      boolean searchable,
      String ownerNickname,
      List<String> certificateKeyList,
      List<String> imageKeyList,
      String coverImageKey,
      String thumbnailProductImageKey,
      boolean certVisibility,
      Instant createdAt,
      Instant updatedAt
  ) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.status = status;
    this.price = price;
    this.category = category;
    this.tags = tags == null ? List.of() : List.copyOf(tags);
    this.searchable = searchable;
    this.ownerNickname = ownerNickname;
    this.certificateKeyList = certificateKeyList == null ? List.of() : List.copyOf(certificateKeyList);
    this.imageKeyList = imageKeyList == null ? List.of() : List.copyOf(imageKeyList);
    this.coverImageKey = coverImageKey;
    this.thumbnailProductImageKey = thumbnailProductImageKey;
    this.certVisibility = certVisibility;
    this.createdAt = createdAt;
    this.updatedAt = updatedAt;
  }

  public static GetProductSummaryResult from(Product product) {
    return GetProductSummaryResult.builder()
        .id(product.getId())
        .name(product.getName())
        .description(product.getDescription())
        .status(product.getStatus())
        .price(product.getPrice())
        .category(product.getCategory())
        .tags(product.getTags())
        .searchable(product.isSearchable())
        .ownerNickname(product.getOwnerNickname())
        .certificateKeyList(product.getCertificateKeyList())
        .imageKeyList(product.getImageKeyList())
        .coverImageKey(product.getCoverImageKey())
        .thumbnailProductImageKey(product.getThumbnailProductImageKey())
        .certVisibility(product.isCertVisibility())
        .createdAt(product.getCreatedAt())
        .updatedAt(product.getUpdatedAt())
        .build();
  }
}
