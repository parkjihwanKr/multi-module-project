package com.memecommerce.order.adapters.lambda.delivery.webhook;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.order.port.delivery.service.AutoConfirmCompletedOrderServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import com.memecommerce.order.wiring.delivery.OrderDeliveryWiring;
import java.util.Map;
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AutoConfirmCompletedOrderHandler implements RequestHandler<Map<String, String>, Void> {
  private final AutoConfirmCompletedOrderServiceV1 applicationService;

  public AutoConfirmCompletedOrderHandler(AutoConfirmCompletedOrderServiceV1 applicationService) {
    this.applicationService = Objects.requireNonNull(applicationService, "applicationService");
  }

  public AutoConfirmCompletedOrderHandler() {
    this(OrderDeliveryWiring.autoConfirmCompletedOrderService());
  }

  @Override
  public Void handleRequest(Map<String, String> event, Context context) {
    if (event != null && "dueProducts".equals(event.get("mode"))) {
      applicationService.confirmDueProducts();
      return null;
    }
    String orderId = event == null ? null : event.get("orderId");
    applicationService.confirm(AutoConfirmCompletedOrderCommand.of(orderId));
    return null;
  }
}
