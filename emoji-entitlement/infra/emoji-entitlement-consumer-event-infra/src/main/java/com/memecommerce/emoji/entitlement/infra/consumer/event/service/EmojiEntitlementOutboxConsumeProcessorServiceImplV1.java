package com.memecommerce.emoji.entitlement.infra.consumer.event.service;

import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.domain.factory.EmojiEntitlementFactory;
import com.memecommerce.emoji.entitlement.infra.consumer.event.repository.EmojiEntitlementOutboxConsumeDdbAdapterV1;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema;
import com.memecommerce.emoji.entitlement.port.consumer.event.service.EmojiEntitlementOutboxConsumeProcessorServiceV1;
import com.memecommerce.emoji.entitlement.port.consumer.event.usecase.message.EmojiEntitlementOutboxConsumerMessage;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiEntitlementOutboxConsumeProcessorServiceImplV1
    implements EmojiEntitlementOutboxConsumeProcessorServiceV1 {
  private final Clock clock;
  private final EmojiEntitlementOutboxConsumeDdbAdapterV1 adapter;

  @Override
  public void consume(EmojiEntitlementOutboxConsumerMessage message) {
    validate(message);
    if (!isSupported(message.type())) {
      return;
    }

    if (!adapter.markProcessingIfPending(message.id(), now())) {
      return;
    }

    try {
      if (EmojiEntitlementOutboxDdbSchema.TYPE_REFUNDING_ENTITLEMENT.equals(message.type())) {
        adapter.markRefunding(
            message.orderId(),
            message.userSub(),
            refundReason(message.payload()),
            message.purchaseIdempotencyKey());
      } else {
        EmojiEntitlement emojiEntitlement = EmojiEntitlementFactory.of(
            message.orderId(), message.emojiPackId(), message.paymentId(),
            message.userSub(), message.purchaseIdempotencyKey(), Instant.now(clock));
        adapter.create(emojiEntitlement);
      }
      adapter.markDoneIfProcessing(message.id(), now());
    } catch (RuntimeException e) {
      adapter.markFailed(message.id(), errorMessage(e), now());
      throw e;
    }
  }

  private void validate(EmojiEntitlementOutboxConsumerMessage message) {
    if (message == null) {
      throw new IllegalArgumentException("message is required");
    }
    requireNonBlank("id", message.id());
    requireNonBlank("type", message.type());
    requireNonBlank("orderId", message.orderId());
    requireNonBlank("emojiPackId", message.emojiPackId());
    requireNonBlank("paymentId", message.paymentId());
    requireNonBlank("userSub", message.userSub());
    requireNonBlank("purchaseIdempotencyKey", message.purchaseIdempotencyKey());
  }

  private boolean isSupported(String type) {
    return EmojiEntitlementOutboxDdbSchema.TYPE_CREATE_ENTITLEMENT.equals(type)
        || EmojiEntitlementOutboxDdbSchema.TYPE_REFUNDING_ENTITLEMENT.equals(type);
  }

  private String refundReason(String payload) {
    String value = jsonString(payload, "refundReason");
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("refundReason is required");
    }
    return value;
  }

  private String jsonString(String payload, String fieldName) {
    if (payload == null || payload.isBlank()) {
      return null;
    }
    String pattern = "\"" + fieldName + "\":\"";
    int start = payload.indexOf(pattern);
    if (start < 0) {
      return null;
    }
    start += pattern.length();
    int end = payload.indexOf("\"", start);
    return end < 0 ? null : payload.substring(start, end);
  }

  private void requireNonBlank(String name, String value) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(name + " is required");
    }
  }

  private Instant now() {
    return Instant.now(clock);
  }

  private String errorMessage(RuntimeException e) {
    String message = e.getMessage();
    return e.getClass().getSimpleName() + (message == null || message.isBlank() ? "" : ": " + message);
  }
}
