package com.memecommerce.product.port.usecase.result;

import com.memecommerce.product.domain.entity.ProductCategory;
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
  private final ProductCategory categories;
  private final String ownerNickname;
  private final String coverImageKey;
  private final List<String> imageKeyList;
  private final List<String> certificateKeyList;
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
      ProductCategory categories,
      String ownerNickname,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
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
        .categories(categories)
        .ownerNickname(ownerNickname)
        .coverImageKey(coverImageKey)
        .imageKeyList(imageKeyList)
        .certificateKeyList(certificateKeyList)
        .certVisibility(certVisibility)
        .createdAt(createdAt)
        .availQty(availQty)
        .reservedQty(reservedQty)
        .totalQty(totalQty)
        .build();
  }
}
