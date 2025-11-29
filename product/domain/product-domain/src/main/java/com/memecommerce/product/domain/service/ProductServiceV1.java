package com.memecommerce.product.domain.service;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.converter.ProductUpdateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.query.ProductPageQuery;
import java.util.List;

public interface ProductServiceV1 {
  Product create(ProductCreateSpec createSpec);
  PageResult<Product> getProductsPage(ProductPageQuery query);
  Product findById(String productId);
  Product findOnSaleById(String productId);
  Product update(ProductUpdateSpec updateSpec);
  void deleteById(String productId);
  List<FileRef> loadAllFileRefs(Product product);
}
