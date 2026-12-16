package com.memecommerce.product.infra.export.service;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.domain.entity.ProductStatus;
import com.memecommerce.product.domain.exception.ProductCustomException;
import com.memecommerce.product.domain.exception.ProductExceptionCode;
import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.product.port.export.snapshot.BurstProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSalesSnapshot;
import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import lombok.RequiredArgsConstructor;
@RequiredArgsConstructor
public class ProductQueryOutboundPortImplV1 implements ProductQueryOutboundPortV1 {

  private final ProductSnapshotDdbOutboundAdapterImplV1 adapter;

  @Override
  public ProductSnapshot findOnSaleSnapshotById(String productId) {
    Product product = findById(productId);

    if (!product.getStatus().equals(ProductStatus.ON_SALE)) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
    }

    return ProductSnapshot.of(
        product.getId(),
        product.getUserSub(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        product.getStatus().getCode(),
        product.getCoverImageKey(),
        product.getVer());
  }

  @Override
  public BurstProductSalesSnapshot getBurstSalesSnapshot(String id) {
    return adapter.getBurstSalesSnapshot(id);
  }

  @Override
  public ProductSalesSnapshot getOnSalesSnapshot(String id) {
    Product product = findById(id);

    if (!product.getStatus().equals(ProductStatus.ON_SALE)) {
      throw new ProductCustomException(ProductExceptionCode.NOT_MATCH_ON_SALE_STATUS);
    }

    return ProductSalesSnapshot.of(
        product.getId(),
        product.getUserSub(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        product.getStatus().getCode(),
        product.getSaleStartAt(),
        product.getSaleEndAt());
  }

  @Override
  public ProductSnapshot getSnapshotById(String id) {
    Product product = findById(id);

    return ProductSnapshot.of(
        product.getId(),
        product.getUserSub(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        product.getStatus().getCode(),
        product.getCoverImageKey(),
        product.getVer());
  }

  @Override
  public int getMyProductTotalCount(String sub) {
    return adapter.getMyProductTotalCount(sub);
  }

  private Product findById(String productId) {
    return adapter
        .findById(productId)
        .orElseThrow(() -> new ProductCustomException(ProductExceptionCode.NOT_FOUND));
  }
}
