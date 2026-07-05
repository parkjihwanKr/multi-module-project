package com.memecommerce.promotion.app.query.policy;

import com.memecommerce.promotion.domain.entity.Promotion;

public interface GetPromotionPolicy {
  void validateGet(Promotion promotion);
}
