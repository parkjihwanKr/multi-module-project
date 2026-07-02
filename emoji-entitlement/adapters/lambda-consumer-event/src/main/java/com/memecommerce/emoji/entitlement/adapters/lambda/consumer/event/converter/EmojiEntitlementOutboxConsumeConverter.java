package com.memecommerce.emoji.entitlement.adapters.lambda.consumer.event.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.entitlement.port.consumer.event.usecase.message.EmojiEntitlementOutboxConsumerMessage;

public final class EmojiEntitlementOutboxConsumeConverter {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private EmojiEntitlementOutboxConsumeConverter() {}

  public static EmojiEntitlementOutboxConsumerMessage toMessage(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS body is required");
    }
    try {
      return MAPPER.readValue(body, EmojiEntitlementOutboxConsumerMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid EmojiEntitlement outbox message", e);
    }
  }
}
