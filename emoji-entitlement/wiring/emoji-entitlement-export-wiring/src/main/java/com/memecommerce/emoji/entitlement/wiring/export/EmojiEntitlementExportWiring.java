package com.memecommerce.emoji.entitlement.wiring.export;

import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementCommandOutboundPortV1;
import com.memecommerce.emoji.entitlement.export.service.EmojiEntitlementQueryOutboundPortV1;
import com.memecommerce.emoji.entitlement.infra.repository.EmojiEntitlementCommandDdbAdapterV1;
import com.memecommerce.emoji.entitlement.infra.repository.EmojiEntitlementQueryDdbAdapterV1;
import com.memecommerce.emoji.entitlement.infra.service.EmojiEntitlementCommandOutboundPortImplV1;
import com.memecommerce.emoji.entitlement.infra.service.EmojiEntitlementQueryOutboundPortImplV1;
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
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiEntitlementCommandDdbAdapterV1 cachedCommandDdbAdapter;
  private static volatile EmojiEntitlementQueryDdbAdapterV1 cachedQueryDdbAdapter;
  private static volatile EmojiEntitlementCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile EmojiEntitlementQueryOutboundPortV1 cachedQueryOutboundPort;

  private static Clock clock() {
    return UTC_CLOCK;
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
                commandDdbAdapter());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static EmojiEntitlementQueryOutboundPortV1 queryOutboundPort() {
    EmojiEntitlementQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort =
            new EmojiEntitlementQueryOutboundPortImplV1(queryDdbAdapter());
      }
      return cachedQueryOutboundPort;
    }
  }

  private static EmojiEntitlementCommandDdbAdapterV1 commandDdbAdapter() {
    EmojiEntitlementCommandDdbAdapterV1 local = cachedCommandDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedCommandDdbAdapter == null) {
        cachedCommandDdbAdapter =
            new EmojiEntitlementCommandDdbAdapterV1(ddbClient(), EMOJI_ENTITLEMENT_TABLE);
      }
      return cachedCommandDdbAdapter;
    }
  }

  private static EmojiEntitlementQueryDdbAdapterV1 queryDdbAdapter() {
    EmojiEntitlementQueryDdbAdapterV1 local = cachedQueryDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
      if (cachedQueryDdbAdapter == null) {
        cachedQueryDdbAdapter =
            new EmojiEntitlementQueryDdbAdapterV1(ddbClient(), EMOJI_ENTITLEMENT_TABLE);
      }
      return cachedQueryDdbAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementExportWiring.class) {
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
