package com.memecommerce.promotion.wiring.consumer.event;

import com.memecommerce.promotion.infra.consumer.event.adapter.PromotionConsumerEventDdbAdapterV1;
import com.memecommerce.promotion.infra.consumer.event.service.PromotionConsumerEventServiceImplV1;
import com.memecommerce.promotion.port.consumer.event.service.PromotionConsumerEventServiceV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionConsumerEventWiring {
  private PromotionConsumerEventWiring(){}
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static final String PROMOTION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_OUTBOX_TABLE"))
          .orElse("memeowhub-promotions-outbox");
  private static volatile PromotionConsumerEventServiceV1 cachedConsumerEventService;
  private static volatile PromotionConsumerEventDdbAdapterV1 cachedAdapter;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PromotionConsumerEventServiceV1 consumerEventService() {
    PromotionConsumerEventServiceV1 local = cachedConsumerEventService;
    if (local != null) return local;

    synchronized (PromotionConsumerEventWiring.class) {
      if (cachedConsumerEventService == null) {
        cachedConsumerEventService = new PromotionConsumerEventServiceImplV1(clock(), adapter());
      }
      return cachedConsumerEventService;
    }
  }

  public static PromotionConsumerEventDdbAdapterV1 adapter(){
    PromotionConsumerEventDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (PromotionConsumerEventWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter =
            new PromotionConsumerEventDdbAdapterV1(
                ddbClient(), PROMOTION_TABLE, PROMOTION_OUTBOX_TABLE);
      }
      return cachedAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (PromotionConsumerEventWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(
                    Region.of(
                        Optional.ofNullable(System.getenv("AWS_REGION"))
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
    if (local != null) return local;

    synchronized (PromotionConsumerEventWiring.class) {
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
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }

}
