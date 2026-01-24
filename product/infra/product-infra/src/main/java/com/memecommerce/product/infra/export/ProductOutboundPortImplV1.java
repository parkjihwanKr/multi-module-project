package com.memecommerce.product.infra.export;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.mapper.ProductSnapshotMapper;
import com.memecommerce.product.infra.mapper.ProductThumbnailSnapshotMapper;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.port.repository.ProductRepositoryV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import com.memecommerce.product.port.snapshot.ProductThumbnailSnapshot;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductOutboundPortImplV1 implements ProductOutboundPortV1 {
  private final ProductRepositoryV1 productRepository;

  @Override
  public ProductSnapshot findOnSaleSnapshotById(String productId) {
    Product product = productRepository.getOne(productId).orElseThrow(
        ()-> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
    if (!product.getStatus().equals(ProductStatus.ON_SALE))
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
    return ProductSnapshotMapper.from(product);
  }

  @Override
  public ProductThumbnailSnapshot findThumbnailById(String productId) {
    Product product = findById(productId);
    return ProductThumbnailSnapshotMapper.from(product);
  }

  @Override
  public List<ProductThumbnailSnapshot> batchFindThumbnailsByIds(Set<String> productIds) {
    List<Product> products = productRepository.findByIds(productIds);
    if (products == null) return List.of();
    return ProductThumbnailSnapshotMapper.from(products);
  }

  @Override
  public void assertOwnedBy(String productId, String ownerSub){

  }

  private Product findById(String productId){
    return productRepository.getOne(productId).orElseThrow(
        ()-> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }
}
