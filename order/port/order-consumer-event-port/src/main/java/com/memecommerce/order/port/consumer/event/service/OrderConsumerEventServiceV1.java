package com.memecommerce.order.port.consumer.event.service;

import com.memecommerce.order.port.consumer.event.usecase.command.ConsumeOrderOutboxCommand;

public interface OrderConsumerEventServiceV1 {
  void consume(ConsumeOrderOutboxCommand cmd);
}
