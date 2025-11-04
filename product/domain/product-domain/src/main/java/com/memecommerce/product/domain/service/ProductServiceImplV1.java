package com.memecommerce.product.domain.service;

import com.memecommerce.common.pagination.PageRequest;
import com.memecommerce.common.pagination.PageResult;
import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.query.ProductIndexHint;
import com.memecommerce.product.domain.query.ProductPageQuery;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1 {
  private final ProductFactory productFactory;
  private final ProductRepositoryV1 productRepository;

  @Override
  public Product create(ProductCreateSpec createSpec) {
    Product product = productFactory.from(createSpec);
    productRepository.createOne(product);
    return product;
  }

  @Override
  public PageResult<Product> getProductsPage(ProductPageQuery query) {
    if (query == null)
      throw new IllegalArgumentException("query is required");
    return productRepository.getProducts(query);
  }
}
