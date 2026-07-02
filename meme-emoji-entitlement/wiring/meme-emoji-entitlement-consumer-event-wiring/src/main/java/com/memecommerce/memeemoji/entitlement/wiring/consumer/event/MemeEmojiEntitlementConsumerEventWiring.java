package com.memecommerce.memeemoji.entitlement.wiring.consumer.event;

import com.memecommerce.memeemoji.entitlement.port.consumer.event.service.MemeEmojiEntitlementOutboxConsumeProcessorServiceV1;

public class MemeEmojiEntitlementConsumerEventWiring {
  private MemeEmojiEntitlementConsumerEventWiring(){}
  private static volatile MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 cachedConsumeProcessorService;
  public static MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 consumeProcessorService(){
    return null;
  }
}
