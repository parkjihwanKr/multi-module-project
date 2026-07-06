package com.memecommerce.memeemoji.enetitlement.infra.consumer.event.service;

import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.command.CreateMemeEmojiEntitlementCommand;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.command.RefundMemeEmojiEntitlementCommand;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository.MemeEmojiEntitlementOutboxConsumeDdbAdapterV1;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementOutboxDdbSchema;
import com.memecommerce.memeemoji.entitlement.port.consumer.event.service.MemeEmojiEntitlementOutboxConsumeProcessorServiceV1;
import com.memecommerce.memeemoji.entitlement.port.consumer.event.usecase.message.MemeEmojiEntitlementOutboxConsumerMessage;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiEntitlementOutboxConsumeProcessorServiceImplV1
    implements MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 {
  private final Clock clock;
  private final MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 outboxAdapter;
  private final MemeEmojiEntitlementCommandOutboundServiceImplV1 commandService;

  @Override
  public void consume(MemeEmojiEntitlementOutboxConsumerMessage message) {
    validate(message);
    if (!isSupported(message.type())) {
      return;
    }

    if (!outboxAdapter.markProcessingIfPending(message.id(), now())) {
      return;
    }

    try {
      if (MemeEmojiEntitlementOutboxDdbSchema.TYPE_REFUNDING_ENTITLEMENT.equals(message.type())) {
        commandService.markRefunding(
            RefundMemeEmojiEntitlementCommand.of(
                message.orderId(),
                message.userSub(),
                refundReason(message.payload()),
                message.purchaseIdempotencyKey()));
      } else {
        commandService.create(
            CreateMemeEmojiEntitlementCommand.of(
                message.orderId(),
                message.memeEmojiPackId(),
                message.paymentId(),
                message.userSub(),
                message.purchaseIdempotencyKey()));
      }
      outboxAdapter.markDoneIfProcessing(message.id(), now());
    } catch (RuntimeException e) {
      outboxAdapter.markFailed(message.id(), errorMessage(e), now());
      throw e;
    }
  }

  private void validate(MemeEmojiEntitlementOutboxConsumerMessage message) {
    if (message == null) {
      throw new IllegalArgumentException("message is required");
    }
    requireNonBlank("id", message.id());
    requireNonBlank("type", message.type());
    requireNonBlank("orderId", message.orderId());
    requireNonBlank("memeEmojiPackId", message.memeEmojiPackId());
    requireNonBlank("paymentId", message.paymentId());
    requireNonBlank("userSub", message.userSub());
    requireNonBlank("purchaseIdempotencyKey", message.purchaseIdempotencyKey());
  }

  private boolean isSupported(String type) {
    return MemeEmojiEntitlementOutboxDdbSchema.TYPE_CREATE_ENTITLEMENT.equals(type)
        || MemeEmojiEntitlementOutboxDdbSchema.TYPE_REFUNDING_ENTITLEMENT.equals(type);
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
