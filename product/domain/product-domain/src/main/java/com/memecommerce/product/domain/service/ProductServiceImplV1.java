package com.memecommerce.product.domain.service;

import com.memecommerce.product.domain.entity.Product.FileRef;
import com.memecommerce.product.domain.entity.ProductResponseView;
import com.memecommerce.product.domain.entity.ProductView;
import com.memecommerce.product.domain.repository.ProductRepositoryV1;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductServiceImplV1 implements ProductServiceV1{
  private final ProductRepositoryV1 productRepository;

  @Override
  public ProductResponseView create(
      ProductView productView, String userSub, List<FileRef> fileRefs) {
    return new ProductResponseView();
  }
}
