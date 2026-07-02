package com.memecommerce.emoji.entitlement.infra.consumer.event.service;

import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository.MemeEmojiEntitlementOutboxConsumeDdbAdapterV1;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.service.CreateMemeEmojiEntitlementCommand;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.schema.MemeEmojiEntitlementOutboxDdbSchema;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.service.MemeEmojiEntitlementCommandServiceImplV1;
import com.memecommerce.memeemoji.entitlement.port.consumer.event.service.MemeEmojiEntitlementOutboxConsumeProcessorServiceV1;
import com.memecommerce.memeemoji.entitlement.port.consumer.event.usecase.message.MemeEmojiEntitlementOutboxConsumerMessage;
import java.time.Clock;
import java.time.Instant;

public class MemeEmojiEntitlementOutboxConsumeProcessorServiceImplV1
    implements MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 {
  private final Clock clock;
  private final MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 outboxAdapter;
  private final MemeEmojiEntitlementCommandServiceImplV1 commandService;

  public MemeEmojiEntitlementOutboxConsumeProcessorServiceImplV1(
      Clock clock,
      MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 outboxAdapter,
      MemeEmojiEntitlementCommandServiceImplV1 commandService) {
    if (clock == null) {
      throw new IllegalArgumentException("clock is required");
    }
    if (outboxAdapter == null) {
      throw new IllegalArgumentException("outboxAdapter is required");
    }
    if (commandService == null) {
      throw new IllegalArgumentException("commandService is required");
    }
    this.clock = clock;
    this.outboxAdapter = outboxAdapter;
    this.commandService = commandService;
  }

  @Override
  public void consume(MemeEmojiEntitlementOutboxConsumerMessage message) {
    validate(message);
    if (!MemeEmojiEntitlementOutboxDdbSchema.TYPE_CREATE_ENTITLEMENT.equals(message.type())) {
      return;
    }

    if (!outboxAdapter.markProcessingIfPending(message.id(), now())) {
      return;
    }

    try {
      commandService.create(
          CreateMemeEmojiEntitlementCommand.of(
              message.orderId(),
              message.memeEmojiPackId(),
              message.paymentId(),
              message.userSub(),
              message.purchaseIdempotencyKey()));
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
