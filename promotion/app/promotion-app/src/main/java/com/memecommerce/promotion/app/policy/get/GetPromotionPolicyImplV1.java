package com.memecommerce.promotion.app.policy.get;

import com.memecommerce.promotion.domain.entity.Promotion;
import com.memecommerce.promotion.domain.entity.PromotionStatus;

public class GetPromotionPolicyImplV1 implements GetPromotionPolicy{

  @Override
  public void validateGet(Promotion promotion) {
    // 1) 완료/종료된 프로모션인지 확인
    PromotionStatus.isDisplayStatus(promotion.getStatus());
  }
}
