package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import java.util.List;

public final class ProductThumbnailSnapshotMapper {
  public static ProductThumbnailSnapshot from(Product product) {
    return new ProductThumbnailSnapshot(
        product.getId(), product.getName(), product.getPrice(),
        product.getStatus().getCode(), product.getCoverImageKey(),
        product.getOwnerNickname(), product.isCertVisibility());
  }

  public static List<ProductThumbnailSnapshot> from(List<Product> products){
    return products.stream().map(ProductThumbnailSnapshotMapper::from).toList();
  }
}
