package com.memecommerce.product.infra.export;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.repository.ProductCrudRepositoryV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductQueryOutboundPortImplV1 implements ProductQueryOutboundPortV1 {

  private final ProductCrudRepositoryV1 productCrudRepository;
  private final ProductAtomicRepositoryV1 productAtomicRepository;

  @Override
  public ProductSnapshot updateSoldOut(String productId){
    // 1) 상품 조회 및 상태 변경
    Product product = productAtomicRepository.updateSoldOut(productId);

    // 2) 반환
    return ProductSnapshot.from(product);
  }

  @Override
  public ProductSnapshot findOnSaleSnapshotById(String productId) {
    Product product = findById(productId);
    if (!product.getStatus().equals(ProductStatus.ON_SALE))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
    return ProductSnapshot.from(product);
  }

  private Product findById(String productId){
    return productCrudRepository.findById(productId).orElseThrow(
        ()-> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }
}
