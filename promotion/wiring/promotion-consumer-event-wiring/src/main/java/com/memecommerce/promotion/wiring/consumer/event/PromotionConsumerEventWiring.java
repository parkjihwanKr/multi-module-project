package com.memecommerce.promotion.wiring.consumer.event;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.infra.consumer.event.adapter.PromotionConsumerEventDdbAdapterV1;
import com.memecommerce.promotion.infra.consumer.event.service.PromotionConsumerEventServiceImplV1;
import com.memecommerce.promotion.port.consumer.event.service.PromotionConsumerEventServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionConsumerEventWiring {
  private PromotionConsumerEventWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE")).orElse("memeowhub-promotions");
  private static final String PROMOTION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_OUTBOX_TABLE"))
          .orElse("memeowhub-promotions-outbox");
  private static final LazyWiring<PromotionConsumerEventServiceV1> cachedConsumerEventService =
      new LazyWiring<>(PromotionConsumerEventWiring.class);
  private static final LazyWiring<PromotionConsumerEventDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(PromotionConsumerEventWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PromotionConsumerEventWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PromotionConsumerEventServiceV1 consumerEventService() {
    return cachedConsumerEventService.get(
        () -> new PromotionConsumerEventServiceImplV1(clock(), adapter()));
  }

  public static PromotionConsumerEventDdbAdapterV1 adapter() {
    return cachedAdapter.get(
        () ->
            new PromotionConsumerEventDdbAdapterV1(
                ddbClient(), PROMOTION_TABLE, PROMOTION_OUTBOX_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    return cachedDdbHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build());
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryStrategy(StandardRetryStrategy.builder().maxAttempts(2).build())
        .build();
  }
}
