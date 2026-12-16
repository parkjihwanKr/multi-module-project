package com.memecommerce.emoji.item.entitlement.infra.service;

import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementCommandOutboundDdbAdapterV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand;
import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class EmojiItemEntitlementCommandOutboundPortImplV1
    implements EmojiItemEntitlementCommandOutboundPortV1 {
  private final Clock clock;
  private final EmojiItemEntitlementCommandOutboundDdbAdapterV1 adapter;

  @Override
  public void grantPurchasedItem(GrantPurchasedEmojiItemEntitlementCommand command) {
    adapter.grantIfAbsent(command, Instant.now(clock));
  }

  @Override
  public void markRefundingItem(MarkRefundingEmojiItemEntitlementCommand command) {
    adapter.markRefundingIfOwned(command, Instant.now(clock));
  }
}
