package com.memecommere.memeemoji.entitlement.port.event.export.service;

import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateMemeEmojiEntitlementOutboxCommand;
import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateRefundingMemeEmojiEntitlementOutboxCommand;

public interface MemeEmojiEntitlementEventOutboundPortV1 {
  void createOutbox(CreateMemeEmojiEntitlementOutboxCommand command);

  void createRefundingOutbox(CreateRefundingMemeEmojiEntitlementOutboxCommand command);
}
