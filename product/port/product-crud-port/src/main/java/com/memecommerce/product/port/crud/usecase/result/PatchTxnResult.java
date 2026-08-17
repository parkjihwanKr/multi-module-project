package com.memecommerce.product.port.crud.usecase.result;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.common.domain.catalog.CatalogTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PatchTxnResult {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final Long quantity;
  private final String ownerNickname;
  private final String coverImageKey;
  private final String thumbnailProductImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final boolean certVisibility;
  private final Instant createdAt;
  private final Instant updatedAt;

  public static PatchTxnResult of(
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductCategory category,
      ProductColor color,
      ProductSize size,
      Long quantity,
      String ownerNickname,
      String coverImageKey,
      String thumbnailProductImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<CatalogTag> tags,
      boolean searchable,
      boolean certVisibility,
      Instant createdAt,
      Instant updatedAt) {
    return PatchTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .category(category)
        .color(color)
        .size(size)
        .quantity(quantity)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .thumbnailProductImageKey(thumbnailProductImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .tags(tags)
        .searchable(searchable)
        .certVisibility(certVisibility)
        .createdAt(createdAt)
        .updatedAt(updatedAt)
        .build();
  }
}
