package com.memecommerce.emoji.item.entitlement.adapters.lambda.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.item.entitlement.port.consumer.event.EmojiItemEntitlementConsumerMessage;

public final class EmojiItemEntitlementConsumerConverter {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private EmojiItemEntitlementConsumerConverter() {}

  public static EmojiItemEntitlementConsumerMessage toMessage(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS body is required");
    }
    try {
      return MAPPER.readValue(body, EmojiItemEntitlementConsumerMessage.class);
    } catch (Exception exception) {
      throw new IllegalArgumentException("Invalid emoji item entitlement message", exception);
    }
  }
}
