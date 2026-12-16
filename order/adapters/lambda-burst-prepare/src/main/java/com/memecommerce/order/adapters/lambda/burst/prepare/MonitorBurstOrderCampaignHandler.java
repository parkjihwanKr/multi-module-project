package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.order.contract.app.BurstCampaignApplicationServiceV1;
import com.memecommerce.order.wiring.burst.prepare.OrderBurstOperationsWiring;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;

public final class MonitorBurstOrderCampaignHandler
    implements RequestHandler<Map<String, Object>, Void> {
  private final BurstCampaignApplicationServiceV1 applicationService;

  public MonitorBurstOrderCampaignHandler() {
    this(OrderBurstOperationsWiring.campaign());
  }

  public MonitorBurstOrderCampaignHandler(BurstCampaignApplicationServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public Void handleRequest(Map<String, Object> event, Context context) {
    try (var budget =
        ExecutionBudget.start(
            Duration.ofMillis(Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      applicationService.monitor();
      return null;
    }
  }
}
