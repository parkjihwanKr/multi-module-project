package com.memecommerce.emoji.entitlment.wiring.event.export;

import com.memecommerce.emoji.entitlement.infra.event.export.service.EmojiEntitlementEventOutboundPortImplV1;
import com.memecommerce.emoji.entitlement.infra.ddb.factory.EmojiEntitlementOutboxFactory;
import com.memecommerce.emoji.entitlement.infra.event.export.repository.EmojiEntitlementOutboxAdapterV1;
import com.memecommerce.emoji.entitlement.port.event.export.service.EmojiEntitlementEventOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiEntitlementEventExportWiring {
  private EmojiEntitlementEventExportWiring(){}
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String EMOJI_ENTITLEMENT_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("EMOJI_ENTITLEMENT_OUTBOX_TABLE"))
          .orElse("memeowhub-emoji-entitlement-outbox");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiEntitlementEventOutboundPortV1 cachedEventOutboundPort;
  private static volatile EmojiEntitlementOutboxAdapterV1 cachedOutboxAdapter;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementEventExportWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION"))
                    .orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementEventExportWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
  
  public static EmojiEntitlementEventOutboundPortV1 eventOutboundPort() {
    EmojiEntitlementEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;
    synchronized (EmojiEntitlementEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new EmojiEntitlementEventOutboundPortImplV1(
                clock(), new EmojiEntitlementOutboxFactory(), outboxAdapter());
      }
      return cachedEventOutboundPort;
    }
  }

  private static EmojiEntitlementOutboxAdapterV1 outboxAdapter() {
    EmojiEntitlementOutboxAdapterV1 local = cachedOutboxAdapter;
    if (local != null) return local;
    synchronized (EmojiEntitlementEventExportWiring.class) {
      if (cachedOutboxAdapter == null) {
        cachedOutboxAdapter =
            new EmojiEntitlementOutboxAdapterV1(ddbClient(), EMOJI_ENTITLEMENT_OUTBOX_TABLE);
      }
      return cachedOutboxAdapter;
    }
  }
}
