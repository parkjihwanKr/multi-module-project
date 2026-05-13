package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;
import com.memecommerce.order.port.usecase.event.OrderOutboxConfirmPaymentFailureRequest;

public interface OrderOutboxCompensateServiceV1 {
  void request(OrderOutboxPrepareCompensateRequest req);
  void requestConfirmPaymentFailure(OrderOutboxConfirmPaymentFailureRequest req);
}
