package com.memecommerce.memeemoji.entitlement.service;

import com.memecommerce.memeemoji.entitlement.snapshot.MemeEmojiEntitlementSnapshot;
import com.memecommerce.memeemoji.entitlement.usecase.command.RefundMemeEmojiEntitlementCommand;

public interface MemeEmojiEntitlementCommandServiceV1 {
  MemeEmojiEntitlementSnapshot markRefunding(RefundMemeEmojiEntitlementCommand command);
  MemeEmojiEntitlementSnapshot markRefunded(RefundMemeEmojiEntitlementCommand command);
}
