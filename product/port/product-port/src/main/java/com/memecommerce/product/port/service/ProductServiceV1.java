package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;

public interface ProductServiceV1 {
  Product create(ProductCreateSpec createSpec);
  PageResult<Product> getSummarizedProductPage(GetSummarizedProductPageRequest request);
  Product findById(String productId);
  Product update(ProductUpdateSpec updateSpec);
  ProductSnapshot findOnSaleSnapshotById(String productId);
  Product existAndValidById(String productId, String ownerSub);
}
