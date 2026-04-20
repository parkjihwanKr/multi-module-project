package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.usecase.request.GetSummarizedProductPageRequest;
import java.util.List;
import java.util.Set;

public interface ProductServiceV1 {
  Product create(ProductCreateSpec createSpec);
  PageResult<Product> getSummarizedProductPage(GetSummarizedProductPageRequest request);
  Product findById(String productId);
  ProductSnapshot findSnapshotById(String productId);
  List<Product> findByIds(Set<String> ids);
  ProductSnapshot findOnSaleById(String productId);
  // ProductThumbnailSnapshot findThumbnailById(String productId);
  // List<ProductThumbnailSnapshot> batchFindThumbnailsByIds(Set<String> productIds);
  Product update(ProductUpdateSpec updateSpec);
  void deleteById(String productId);
  ProductSnapshot findOnSaleSnapshotById(String productId);
  void checkDuplicateName(String name);
  Product existAndValidById(String productId, String ownerSub);
  void deleteOwnedById(String productId, String ownerSub);
  // GetProductResult getDetails(String productId, String sub);
}
