package com.memecommerce.emoji.item.entitlement.wiring.consumer.event;

import com.memecommerce.emoji.item.entitlement.infra.consumer.event.repository.EmojiItemEntitlementAtomicDdbAdapterV1;
import com.memecommerce.emoji.item.entitlement.infra.consumer.event.service.EmojiItemEntitlementConsumeProcessorServiceImplV1;
import com.memecommerce.emoji.item.entitlement.port.consumer.event.EmojiItemEntitlementConsumeProcessorServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class EmojiItemEntitlementConsumerEventWiring {
  private static final String TABLE = Optional.ofNullable(System.getenv("EMOJI_ITEM_ENTITLEMENT_TABLE"))
      .orElse("memeowhub-emoji-item-entitlements-dev");
  private static volatile EmojiItemEntitlementConsumeProcessorServiceV1 cachedService;

  private EmojiItemEntitlementConsumerEventWiring() {}

  public static EmojiItemEntitlementConsumeProcessorServiceV1 consumeProcessorService() {
    EmojiItemEntitlementConsumeProcessorServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (EmojiItemEntitlementConsumerEventWiring.class) {
      if (cachedService == null) {
        cachedService = new EmojiItemEntitlementConsumeProcessorServiceImplV1(
            Clock.systemUTC(), new EmojiItemEntitlementAtomicDdbAdapterV1(ddbClient(), TABLE));
      }
      return cachedService;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
