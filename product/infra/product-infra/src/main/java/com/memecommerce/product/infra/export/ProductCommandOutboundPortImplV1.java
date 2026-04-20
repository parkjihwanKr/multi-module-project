package com.memecommerce.product.infra.export;

import com.memecommerce.product.domain.entity.Product;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.repository.ProductAtomicRepositoryV1;
import com.memecommerce.product.port.snapshot.ProductSnapshot;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class ProductCommandOutboundPortImplV1 implements ProductCommandOutboundPortV1 {

  private final Clock clock;
  private final ProductAtomicRepositoryV1 productAtomicRepository;

  @Override
  public ProductSnapshot updateSoldOut(String productId){
    // 1) 현재 시간 조회
    Instant now = Instant.now(clock);

    // 1) 상품 조회 및 상태 변경
    Product product = productAtomicRepository.updateSoldOut(productId, now);

    // 2) 반환
    return ProductSnapshot.from(product);
  }
}
