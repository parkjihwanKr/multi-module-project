package com.memecommerce.promotion.adapters.lambda.schedule;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.common.error.exception.BusinessException;
import com.memecommerce.promotion.contract.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.contract.usecase.response.CleanupPromotionResponse;
import com.memecommerce.promotion.wiring.schedule.PromotionScheduleWiring;
import java.util.Map;
import java.util.Objects;

public class CleanupPromotionHandler implements RequestHandler<Map<String, Object>, Void> {

  private final PromotionRetentionApplicationServiceV1 applicationService;

  public CleanupPromotionHandler(PromotionRetentionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public CleanupPromotionHandler() {
    this(PromotionScheduleWiring.retentionApplicationService());
  }

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    try {
      context.getLogger().log("[promotion-cleanup] cleanup started\n");

      CleanupPromotionResponse result = applicationService.cleanupExpired();

      context
          .getLogger()
          .log(
              "[promotion-cleanup] cleanup completed. softDeletedCount="
                  + result.getSoftDeletedCount()
                  + ", hardDeletedCount="
                  + result.getHardDeletedCount()
                  + ", totalDeletedCount="
                  + result.totalDeletedCount()
                  + "\n");
      return null;
    } catch (BusinessException exception) {
      context
          .getLogger()
          .log(
              "[promotion-cleanup] cleanup failed. error="
                  + exception.getClass().getSimpleName()
                  + ", message="
                  + exception.getMessage()
                  + "\n");
      throw new IllegalStateException("Promotion cleanup failed", exception);
    } catch (Exception exception) {
      context
          .getLogger()
          .log(
              "[promotion-cleanup] cleanup failed. error="
                  + exception.getClass().getSimpleName()
                  + ", message="
                  + exception.getMessage()
                  + "\n");
      throw new IllegalStateException("Promotion cleanup failed", exception);
    }
  }
}
