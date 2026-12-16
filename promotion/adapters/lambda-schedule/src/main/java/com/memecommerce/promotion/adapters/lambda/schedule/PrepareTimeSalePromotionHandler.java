package com.memecommerce.promotion.adapters.lambda.schedule;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.promotion.contract.app.PrepareTimeSalePromotionApplicationServiceV1;
import com.memecommerce.promotion.wiring.register.RegisterPromotionWiring;
import java.util.Map;
import java.util.Objects;

public final class PrepareTimeSalePromotionHandler
    implements RequestHandler<Map<String, Object>, Void> {
  private final PrepareTimeSalePromotionApplicationServiceV1 applicationService;

  public PrepareTimeSalePromotionHandler() {
    this(RegisterPromotionWiring.timeSaleApplicationService());
  }

  public PrepareTimeSalePromotionHandler(
      PrepareTimeSalePromotionApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public Void handleRequest(Map<String, Object> event, Context context) {
    try (var budget =
        com.memecommerce.common.contract.retry.ExecutionBudget.start(
            java.time.Duration.ofMillis(Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      applicationService.processDue();
      return null;
    }
  }
}
