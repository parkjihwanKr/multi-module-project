package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.view.ProductThumbnailView;
import java.util.List;

public final class ProductThumbnailViewMapper {
  public static ProductThumbnailView from(Product product) {
    return new ProductThumbnailView(
        product.getId(), product.getName(), product.getPrice(),
        product.getQuantity(), product.getStatus().getCode(),
        product.getCoverImageKey(), product.getOwnerNickname(),
        product.isCertVisibility());
  }

  public static List<ProductThumbnailView> from(List<Product> products){
    return products.stream().map(ProductThumbnailViewMapper::from).toList();
  }
}
