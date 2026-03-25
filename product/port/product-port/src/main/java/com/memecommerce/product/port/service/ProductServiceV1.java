package com.memecommerce.product.port.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import com.memecommerce.product.port.usecase.result.GetProductResult;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ProductServiceV1 {
  Product create(ProductCreateSpec createSpec);
  PageResult<Product> getProductsPage(Map<String, String> qsp, String sub);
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
