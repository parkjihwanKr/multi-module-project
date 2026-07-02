package com.memecommerce.memeemoji.entitlement.wiring.event.export;

import com.memecommerce.memeemoji.enetitlement.infra.ddb.factory.MemeEmojiEntitlementOutboxFactory;
import com.memecommerce.memeemoji.enetitlement.infra.event.export.repository.MemeEmojiEntitlementOutboxAdapterV1;
import com.memecommerce.memeemoji.enetitlement.infra.event.export.service.MemeEmojiEntitlementEventOutboundPortImplV1;
import com.memecommere.memeemoji.entitlement.port.event.export.service.MemeEmojiEntitlementEventOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiEntitlementEventExportWiring {
  private MemeEmojiEntitlementEventExportWiring(){}
  private static final String MEME_EMOJI_ENTITLEMENT_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJI_ENTITLEMENT_OUTBOX_TABLE"))
          .orElse("memeowhub-meme-emoji-entitlement-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile MemeEmojiEntitlementOutboxFactory cachedFactory;
  private static volatile MemeEmojiEntitlementEventOutboundPortV1 cachedEventOutboundPort;
  private static volatile MemeEmojiEntitlementOutboxAdapterV1 cachedAdapter;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementEventExportWiring.class) {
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

    synchronized (MemeEmojiEntitlementEventExportWiring.class) {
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

  private static MemeEmojiEntitlementOutboxFactory factory() {
    MemeEmojiEntitlementOutboxFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (MemeEmojiEntitlementEventExportWiring.class) {
      if (cachedFactory == null) {
        cachedFactory = new MemeEmojiEntitlementOutboxFactory();
      }
      return cachedFactory;
    }
  }

  public static MemeEmojiEntitlementEventOutboundPortV1 eventOutboundPort() {
    MemeEmojiEntitlementEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;

    synchronized (MemeEmojiEntitlementEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort = new MemeEmojiEntitlementEventOutboundPortImplV1(
            clock(), factory(), adapter()
        );
      }
      return cachedEventOutboundPort;
    }
  }

  private static MemeEmojiEntitlementOutboxAdapterV1 adapter() {
    MemeEmojiEntitlementOutboxAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (MemeEmojiEntitlementEventExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new MemeEmojiEntitlementOutboxAdapterV1(
            ddbClient(), MEME_EMOJI_ENTITLEMENT_OUTBOX_TABLE);
      }
      return cachedAdapter;
    }
  }
}
