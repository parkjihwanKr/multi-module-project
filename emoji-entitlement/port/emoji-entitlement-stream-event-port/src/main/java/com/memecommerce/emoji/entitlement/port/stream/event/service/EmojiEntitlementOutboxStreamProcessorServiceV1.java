package com.memecommerce.emoji.entitlement.port.stream.event.service;

import com.memecommerce.emoji.entitlement.port.stream.event.service.usecase.message.EmojiEntitlementOutboxStreamMessage;
import java.util.List;

public interface EmojiEntitlementOutboxStreamProcessorServiceV1 {
  void publishToQueue(List<EmojiEntitlementOutboxStreamMessage> messages);
}
