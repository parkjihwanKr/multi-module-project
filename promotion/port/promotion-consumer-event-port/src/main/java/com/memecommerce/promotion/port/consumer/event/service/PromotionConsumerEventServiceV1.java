package com.memecommerce.promotion.port.consumer.event.service;

import com.memecommerce.promotion.port.consumer.event.usecase.command.ConsumePromotionOutboxCommand;

public interface PromotionConsumerEventServiceV1 {
  void consume(ConsumePromotionOutboxCommand singleCommand);
}
