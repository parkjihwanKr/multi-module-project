package com.memecommerce.product.port.stream.event.service;

import com.memecommerce.product.port.stream.event.usecase.command.PublishProductStreamEventToQueueCommand;

public interface ProductStreamEventServiceV1 {
  void publishToQueue(PublishProductStreamEventToQueueCommand command);
}
