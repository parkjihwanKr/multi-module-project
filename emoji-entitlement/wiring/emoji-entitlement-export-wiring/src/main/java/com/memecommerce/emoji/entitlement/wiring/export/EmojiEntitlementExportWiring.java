package com.memecommerce.emoji.entitlement.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementQueryOutboundPortV1;
import com.memecommerce.emoji.entitlement.infra.ddb.factory.EmojiEntitlementOutboxFactory;
import com.memecommerce.emoji.entitlement.infra.event.export.repository.EmojiEntitlementOutboxAdapterV1;
import com.memecommerce.emoji.entitlement.infra.event.export.repository.EmojiEntitlementQueryDdbAdapterV1;
import com.memecommerce.emoji.entitlement.infra.event.export.service.EmojiEntitlementCommandOutboundPortImplV1;
import com.memecommerce.emoji.entitlement.infra.event.export.service.EmojiEntitlementQueryOutboundPortImplV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiEntitlementExportWiring {
  private EmojiEntitlementExportWiring(){}

  private static final String EMOJI_ENTITLEMENT_TABLE =
      Optional.ofNullable(System.getenv("EMOJI_ENTITLEMENT_TABLE"))
          .orElse("memeowhub-emoji-entitlements");
  private static final String OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("EMOJI_ENTITLEMENT_OUTBOX_TABLE"))
          .orElse("memeowhub-emoji-entitlements-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile EmojiEntitlementOutboxFactory cachedFactory;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiEntitlementOutboxAdapterV1 cachedOutboxDdbAdapter;
  private static volatile EmojiEntitlementQueryDdbAdapterV1 cachedQueryDdbAdapter;
  private static volatile EmojiEntitlementCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile EmojiEntitlementQueryOutboundPortV1 cachedQueryOutboundPort;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static EmojiEntitlementOutboxFactory factory() {
    EmojiEntitlementOutboxFactory local = cachedFactory;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedFactory == null) {
        cachedFactory =
            new EmojiEntitlementOutboxFactory();
      }
      return cachedFactory;
    }
  }

  public static EmojiEntitlementCommandOutboundPortV1 commandOutboundPort() {
    EmojiEntitlementCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort =
            new EmojiEntitlementCommandOutboundPortImplV1(
                clock(),
                factory(),
                outboxDdbAdapter(ddbClient()));
      }
      return cachedCommandOutboundPort;
    }
  }

  public static EmojiEntitlementCommandOutboundPortV1 commandOutboundPort(
      DynamoDbClient dynamoDbClient) {
    return new EmojiEntitlementCommandOutboundPortImplV1(
        clock(), factory(), new EmojiEntitlementOutboxAdapterV1(dynamoDbClient, OUTBOX_TABLE));
  }

  public static EmojiEntitlementQueryOutboundPortV1 queryOutboundPort() {
    EmojiEntitlementQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort =
            new EmojiEntitlementQueryOutboundPortImplV1(queryDdbAdapter(ddbClient()));
      }
      return cachedQueryOutboundPort;
    }
  }

  private static EmojiEntitlementOutboxAdapterV1 outboxDdbAdapter(DynamoDbClient dynamoDbClient) {
    EmojiEntitlementOutboxAdapterV1 local = cachedOutboxDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedOutboxDdbAdapter == null) {
        cachedOutboxDdbAdapter =
            new EmojiEntitlementOutboxAdapterV1(dynamoDbClient, OUTBOX_TABLE);
      }
      return cachedOutboxDdbAdapter;
    }
  }

  private static EmojiEntitlementQueryDdbAdapterV1 queryDdbAdapter(DynamoDbClient dynamoDbClient) {
    EmojiEntitlementQueryDdbAdapterV1 local = cachedQueryDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedQueryDdbAdapter == null) {
        cachedQueryDdbAdapter =
            new EmojiEntitlementQueryDdbAdapterV1(dynamoDbClient, EMOJI_ENTITLEMENT_TABLE);
      }
      return cachedQueryDdbAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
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
}
