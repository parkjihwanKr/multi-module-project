package com.memecommerce.emoji.entitlement.port.event.export.service;

import com.memecommerce.emoji.entitlement.port.event.export.service.usecase.command.CreateEmojiEntitlementOutboxCommand;

public interface EmojiEntitlementEventOutboundPortV1 {
  void createOutbox(CreateEmojiEntitlementOutboxCommand command);
}
