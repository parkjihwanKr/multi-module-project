package com.memecommerce.emoji.item.entitlement.wiring.consumer.event;

import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementCommandOutboundDdbAdapterV1;
import com.memecommerce.emoji.item.entitlement.infra.service.EmojiItemEntitlementCommandOutboundPortImplV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class EmojiItemEntitlementExportWiring {
  private static final String TABLE = Optional.ofNullable(System.getenv("EMOJI_ITEM_ENTITLEMENT_TABLE"))
      .orElse("memeowhub-emoji-item-entitlements-dev");
  private static volatile EmojiItemEntitlementCommandOutboundPortV1 cachedOutboundPort;

  private EmojiItemEntitlementExportWiring() {}

  public static EmojiItemEntitlementCommandOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    EmojiItemEntitlementCommandOutboundPortV1 local = cachedOutboundPort;
    if (local != null) return local;
    synchronized (EmojiItemEntitlementExportWiring.class) {
      if (cachedOutboundPort == null) {
        cachedOutboundPort = new EmojiItemEntitlementCommandOutboundPortImplV1(
            Clock.systemUTC(), new EmojiItemEntitlementCommandOutboundDdbAdapterV1(dynamoDbClient, TABLE));
      }
      return cachedOutboundPort;
    }
  }
}
