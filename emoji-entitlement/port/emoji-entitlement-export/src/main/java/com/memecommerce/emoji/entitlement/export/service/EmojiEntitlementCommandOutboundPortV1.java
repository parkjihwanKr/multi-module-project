package com.memecommerce.emoji.entitlement.export.service;

import com.memecommerce.emoji.entitlement.export.usecase.command.CreateEmojiEntitlementOutboxCommand;
import com.memecommerce.emoji.entitlement.export.usecase.command.CreateRefundingEmojiEntitlementOutboxCommand;

public interface EmojiEntitlementCommandOutboundPortV1 {
  void createOutbox(CreateEmojiEntitlementOutboxCommand command);
  void createRefundingOutbox(CreateRefundingEmojiEntitlementOutboxCommand command);
}
