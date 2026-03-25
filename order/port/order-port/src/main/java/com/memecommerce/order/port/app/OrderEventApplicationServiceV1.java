package com.memecommerce.order.port.app;

import com.memecommerce.order.port.usecase.outbox.reqeust.ConsumeOrderOutboxRequest;

public interface OrderEventApplicationServiceV1 {
  void consume(ConsumeOrderOutboxRequest cmd);
  void consumeRefund(ConsumeOrderOutboxRequest cmd);
}
