package com.memecommerce.emoji.item.entitlement.port.consumer.event;

public interface EmojiItemEntitlementConsumeProcessorServiceV1 {
  void consume(EmojiItemEntitlementConsumerMessage message);
}
