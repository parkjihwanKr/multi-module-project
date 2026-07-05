package com.memecommerce.promotion.adapters.lambda.schedule;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.promotion.contract.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.CleanupPromotionResponse;
import com.memecommerce.promotion.wiring.schedule.PromotionScheduleWiring;
import java.util.Map;

public class CleanupPromotionHandler implements RequestHandler<Map<String, Object>, Void> {

  private final PromotionRetentionApplicationServiceV1 retentionApplicationService;

  public CleanupPromotionHandler(
      PromotionRetentionApplicationServiceV1 retentionApplicationService) {
    this.retentionApplicationService = retentionApplicationService;
  }

  public CleanupPromotionHandler() {
    this(PromotionScheduleWiring.retentionApplicationService());
  }

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    try {
      context.getLogger().log("[promotion-cleanup] cleanup started\n");

      CleanupPromotionResponse result = retentionApplicationService.cleanupExpired();

      context.getLogger().log(
          "[promotion-cleanup] cleanup completed. softDeletedCount="
              + result.getSoftDeletedCount()
              + ", hardDeletedCount="
              + result.getHardDeletedCount()
              + ", totalDeletedCount="
              + result.totalDeletedCount()
              + "\n");
      return null;
    } catch (Exception e) {
      context.getLogger().log(
          "[promotion-cleanup] cleanup failed. error="
              + e.getClass().getSimpleName()
              + ", message="
              + e.getMessage()
              + "\n");
      throw new IllegalStateException("Promotion cleanup failed", e);
    }
  }
}
