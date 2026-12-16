package com.memecommerce.emoji.item.entitlement.port;

import com.memecommerce.emoji.item.entitlement.port.usecase.command.GrantPurchasedEmojiItemEntitlementCommand;
import com.memecommerce.emoji.item.entitlement.port.usecase.command.MarkRefundingEmojiItemEntitlementCommand;

public interface EmojiItemEntitlementCommandOutboundPortV1 {
  void grantPurchasedItem(GrantPurchasedEmojiItemEntitlementCommand command);
  void markRefundingItem(MarkRefundingEmojiItemEntitlementCommand command);
}
