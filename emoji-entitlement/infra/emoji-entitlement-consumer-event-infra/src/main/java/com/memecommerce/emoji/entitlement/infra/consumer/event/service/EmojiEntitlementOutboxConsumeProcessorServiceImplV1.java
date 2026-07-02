package com.memecommerce.emoji.entitlement.infra.consumer.event.service;

import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateEmojiEntitlementCommand;
import com.memecommerce.emoji.entitlement.infra.consumer.event.repository.EmojiEntitlementOutboxConsumeDdbAdapterV1;
import com.memecommerce.emoji.entitlement.infra.ddb.schema.EmojiEntitlementOutboxDdbSchema;
import com.memecommerce.emoji.entitlement.port.consumer.event.service.EmojiEntitlementOutboxConsumeProcessorServiceV1;
import com.memecommerce.emoji.entitlement.port.consumer.event.usecase.message.EmojiEntitlementOutboxConsumerMessage;
import java.time.Clock;
import java.time.Instant;

public class EmojiEntitlementOutboxConsumeProcessorServiceImplV1
    implements EmojiEntitlementOutboxConsumeProcessorServiceV1 {
  private final Clock clock;
  private final EmojiEntitlementOutboxConsumeDdbAdapterV1 outboxAdapter;
  private final EmojiEntitlementCommandOutboundPortV1 commandOutboundPort;

  public EmojiEntitlementOutboxConsumeProcessorServiceImplV1(
      Clock clock,
      EmojiEntitlementOutboxConsumeDdbAdapterV1 outboxAdapter,
      EmojiEntitlementCommandOutboundPortV1 commandOutboundPort) {
    if (clock == null) {
      throw new IllegalArgumentException("clock is required");
    }
    if (outboxAdapter == null) {
      throw new IllegalArgumentException("outboxAdapter is required");
    }
    if (commandOutboundPort == null) {
      throw new IllegalArgumentException("commandOutboundPort is required");
    }
    this.clock = clock;
    this.outboxAdapter = outboxAdapter;
    this.commandOutboundPort = commandOutboundPort;
  }

  @Override
  public void consume(EmojiEntitlementOutboxConsumerMessage message) {
    validate(message);
    if (!EmojiEntitlementOutboxDdbSchema.TYPE_CREATE_ENTITLEMENT.equals(message.type())) {
      return;
    }

    if (!outboxAdapter.markProcessingIfPending(message.id(), now())) {
      return;
    }

    try {
      commandOutboundPort.create(
          CreateEmojiEntitlementCommand.of(
              message.orderId(),
              message.emojiPackId(),
              message.paymentId(),
              message.userSub(),
              message.purchaseIdempotencyKey()));
      outboxAdapter.markDoneIfProcessing(message.id(), now());
    } catch (RuntimeException e) {
      outboxAdapter.markFailed(message.id(), errorMessage(e), now());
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
