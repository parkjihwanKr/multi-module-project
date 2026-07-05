package com.memecommerce.promotion.infra.refund.service;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.infra.refund.repsitory.RefundPromotionRepositoryV1;
import com.memecommerce.promotion.port.refund.service.RefundPromotionServiceV1;
import com.memecommerce.promotion.port.refund.usecase.command.PatchPromotionCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class RefundPromotionServiceImplV1 implements RefundPromotionServiceV1 {
  private final Clock clock;
  private final RefundPromotionRepositoryV1 repository;

  @Override
  public Promotion refund(PatchPromotionCommand command){
    return repository.refund(command, Instant.now(clock));
  }
}
