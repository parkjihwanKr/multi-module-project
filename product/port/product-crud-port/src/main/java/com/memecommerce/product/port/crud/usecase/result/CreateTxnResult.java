package com.memecommerce.product.port.crud.usecase.result;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductColor;
import com.memecommerce.product.domain.entity.ProductSize;
import com.memecommerce.common.domain.catalog.CatalogTag;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CreateTxnResult {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductStatus status;
  private final ProductCategory category;
  private final ProductColor color;
  private final ProductSize size;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<CatalogTag> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final boolean certVisibility;
  private final Instant createdAt;
  private final Long availQty;
  private final Long reservedQty;
  private final Long totalQty;

  public static CreateTxnResult of(
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductStatus status,
      ProductCategory category,
      ProductColor color,
      ProductSize size,
      String ownerNickname,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<CatalogTag> tags,
      boolean searchable,
      Long searchBoostScore,
      boolean certVisibility,
      Instant createdAt,
      Long availQty,
      Long reservedQty,
      Long totalQty) {
    return CreateTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .status(status)
        .category(category)
        .color(color)
        .size(size)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .certVisibility(certVisibility)
        .createdAt(createdAt)
        .availQty(availQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .build();
  }
}
