package com.memecommerce.product.infra.export;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.repository.ProductQueryRepositoryV1;
import com.memecommerce.product.port.snapshot.ProductSalesSnapshot;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductQueryOutboundPortImplV1 implements ProductQueryOutboundPortV1 {

  private final ProductQueryRepositoryV1 productQueryRepository;

  @Override
  public ProductSnapshot findOnSaleSnapshotById(String productId) {
    Product product = findById(productId);
    if (!product.getStatus().equals(ProductStatus.ON_SALE))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
    return ProductSnapshot.from(product);
  }

  @Override
  public ProductSalesSnapshot getOnSalesSnapshot(String id) {
    Product product = findById(id);
    if (!product.getStatus().equals(ProductStatus.ON_SALE))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
    return ProductSalesSnapshot.from(product);
  }

  @Override
  public ProductSnapshot getSnapshotById(String id) {
    Product product = findById(id);
    return ProductSnapshot.from(product);
  }

  @Override
  public int getMyProductTotalCount(String sub) {
    return productQueryRepository.getMyProductTotalCount(sub);
  }

  private Product findById(String productId){
    return productQueryRepository.findById(productId).orElseThrow(
        ()-> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }
}
