package com.memecommerce.product.domain.factory;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class ProductFactoryV2 {

  public Product of(
      String userSub,
      String ownerNickname,
      String name,
      String description,
      BigDecimal price,
      String coverImageKey,
      List<String> imageKeyList,
      List<String> certificateKeyList,
      Instant now,
      boolean isCertificateVisible) {
    return Product.builder()
        .id(UUID.randomUUID().toString())
        .userSub(userSub)
        .ownerNickname(ownerNickname)
        .name(name)
        .description(description)
        .price(price)
        .status(ProductStatus.REVIEW_PENDING)
        .coverImageKey(coverImageKey)
        .imageKeyList(safeList(imageKeyList))
        .certificateKeyList(safeList(certificateKeyList))
        .createdAt(now)
        .updatedAt(now)
        .certVisibility(isCertificateVisible)
        .build();
  }

  private static <T> List<T> safeList(List<T> v) {
    return (v == null) ? List.of() : List.copyOf(v);
  }
}
