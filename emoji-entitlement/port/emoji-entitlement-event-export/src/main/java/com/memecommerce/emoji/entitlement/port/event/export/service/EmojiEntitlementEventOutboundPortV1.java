package com.memecommerce.emoji.entitlement.port.event.export.service;

import com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command.CreateEmojiEntitlementOutboxCommand;
import com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command.CreateRefundingEmojiEntitlementOutboxCommand;

public interface EmojiEntitlementEventOutboundPortV1 {
  void createOutbox(CreateEmojiEntitlementOutboxCommand command);
  void createRefundingOutbox(CreateRefundingEmojiEntitlementOutboxCommand command);
}
