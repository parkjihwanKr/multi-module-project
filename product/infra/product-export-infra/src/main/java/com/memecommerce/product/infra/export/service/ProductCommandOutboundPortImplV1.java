package com.memecommerce.product.infra.export.service;

import com.memecommerce.product.port.export.snapshot.ProductSnapshot;
import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.infra.export.repository.ProductSnapshotDdbOutboundAdapterImplV1;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandOutboundPortImplV1 implements ProductCommandOutboundPortV1 {

  private final Clock clock;
  private final ProductSnapshotDdbOutboundAdapterImplV1 adapter;

  @Override
  public ProductSnapshot updateSoldOut(String productId){
    // 1) 현재 시간 조회
    Instant now = Instant.now(clock);

    // 1) 상품 조회 및 상태 변경
    Product product = adapter.updateSoldOut(productId, now);

    // 2) 반환
    return ProductSnapshot.of(
        product.getId(),
        product.getUserSub(),
        product.getName(),
        product.getDescription(),
        product.getPrice(),
        product.getStatus().getCode(),
        product.getCoverImageKey(),
        product.getViewCount() == null ? 0L : product.getViewCount()
    );
  }
}
