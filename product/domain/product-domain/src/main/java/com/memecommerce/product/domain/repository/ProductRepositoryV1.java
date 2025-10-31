package com.memecommerce.product.domain.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;

public interface ProductRepositoryV1 {
  void createOne(Product product);
  PageResult<Product> getMyProducts(ProductPageQuery ppq);
}
