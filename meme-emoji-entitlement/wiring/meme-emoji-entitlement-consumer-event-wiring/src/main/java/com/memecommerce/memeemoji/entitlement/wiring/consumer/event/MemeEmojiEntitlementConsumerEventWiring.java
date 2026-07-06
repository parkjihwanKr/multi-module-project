package com.memecommerce.memeemoji.entitlement.wiring.consumer.event;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository.MemeEmojiEntitlementCommandDdbAdapterV1;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.repository.MemeEmojiEntitlementOutboxConsumeDdbAdapterV1;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.service.MemeEmojiEntitlementCommandOutboundServiceImplV1;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.service.MemeEmojiEntitlementOutboxConsumeProcessorServiceImplV1;
import com.memecommerce.memeemoji.enetitlement.infra.consumer.event.validator.MemeEmojiEntitlementConsumerEventValidator;
import com.memecommerce.memeemoji.entitlement.port.consumer.event.service.MemeEmojiEntitlementOutboxConsumeProcessorServiceV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class MemeEmojiEntitlementConsumerEventWiring {
  private MemeEmojiEntitlementConsumerEventWiring(){}
  private static final String MEME_EMOJI_ENTITLEMENT_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJI_ENTITLEMENT_TABLE"))
          .orElse("memeowhub-meme-emoji-entitlements");
  private static final String OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("MEME_EMOJI_ENTITLEMENT_OUTBOX_TABLE"))
          .orElse("memeowhub-meme-emoji-entitlements-outbox");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 cachedConsumeProcessorService;
  private static volatile MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 cachedOutboxDdbAdapter;
  private static volatile MemeEmojiEntitlementCommandDdbAdapterV1 cachedDdbAdapter;
  private static volatile MemeEmojiEntitlementConsumerEventValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 consumeProcessorService(){
    MemeEmojiEntitlementOutboxConsumeProcessorServiceV1 local = cachedConsumeProcessorService;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementConsumerEventWiring.class) {
      if (cachedConsumeProcessorService == null) {
        cachedConsumeProcessorService =
            new MemeEmojiEntitlementOutboxConsumeProcessorServiceImplV1(
                clock(),
                outboxAdapter(ddbClient()),
                new MemeEmojiEntitlementCommandOutboundServiceImplV1(
                    clock(), commandAdapter(ddbClient())));
      }
      return cachedConsumeProcessorService;
    }
  }

  private static MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 outboxAdapter(DynamoDbClient dynamoDbClient){
    MemeEmojiEntitlementOutboxConsumeDdbAdapterV1 local = cachedOutboxDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementConsumerEventWiring.class) {
      if (cachedOutboxDdbAdapter == null) {
        cachedOutboxDdbAdapter =
            new MemeEmojiEntitlementOutboxConsumeDdbAdapterV1(
                dynamoDbClient, OUTBOX_TABLE);
      }
      return cachedOutboxDdbAdapter;
    }
  }

  private static MemeEmojiEntitlementCommandDdbAdapterV1 commandAdapter(DynamoDbClient dynamoDbClient) {
    MemeEmojiEntitlementCommandDdbAdapterV1 local = cachedDdbAdapter;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementConsumerEventWiring.class) {
      if (cachedDdbAdapter == null) {
        cachedDdbAdapter =
            new MemeEmojiEntitlementCommandDdbAdapterV1(
                dynamoDbClient, MEME_EMOJI_ENTITLEMENT_TABLE, validator());
      }
      return cachedDdbAdapter;
    }
  }

  private static MemeEmojiEntitlementConsumerEventValidator validator(){
    MemeEmojiEntitlementConsumerEventValidator local = cachedValidator;
    if (local != null) {
      return local;
    }

    synchronized (MemeEmojiEntitlementConsumerEventWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new MemeEmojiEntitlementConsumerEventValidator();
      }
      return cachedValidator;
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

    synchronized (MemeEmojiEntitlementConsumerEventWiring.class) {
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
