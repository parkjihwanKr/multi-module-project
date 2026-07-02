package com.memecommerce.memeemoji.entitlement.port.stream.event.service;

import com.memecommerce.memeemoji.entitlement.port.stream.event.usecase.message.MemeEmojiEntitlementOutboxStreamMessage;
import java.util.List;

public interface MemeEmojiEntitlementOutboxStreamProcessorServiceV1 {
  void publishToQueue(List<MemeEmojiEntitlementOutboxStreamMessage> messages);
}
