package com.memecommerce.promotion.port.service;

import com.memecommerce.promotion.domain.entity.Promotion;

public interface PromotionSchedulerServiceV1 {
  void schedule(Promotion promotion);
}
