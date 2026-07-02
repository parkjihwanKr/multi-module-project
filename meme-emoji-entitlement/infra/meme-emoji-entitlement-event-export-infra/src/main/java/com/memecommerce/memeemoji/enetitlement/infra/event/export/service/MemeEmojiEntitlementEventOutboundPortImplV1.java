package com.memecommerce.memeemoji.enetitlement.infra.event.export.service;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.factory.MemeEmojiEntitlementOutboxFactory;
import com.memecommerce.memeemoji.enetitlement.infra.ddb.outbox.MemeEmojiEntitlementOutbox;
import com.memecommerce.memeemoji.enetitlement.infra.event.export.repository.MemeEmojiEntitlementOutboxAdapterV1;

import com.memecommere.memeemoji.entitlement.port.event.export.service.MemeEmojiEntitlementEventOutboundPortV1;
import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateMemeEmojiEntitlementOutboxCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiEntitlementEventOutboundPortImplV1
    implements MemeEmojiEntitlementEventOutboundPortV1 {

  private final Clock clock;
  private final MemeEmojiEntitlementOutboxFactory factory;
  private final MemeEmojiEntitlementOutboxAdapterV1 adapter;

  @Override
  public void createOutbox(CreateMemeEmojiEntitlementOutboxCommand command) {
    MemeEmojiEntitlementOutbox outbox = factory.of(
        command.getOrderId(),
        command.getEmojiPackId(),
        command.getPaymentId(),
        command.getUserSub(),
        command.getPurchaseIdempotencyKey(),
        Instant.now(clock));

    adapter.create(outbox);
  }
}
