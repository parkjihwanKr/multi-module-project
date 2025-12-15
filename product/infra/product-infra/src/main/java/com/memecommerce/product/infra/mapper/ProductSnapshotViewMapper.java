package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.view.ProductSnapshotView;

public final class ProductSnapshotViewMapper {
  public static ProductSnapshotView from(Product product) {
    return new ProductSnapshotView(
        product.getId(),
        product.getOwnerNickname(),
        product.getPrice(),
        product.getQuantity(),
        product.getStatus().name()
    );
  }
}
