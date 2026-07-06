package com.memecommerce.emoji.entitlement.infra.event.export.service;

import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateEmojiEntitlementOutboxCommand;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateRefundingEmojiEntitlementOutboxCommand;
import com.memecommerce.emoji.entitlement.infra.ddb.factory.EmojiEntitlementOutboxFactory;
import com.memecommerce.emoji.entitlement.infra.ddb.outbox.EmojiEntitlementOutbox;
import com.memecommerce.emoji.entitlement.infra.event.export.repository.EmojiEntitlementOutboxAdapterV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiEntitlementCommandOutboundPortImplV1 implements
    EmojiEntitlementCommandOutboundPortV1 {

  private final Clock clock;
  private final EmojiEntitlementOutboxFactory factory;
  private final EmojiEntitlementOutboxAdapterV1 adapter;

  @Override
  public void createOutbox(CreateEmojiEntitlementOutboxCommand command) {
    EmojiEntitlementOutbox outbox = factory.of(
        command.getOrderId(),
        command.getEmojiPackId(),
        command.getPaymentId(),
        command.getUserSub(),
        command.getPurchaseIdempotencyKey(),
        Instant.now(clock));

    adapter.create(outbox);
  }

  @Override
  public void createRefundingOutbox(CreateRefundingEmojiEntitlementOutboxCommand command) {
    EmojiEntitlementOutbox outbox = factory.refunding(
        command.getOrderId(),
        command.getEmojiPackId(),
        command.getUserSub(),
        command.getRefundReason(),
        command.getRefundIdempotencyKey(),
        Instant.now(clock));

    adapter.create(outbox);
  }
}
