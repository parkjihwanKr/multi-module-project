package com.memecommerce.emoji.entitlement.export.service;

import com.memecommerce.emoji.entitlement.export.snapshot.EmojiEntitlementSnapshot;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateEmojiEntitlementCommand;
import com.memecommerce.emoji.entitlement.export.usecase.command.RefundEmojiEntitlementCommand;

public interface EmojiEntitlementCommandOutboundPortV1 {
   EmojiEntitlementSnapshot create(CreateEmojiEntitlementCommand command);
   EmojiEntitlementSnapshot markRefunding(RefundEmojiEntitlementCommand command);
   EmojiEntitlementSnapshot markRefunded(RefundEmojiEntitlementCommand command);
}
