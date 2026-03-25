package com.memecommerce.product.infra.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.factory.ProductFactory;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import com.memecommerce.product.port.service.ProductQueryServiceV1;
import com.memecommerce.product.port.usecase.query.CreateProductQuery;
import com.memecommerce.product.port.usecase.query.UpdateProductQuery;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductQueryServiceImplV1 implements ProductQueryServiceV1 {

  private final ProductFactory productFactory;
  private final ProductQueryRepositoryV1 productQueryRepository;
  @Override
  public Product create(CreateProductQuery query){
    // 1) 상품 조립
    Product product = productFactory.from(
        query.getUserSub(), query.getOwnerNickname(), query.getName(),
        query.getDescription(), query.getPrice(), query.getCoverImageKey(),
        query.getImageKeyList(), query.getCertificateKeyList());

    // 2) 상품 생성 - 단순 put
    productQueryRepository.create(product);

    // 3) 생성된 상품 반환
    return product;
  }

  @Override
  public Product update(UpdateProductQuery query){
    // 1) 상품 조립
    Product product = productFactory.from(
        query.getUserSub(), query.getOwnerNickname(), query.getName(),
        query.getDescription(), query.getPrice(), query.getCoverImageKey(),
        query.getImageKeyList(), query.getCertificateKeyList());

    // 2) 상품 수정
    productQueryRepository.update(product);

    // 3) 생성된 상품 반환
    return product;
  }
}
