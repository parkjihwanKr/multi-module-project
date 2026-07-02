package com.memecommerce.memeemoji.entitlement.infra.export;

import com.memecommerce.memeemoji.entitlement.domain.entity.MemeEmojiEntitlement;
import com.memecommerce.memeemoji.entitlement.export.MemeEmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.memeemoji.entitlement.infra.repsitory.MemeEmojiEntitlementCommandDdbAdapterV1;
import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.command.RefundMemeEmojiEntitlementCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MemeEmojiEntitlementCommandCommandOutboundPortImplV1
    implements MemeEmojiEntitlementCommandOutboundPortV1 {

  private final Clock clock;
  private final MemeEmojiEntitlementCommandDdbAdapterV1 adapter;

  @Override
  public MemeEmojiEntitlementSnapshot markRefunding(RefundMemeEmojiEntitlementCommand command) {
    MemeEmojiEntitlement entitlement =
        adapter.markRefunding(
            command.getOrderId(),
            command.getUserSub(),
            command.getRefundReason(),
            command.getRefundIdempotencyKey(),
            Instant.now(clock));
    return toSnapshot(entitlement);
  }

  @Override
  public MemeEmojiEntitlementSnapshot markRefunded(RefundMemeEmojiEntitlementCommand command) {
    MemeEmojiEntitlement entitlement =
        adapter.markRefunded(
            command.getOrderId(),
            command.getUserSub(),
            command.getRefundReason(),
            command.getRefundIdempotencyKey(),
            Instant.now(clock));
    return toSnapshot(entitlement);
  }

  private static MemeEmojiEntitlementSnapshot toSnapshot(MemeEmojiEntitlement entitlement) {
    return MemeEmojiEntitlementSnapshot.of(
        entitlement.getId(),
        entitlement.getUserSub(),
        entitlement.getMemeEmojiPackId(),
        entitlement.getOrderId(),
        entitlement.getPaymentId(),
        entitlement.getStatus().getCode(),
        toIsoInstantString(entitlement.getPurchasedAt()),
        toIsoInstantString(entitlement.getRefundRequestedAt()),
        toIsoInstantString(entitlement.getRefundedAt()),
        entitlement.getMemeEmojiPackRefundReason() == null
            ? null
            : entitlement.getMemeEmojiPackRefundReason().getCode(),
        entitlement.getPurchaseIdempotencyKey(),
        entitlement.getRefundIdempotencyKey());
  }

  private static String toIsoInstantString(Instant instant) {
    return instant == null ? null : instant.toString();
  }
}
