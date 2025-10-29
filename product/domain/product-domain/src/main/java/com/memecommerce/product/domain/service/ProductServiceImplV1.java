package com.memecommerce.product.domain.service;

import com.memecommerce.product.domain.converter.ProductCreateSpec;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductView;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1{
  private final ProductFactory productFactory;
  private final ProductRepositoryV1 productRepository;

  @Override
  public void create(ProductCreateSpec createSpec, String userSub,
      List<FileRef> productFileRefs) {
    Product product = productFactory.from(createSpec);
    productRepository.createOne(product, userSub);
  }
}
