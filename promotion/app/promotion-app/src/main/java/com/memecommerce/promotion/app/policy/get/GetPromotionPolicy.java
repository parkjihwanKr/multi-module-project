package com.memecommerce.promotion.app.policy.get;

import com.memecommerce.promotion.domain.entity.Promotion;

public interface GetPromotionPolicy {
  void validateGet(Promotion promotion);
}
