package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.snapshot.ProductSnapshot;

public final class ProductSnapshotMapper {
  public static ProductSnapshot from(Product product) {
    return new ProductSnapshot(
        product.getId(),
        product.getOwnerNickname(),
        product.getPrice(),
        product.getStatus().name()
    );
  }
}
