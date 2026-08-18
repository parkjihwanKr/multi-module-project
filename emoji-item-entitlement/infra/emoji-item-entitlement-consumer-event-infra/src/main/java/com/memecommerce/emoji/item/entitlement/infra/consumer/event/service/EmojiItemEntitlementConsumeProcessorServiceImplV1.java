package com.memecommerce.emoji.item.entitlement.infra.consumer.event.service;

import com.memecommerce.emoji.item.entitlement.infra.consumer.event.repository.EmojiItemEntitlementAtomicDdbAdapterV1;
import com.memecommerce.emoji.item.entitlement.port.consumer.event.EmojiItemEntitlementConsumeProcessorServiceV1;
import com.memecommerce.emoji.item.entitlement.port.consumer.event.EmojiItemEntitlementConsumerMessage;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiItemEntitlementConsumeProcessorServiceImplV1
    implements EmojiItemEntitlementConsumeProcessorServiceV1 {
  private final Clock clock;
  private final EmojiItemEntitlementAtomicDdbAdapterV1 adapter;

  @Override
  public void consume(EmojiItemEntitlementConsumerMessage message) {
    if (message == null) throw new IllegalArgumentException("message is required");

    Instant now = Instant.now(clock);
    switch (message.eventType()) {
      case "CREATE" -> adapter.createIfAbsent(message, now);
      case "REFUNDING" -> adapter.markRefundingIfOwned(message, now);
      case "REFUNDED" -> adapter.markRefundedIfRefunding(message, now);
      default -> throw new IllegalArgumentException("unsupported entitlement eventType: " + message.eventType());
    }
  }
}
