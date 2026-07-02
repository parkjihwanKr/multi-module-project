package com.memecommerce.memeemoji.entitlement.export;

import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.command.RefundMemeEmojiEntitlementCommand;

public interface MemeEmojiEntitlementCommandOutboundPortV1 {
  MemeEmojiEntitlementSnapshot markRefunding(RefundMemeEmojiEntitlementCommand command);
  MemeEmojiEntitlementSnapshot markRefunded(RefundMemeEmojiEntitlementCommand command);
}
