package com.memecommerce.memeemoji.entitlement.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.factory.MemeEmojiEntitlementOutboxFactory;
import com.memecommerce.memeemoji.enetitlement.infra.export.repository.MemeEmojiEntitlementOutboxAdapterV1;
import com.memecommerce.memeemoji.enetitlement.infra.export.service.MemeEmojiEntitlementOutboundPortImplV1;
import com.memecommere.memeemoji.entitlement.port.event.export.service.MemeEmojiEntitlementOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiEntitlementExportWiring {
  private MemeEmojiEntitlementExportWiring(){}
  private static final String OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJI_ENTITLEMENT_OUTBOX_TABLE"))
          .orElse("memeowhub-meme-emoji-entitlements-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile MemeEmojiEntitlementOutboxAdapterV1 cachedCommandDdbAdapter;
  private static volatile MemeEmojiEntitlementOutboundPortV1 cachedOutboundPort;
  private static volatile MemeEmojiEntitlementOutboxFactory cachedFactory;
  private static MemeEmojiEntitlementOutboxFactory factory() {
    MemeEmojiEntitlementOutboxFactory local = cachedFactory;
    if (local != null) return local;
    synchronized (MemeEmojiEntitlementExportWiring.class) {
      if (cachedFactory == null) cachedFactory = new MemeEmojiEntitlementOutboxFactory();
      return cachedFactory;
    }
  }
  
  public static MemeEmojiEntitlementOutboundPortV1 outboundPort() {
    MemeEmojiEntitlementOutboundPortV1 local = cachedOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementExportWiring.class) {
      if (cachedOutboundPort == null) {
        cachedOutboundPort =
            new MemeEmojiEntitlementOutboundPortImplV1(
                UTC_CLOCK,
                factory(),
                commandDdbAdapter(ddbClient()));
      }
      return cachedOutboundPort;
    }
  }

  public static MemeEmojiEntitlementOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new MemeEmojiEntitlementOutboundPortImplV1(
                UTC_CLOCK,
                factory(),
                commandDdbAdapter(dynamoDbClient));
  }

  private static MemeEmojiEntitlementOutboxAdapterV1 commandDdbAdapter(DynamoDbClient dynamoDbClient) {
    MemeEmojiEntitlementOutboxAdapterV1 local = cachedCommandDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementExportWiring.class) {
      if (cachedCommandDdbAdapter == null) {
        cachedCommandDdbAdapter =
            new MemeEmojiEntitlementOutboxAdapterV1(
                dynamoDbClient,
                OUTBOX_TABLE);
      }
      return cachedCommandDdbAdapter;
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

    synchronized (MemeEmojiEntitlementExportWiring.class) {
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
