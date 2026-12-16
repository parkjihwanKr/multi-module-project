package com.memecommerce.promotion.app.register;

import com.memecommerce.promotion.contract.app.PrepareTimeSalePromotionApplicationServiceV1;
import com.memecommerce.promotion.domain.validator.TimeSalePromotionPolicy;
import com.memecommerce.promotion.domain.exception.PromotionCustomException;
import com.memecommerce.promotion.port.register.service.TimeSalePreparationServiceV1;
import java.time.Clock;

public final class PrepareTimeSalePromotionApplicationServiceImplV1
    implements PrepareTimeSalePromotionApplicationServiceV1 {
  private final TimeSalePreparationServiceV1 service;
  private final Clock clock;

  public PrepareTimeSalePromotionApplicationServiceImplV1(
      TimeSalePreparationServiceV1 service, Clock clock) {
    this.service = service;
    this.clock = clock;
  }

  public void processDue() {
    RuntimeException firstFailure = null;
    for (var promotion : service.getDue(clock.instant())) {
      try {
        if (service.isPrepared(promotion.getId())) continue;
        TimeSalePromotionPolicy.validatePeriod(
            promotion.getStartAt(), promotion.getEndAt(), TimeSalePromotionPolicy.ZONE);
        TimeSalePromotionPolicy.validateAllocations(
            promotion.getTargetType().getCode(),
            promotion.getTimeSaleDetails().getStockAllocations());
        service.prepare(promotion);
      } catch (RuntimeException failure) {
        if (firstFailure == null) firstFailure = failure;
      }
    }
    // 한 행사 준비 실패가 다른 행사의 재고 회수를 막지 않는다.
    try {
      service.settleDue(clock.instant());
    } catch (RuntimeException failure) {
      if (firstFailure == null) firstFailure = failure;
      else firstFailure.addSuppressed(failure);
    }
    if (firstFailure instanceof PromotionCustomException promotionFailure) throw promotionFailure;
    if (firstFailure != null) throw PromotionCustomException.operationFailed("타임세일 준비·정산에 실패했습니다.", firstFailure);
  }
}
