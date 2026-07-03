package com.memecommerce.order.port.stream.event.service;

import com.memecommerce.order.port.stream.event.usecase.command.PublishOrderOutboxToQueueCommand;

public interface OrderStreamEventServiceV1 {
  void publishToQueue(PublishOrderOutboxToQueueCommand cmd);
}
