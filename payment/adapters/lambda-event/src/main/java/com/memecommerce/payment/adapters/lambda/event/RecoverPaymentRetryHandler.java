package com.memecommerce.payment.adapters.lambda.event;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.common.contract.retry.ExecutionBudget;
import com.memecommerce.payment.wiring.PaymentWiring;
import com.memecommerce.payment.wiring.event.PaymentEventWiring;
import java.time.Duration;
import java.util.Map;

public final class RecoverPaymentRetryHandler implements RequestHandler<Map<String, Object>, Void> {
  @Override
  public Void handleRequest(Map<String, Object> event, Context context) {
    try (var budget =
        ExecutionBudget.start(
            Duration.ofMillis(Math.max(0, context.getRemainingTimeInMillis() - 1000)))) {
      if ("PG_CONFIRM".equals(event.get("stage")))
        PaymentWiring.orderConfirmApplicationService().recoverDueConfirmations();
      else PaymentEventWiring.eventApplicationService().recoverDueOutbox();
      return null;
    }
  }
}
