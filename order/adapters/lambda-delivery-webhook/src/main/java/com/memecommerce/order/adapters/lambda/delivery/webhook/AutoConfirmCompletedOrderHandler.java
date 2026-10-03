package com.memecommerce.order.adapters.lambda.delivery.webhook;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.memecommerce.order.port.delivery.service.AutoConfirmCompletedOrderServiceV1;
import com.memecommerce.order.port.delivery.usecase.command.AutoConfirmCompletedOrderCommand;
import com.memecommerce.order.wiring.delivery.OrderDeliveryWiring;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AutoConfirmCompletedOrderHandler implements RequestHandler<Map<String, String>, Void> {
  private final AutoConfirmCompletedOrderServiceV1 autoConfirmService;

  public AutoConfirmCompletedOrderHandler(AutoConfirmCompletedOrderServiceV1 autoConfirmService) {
    this.autoConfirmService = autoConfirmService;
  }

  public AutoConfirmCompletedOrderHandler() {
    this(OrderDeliveryWiring.autoConfirmCompletedOrderService());
  }

  @Override
  public Void handleRequest(Map<String, String> event, Context context) {
    String orderId = event == null ? null : event.get("orderId");
    autoConfirmService.confirm(new AutoConfirmCompletedOrderCommand(orderId));
    return null;
  }
}
