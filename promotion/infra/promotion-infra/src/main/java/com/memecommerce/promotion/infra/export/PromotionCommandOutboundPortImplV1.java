package com.memecommerce.promotion.infra.export;

import com.memecommerce.promotion.port.export.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.repository.PromotionAtomicRepositoryV1;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class PromotionCommandOutboundPortImplV1 implements PromotionCommandOutboundPortV1 {

  private final PromotionAtomicRepositoryV1 atomicRepository;

  @Override
  public long increaseViewCount(){
    return 0L;
  }
}
