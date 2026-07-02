package com.memecommerce.emoji.entitlement.infra.service;

import com.memecommerce.emoji.entitlement.domain.entity.EmojiEntitlement;
import com.memecommerce.emoji.entitlement.domain.factory.EmojiEntitlementFactory;
import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.snapshot.EmojiEntitlementSnapshot;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateEmojiEntitlementCommand;
import com.memecommerce.emoji.entitlement.export.usecase.command.RefundEmojiEntitlementCommand;
import com.memecommerce.emoji.entitlement.infra.repository.EmojiEntitlementCommandDdbAdapterV1;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiEntitlementCommandOutboundPortImplV1
    implements EmojiEntitlementCommandOutboundPortV1 {

  private final Clock clock;
  private final EmojiEntitlementCommandDdbAdapterV1 adapter;

  @Override
  public EmojiEntitlementSnapshot create(CreateEmojiEntitlementCommand command){
    Instant now = Instant.now(clock);
    EmojiEntitlement entitlement = EmojiEntitlementFactory.of(
        command.getOrderId(),
        command.getEmojiPackId(),
        command.getPaymentId(),
        command.getUserSub(),
        command.getPurchaseIdempotencyKey(),
        now);

    adapter.save(entitlement, now);

    return EmojiEntitlementSnapshot.of(
        entitlement.getId(),
        entitlement.getUserSub(),
        entitlement.getEmojiPackId(),
        entitlement.getOrderId(),
        entitlement.getPaymentId(),
        entitlement.getStatus().getCode(),
        toIsoInstantString(entitlement.getPurchasedAt()),
        toIsoInstantString(entitlement.getRefundRequestedAt()),
        toIsoInstantString(entitlement.getRefundedAt()),
        entitlement.getEmojiPackRefundReason() == null
            ? null
            : entitlement.getEmojiPackRefundReason().getCode(),
        entitlement.getIdempotencyKey(),
        null);
  }

  @Override
  public EmojiEntitlementSnapshot markRefunding(RefundEmojiEntitlementCommand command) {
    EmojiEntitlement entitlement =
        adapter.markRefunding(
            command.getOrderId(),
            command.getUserSub(),
            command.getRefundReason(),
            Instant.now(clock));
    return toSnapshot(entitlement);
  }

  @Override
  public EmojiEntitlementSnapshot markRefunded(RefundEmojiEntitlementCommand command) {
    EmojiEntitlement entitlement =
        adapter.markRefunded(
            command.getOrderId(),
            command.getUserSub(),
            command.getRefundReason(),
            Instant.now(clock));
    return toSnapshot(entitlement);
  }

  private static EmojiEntitlementSnapshot toSnapshot(EmojiEntitlement entitlement) {
    return EmojiEntitlementSnapshot.of(
        entitlement.getId(),
        entitlement.getUserSub(),
        entitlement.getEmojiPackId(),
        entitlement.getOrderId(),
        entitlement.getPaymentId(),
        entitlement.getStatus().getCode(),
        toIsoInstantString(entitlement.getPurchasedAt()),
        toIsoInstantString(entitlement.getRefundRequestedAt()),
        toIsoInstantString(entitlement.getRefundedAt()),
        entitlement.getEmojiPackRefundReason() == null
            ? null
            : entitlement.getEmojiPackRefundReason().getCode(),
        entitlement.getIdempotencyKey(),
        null);
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : instant.toString();
  }
}
