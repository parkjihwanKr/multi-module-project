package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.port.view.ProductSnapshotView;
import com.memecommerce.product.port.view.ProductThumbnailView;

public interface ProductServiceV1 {
  Product create(ProductCreateSpec createSpec);
  PageResult<Product> getProductsPage(ProductPageQuery query);
  Product findById(String productId);
  ProductSnapshotView findOnSaleById(String productId);
  ProductThumbnailView findThumbnailById(String productId);
  Product update(ProductUpdateSpec updateSpec);
  void deleteById(String productId);
  void decreaseStock(String productId, Long requestQuantity);
}
