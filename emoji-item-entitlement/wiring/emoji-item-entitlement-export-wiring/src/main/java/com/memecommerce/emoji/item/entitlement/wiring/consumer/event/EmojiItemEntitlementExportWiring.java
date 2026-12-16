package com.memecommerce.emoji.item.entitlement.wiring.consumer.event;

import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementCommandOutboundDdbAdapterV1;
import com.memecommerce.emoji.item.entitlement.infra.service.EmojiItemEntitlementCommandOutboundPortImplV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.item.entitlement.infra.repository.EmojiItemEntitlementQueryOutboundDdbAdapterV1;
import com.memecommerce.emoji.item.entitlement.port.EmojiItemEntitlementQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class EmojiItemEntitlementExportWiring {
  private static final String TABLE = Optional.ofNullable(System.getenv("EMOJI_ITEM_ENTITLEMENT_TABLE"))
      .orElse("memeowhub-emoji-item-entitlements-dev");
  private static final LazyWiring<EmojiItemEntitlementCommandOutboundPortV1> cachedOutboundPort =
      new LazyWiring<>(EmojiItemEntitlementExportWiring.class);

  private EmojiItemEntitlementExportWiring() {}

  public static EmojiItemEntitlementQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new EmojiItemEntitlementQueryOutboundDdbAdapterV1(dynamoDbClient, TABLE);
  }

  public static EmojiItemEntitlementCommandOutboundPortV1 outboundPort(
      DynamoDbClient dynamoDbClient) {
    return cachedOutboundPort.get(
        () ->
            new EmojiItemEntitlementCommandOutboundPortImplV1(
                Clock.systemUTC(),
                new EmojiItemEntitlementCommandOutboundDdbAdapterV1(dynamoDbClient, TABLE)));
  }
}
