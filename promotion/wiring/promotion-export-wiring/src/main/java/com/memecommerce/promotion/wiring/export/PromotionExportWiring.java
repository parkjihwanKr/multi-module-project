package com.memecommerce.promotion.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.export.repository.PromotionOutboundDdbAdapterV1;
import com.memecommerce.promotion.infra.export.repository.PromotionOutboxOutboundDdbAdapterV1;
import com.memecommerce.promotion.infra.export.service.PromotionCommandOutboundPortImplV1;
import com.memecommerce.promotion.infra.export.service.PromotionOutboxOutboundPortImplV1;
import com.memecommerce.promotion.infra.export.service.PromotionQueryOutboundPortImplV1;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.infra.register.validator.RegisterPromotionValidator;
import com.memecommerce.promotion.infra.repository.PromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.infra.validator.PromotionValidator;
import com.memecommerce.promotion.port.export.service.PromotionCommandOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionOutboxOutboundPortV1;
import com.memecommerce.promotion.port.export.service.PromotionQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionExportWiring {
  private PromotionExportWiring() {}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE")).orElse("memeowhub-promotions");
  private static final String PROMOTION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_OUTBOX_TABLE"))
          .orElse("memeowhub-promotions-outbox");
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PromotionExportWiring.class);
  private static final LazyWiring<PromotionCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(PromotionExportWiring.class);
  private static final LazyWiring<PromotionOutboundDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(PromotionExportWiring.class);
  private static final LazyWiring<PromotionOutboxOutboundPortV1> cachedOutboxOutboundPort =
      new LazyWiring<>(PromotionExportWiring.class);
  private static final LazyWiring<PromotionOutboxOutboundDdbAdapterV1> cachedOutboxAdapter =
      new LazyWiring<>(PromotionExportWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static PromotionQueryOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new PromotionQueryOutboundPortImplV1(adapter(dynamoDbClient));
  }

  public static PromotionCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return cachedCommandOutboundPort.get(
        () ->
            new PromotionCommandOutboundPortImplV1(
                adapter(dynamoDbClient),
                clock(),
                new PromotionFactory(),
                new RegisterPromotionTxnDdbAdapterV1(
                    dynamoDbClient, PROMOTION_TABLE, new RegisterPromotionValidator()),
                new PromotionTxnDdbAdapterV1(
                    PROMOTION_TABLE, dynamoDbClient, new PromotionValidator())));
  }

  public static PromotionOutboxOutboundPortV1 outboxOutboundPort() {
    return cachedOutboxOutboundPort.get(
        () -> new PromotionOutboxOutboundPortImplV1(clock(), outboxAdapter(ddbClient())));
  }

  public static PromotionOutboxOutboundPortV1 outboxOutboundPort(DynamoDbClient dynamoDbClient) {
    return new PromotionOutboxOutboundPortImplV1(clock(), outboxAdapter(dynamoDbClient));
  }

  private static PromotionOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () -> new PromotionOutboundDdbAdapterV1(dynamoDbClient, PROMOTION_TABLE));
  }

  private static PromotionOutboxOutboundDdbAdapterV1 outboxAdapter(DynamoDbClient dynamoDbClient) {
    return cachedOutboxAdapter.get(
        () ->
            new PromotionOutboxOutboundDdbAdapterV1(
                dynamoDbClient, PROMOTION_TABLE, PROMOTION_OUTBOX_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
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
