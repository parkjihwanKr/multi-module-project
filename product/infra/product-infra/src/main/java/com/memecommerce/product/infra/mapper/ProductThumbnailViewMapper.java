package com.memecommerce.product.infra.mapper;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.view.ProductThumbnailView;

public final class ProductThumbnailViewMapper {
  public static ProductThumbnailView from(Product product) {
    return new ProductThumbnailView(
        product.getId(), product.getName(), product.getPrice(),
        product.getQuantity(), product.getStatus().getCode(),
        product.getCoverImageKey(), product.getOwnerNickname(),
        product.isCertVisibility());
  }
}
