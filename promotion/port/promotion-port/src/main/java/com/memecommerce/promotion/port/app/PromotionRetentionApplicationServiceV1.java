package com.memecommerce.promotion.port.app;

import com.memecommerce.promotion.port.usecase.response.CleanupPromotionResponse;

public interface PromotionRetentionApplicationServiceV1 {
  CleanupPromotionResponse cleanupExpired();
}
