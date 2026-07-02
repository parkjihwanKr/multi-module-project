package com.memecommerce.emoji.entitlement.port.consumer.event.service;

import com.memecommerce.emoji.entitlement.port.consumer.event.usecase.message.EmojiEntitlementOutboxConsumerMessage;

public interface EmojiEntitlementOutboxConsumeProcessorServiceV1 {
  void consume(EmojiEntitlementOutboxConsumerMessage message);
}
