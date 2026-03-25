package com.memecommerce.order.port.service;

import com.memecommerce.order.port.usecase.event.OrderOutboxPrepareCompensateRequest;

public interface OrderOutboxCompensateServiceV1 {
  void request(OrderOutboxPrepareCompensateRequest req);
}
