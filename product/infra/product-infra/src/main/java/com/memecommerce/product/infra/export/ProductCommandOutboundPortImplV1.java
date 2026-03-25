package com.memecommerce.product.infra.export;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.infra.repository.ProductAtomicRepositoryImplV1;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductTxnRepositoryV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandOutboundPortImplV1 implements ProductCommandOutboundPortV1 {

  private final ProductAtomicRepositoryV1 productAtomicRepository;

  @Override
  public ProductSnapshot updateSoldOut(String productId){
    // 1) 상품 조회 및 상태 변경
    Product product = productAtomicRepository.updateSoldOut(productId);

    // 2) 반환
    return ProductSnapshot.from(product);
  }
}
