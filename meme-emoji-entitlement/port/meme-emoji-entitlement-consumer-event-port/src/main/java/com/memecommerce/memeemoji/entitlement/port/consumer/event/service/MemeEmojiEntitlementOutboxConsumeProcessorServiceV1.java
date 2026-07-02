package com.memecommerce.memeemoji.entitlement.port.consumer.event.service;

import com.memecommerce.memeemoji.entitlement.port.consumer.event.usecase.message.MemeEmojiEntitlementOutboxConsumerMessage;

public interface MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 {
  void consume(MemeEmojiEntitlementOutboxConsumerMessage message);
}
