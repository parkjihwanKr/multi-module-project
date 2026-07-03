package com.memecommerce.emoji.entitlement.wiring.event;

import com.memecommerce.emoji.entitlement.infra.consumer.event.repository.EmojiEntitlementOutboxConsumeDdbAdapterV1;
import com.memecommerce.emoji.entitlement.infra.consumer.event.service.EmojiEntitlementOutboxConsumeProcessorServiceImplV1;
import com.memecommerce.emoji.entitlement.port.consumer.event.service.EmojiEntitlementOutboxConsumeProcessorServiceV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class EmojiEntitlementConsumerEventWiring {
  private EmojiEntitlementConsumerEventWiring(){}
  private static final String EMOJI_ENTITLEMENT_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("EMOJI_ENTITLEMENT_OUTBOX_TABLE"))
          .orElse("memeowhub-emoji-entitlement-outbox");
  private static final String EMOJI_ENTITLEMENT_TABLE =
      Optional.ofNullable(System.getenv("EMOJI_ENTITLEMENT_TABLE"))
          .orElse("memeowhub-emoji-entitlement");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile EmojiEntitlementOutboxConsumeDdbAdapterV1 cachedDdbAdapter;
  private static volatile EmojiEntitlementOutboxConsumeProcessorServiceV1 cachedOutboxConsumeProcessorService;

  public static EmojiEntitlementOutboxConsumeProcessorServiceV1 consumeProcessorService() {
    EmojiEntitlementOutboxConsumeProcessorServiceV1 local = cachedOutboxConsumeProcessorService;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementConsumerEventWiring.class) {
      if (cachedOutboxConsumeProcessorService == null) {
        cachedOutboxConsumeProcessorService =
            new EmojiEntitlementOutboxConsumeProcessorServiceImplV1(
                UTC_CLOCK,
                ddbAdapter());
      }
      return cachedOutboxConsumeProcessorService;
    }
  }

  private static EmojiEntitlementOutboxConsumeDdbAdapterV1 ddbAdapter() {
    EmojiEntitlementOutboxConsumeDdbAdapterV1 local = cachedDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementConsumerEventWiring.class) {
      if (cachedDdbAdapter == null) {
        cachedDdbAdapter =
            new EmojiEntitlementOutboxConsumeDdbAdapterV1(
                ddbClient(),
                EMOJI_ENTITLEMENT_TABLE,
                EMOJI_ENTITLEMENT_OUTBOX_TABLE);
      }
      return cachedDdbAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (EmojiEntitlementConsumerEventWiring.class) {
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

    synchronized (EmojiEntitlementConsumerEventWiring.class) {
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
