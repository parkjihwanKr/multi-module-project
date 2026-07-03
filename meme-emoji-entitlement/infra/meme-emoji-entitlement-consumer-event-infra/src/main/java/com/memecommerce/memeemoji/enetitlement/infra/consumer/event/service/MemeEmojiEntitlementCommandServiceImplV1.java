package com.memecommerce.memeemoji.enetitlement.infra.consumer.event.service;

import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository.MemeEmojiEntitlementCommandDdbAdapterV1;
import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.domain.factory.MemeEmojiEntitlementFactory;
import com.memecommerce.memeemoji.entitlement.usecase.command.RefundMemeEmojiEntitlementCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiEntitlementCommandServiceImplV1 {
  private final Clock clock;
  private final MemeEmojiEntitlementCommandDdbAdapterV1 adapter;

  public void create(CreateMemeEmojiEntitlementCommand command){

    MemeEmojiEntitlement entitlement = MemeEmojiEntitlementFactory.of(
        command.getOrderId(),
        command.getMemeEmojiPackId(),
        command.getPaymentId(),
        command.getUserSub(),
        command.getPurchaseIdempotencyKey(),
        Instant.now(clock)
    );
    adapter.save(entitlement);
  }

  public void markRefunding(RefundMemeEmojiEntitlementCommand command) {
    adapter.markRefunding(
        command.getOrderId(),
        command.getUserSub(),
        command.getRefundReason(),
        command.getRefundIdempotencyKey(),
        Instant.now(clock));
  }
}
