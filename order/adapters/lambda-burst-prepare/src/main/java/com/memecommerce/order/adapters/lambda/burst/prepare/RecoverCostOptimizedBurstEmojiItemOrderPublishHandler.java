package com.memecommerce.order.adapters.lambda.burst.prepare;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.order.wiring.burst.prepare.CostOptimizedBurstPrepareEmojiItemOrderWiring;
import java.time.Duration;
import java.util.Map;

public final class RecoverCostOptimizedBurstEmojiItemOrderPublishHandler
    implements RequestHandler<Map<String, Object>, Void> {

  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    try (var budget =
        ExecutionBudget.start(
            Duration.ofMillis(Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      CostOptimizedBurstPrepareEmojiItemOrderWiring.applicationService().recoverPendingPublishes();
      return null;
    }
  }
}
