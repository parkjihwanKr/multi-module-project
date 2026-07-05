package com.memecommerce.promotion.contract.app;

import com.memecommerce.promotion.contract.usecase.response.CleanupPromotionResponse;

public interface PromotionRetentionApplicationServiceV1 {
  CleanupPromotionResponse cleanupExpired();

}
