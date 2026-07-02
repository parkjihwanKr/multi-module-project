package com.memecommerce.memeemoji.entitlement.adapters.lambda.consumer.event.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.memeemoji.entitlement.port.consumer.event.usecase.message.MemeEmojiEntitlementOutboxConsumerMessage;

public final class MemeEmojiEntitlementOutboxConsumeConverter {
  private static final ObjectMapper MAPPER = new ObjectMapper();

  private MemeEmojiEntitlementOutboxConsumeConverter() {}

  public static MemeEmojiEntitlementOutboxConsumerMessage toMessage(String body) {
    if (body == null || body.isBlank()) {
      throw new IllegalArgumentException("SQS body is required");
    }
    try {
      return MAPPER.readValue(body, MemeEmojiEntitlementOutboxConsumerMessage.class);
    } catch (Exception e) {
      throw new IllegalArgumentException("Invalid EmojiEntitlement outbox message", e);
    }
  }
}
