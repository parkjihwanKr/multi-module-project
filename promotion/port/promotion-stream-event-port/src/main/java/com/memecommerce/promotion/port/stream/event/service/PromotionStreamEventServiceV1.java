package com.memecommerce.promotion.port.stream.event.service;

import com.memecommerce.promotion.port.stream.event.usecase.command.PublishPromotionOutboxToQueueCommand;

public interface PromotionStreamEventServiceV1 {
  void publishToQueue(PublishPromotionOutboxToQueueCommand command);
}
