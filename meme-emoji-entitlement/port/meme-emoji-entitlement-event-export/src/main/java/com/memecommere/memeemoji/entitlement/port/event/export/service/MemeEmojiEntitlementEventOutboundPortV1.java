package com.memecommere.memeemoji.entitlement.port.event.export.service;

import com.memecommere.memeemoji.entitlement.port.event.export.usecase.command.CreateMemeEmojiEntitlementOutboxCommand;

public interface MemeEmojiEntitlementEventOutboundPortV1 {
  void createOutbox(CreateMemeEmojiEntitlementOutboxCommand command);
}
