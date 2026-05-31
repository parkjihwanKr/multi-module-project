package com.memecommerce.product.port.usecase.result;

import com.memecommerce.product.domain.entity.ProductCategory;
import com.memecommerce.product.domain.entity.ProductTag;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateTxnResult {
  private final String id;
  private final String name;
  private final String description;
  private final BigDecimal price;
  private final ProductCategory categories;
  private final Long quantity;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
  private final List<ProductTag> tags;
  private final boolean searchable;
  private final Long searchBoostScore;
  private final boolean certVisibility;
  private final Instant createdAt;

  public static UpdateTxnResult of(
      String id,
      String name,
      String description,
      BigDecimal price,
      ProductCategory categories,
      Long quantity,
      String ownerNickname,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      List<ProductTag> tags,
      boolean searchable,
      Long searchBoostScore,
      boolean certVisibility,
      Instant createdAt) {
    return UpdateTxnResult.builder()
        .id(id)
        .name(name)
        .description(description)
        .price(price)
        .categories(categories)
        .quantity(quantity)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .tags(tags)
        .searchable(searchable)
        .searchBoostScore(searchBoostScore)
        .certVisibility(certVisibility)
        .createdAt(createdAt)
        .build();
  }
}
