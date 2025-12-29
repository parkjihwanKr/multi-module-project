package com.memecommerce.product.port.repository;

import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.query.ProductPageQuery;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ProductRepositoryV1 {
  void createOne(Product product);
  PageResult<Product> getProducts(ProductPageQuery ppq);
  Optional<Product> getOne(String productId);
  Product updateOne(Product product);
  void deleteById(String productId);
  void increaseQuantity(String productId, Long stock);
  void decreaseQuantity(String productId, Long stock);
  List<Product> findByIds(Set<String> ids);
}
