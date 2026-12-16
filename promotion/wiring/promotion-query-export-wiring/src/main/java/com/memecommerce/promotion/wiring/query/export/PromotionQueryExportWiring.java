package com.memecommerce.promotion.wiring.query.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.infra.query.repository.PromotionQueryDdbAdapterV1;
import com.memecommerce.promotion.infra.query.service.PromotionPlacementOutboundPortImplV1;
import com.memecommerce.promotion.infra.query.service.PromotionQueryServiceImplV1;
import com.memecommerce.promotion.port.export.service.PromotionPlacementOutboundPortV1;
import com.memecommerce.promotion.infra.query.validator.PromotionQueryValidator;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionQueryExportWiring {
  private PromotionQueryExportWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE")).orElse("memeowhub-promotions");
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PromotionQueryExportWiring.class);
  private static final LazyWiring<PromotionQueryServiceV1> cachedQueryService =
      new LazyWiring<>(PromotionQueryExportWiring.class);
  private static final LazyWiring<PromotionQueryDdbAdapterV1> cachedQueryRepository =
      new LazyWiring<>(PromotionQueryExportWiring.class);
  private static final LazyWiring<PromotionQueryValidator> cachedValidator =
      new LazyWiring<>(PromotionQueryExportWiring.class);

  public static PromotionQueryServiceV1 queryService() {
    return cachedQueryService.get(() -> new PromotionQueryServiceImplV1(queryRepository()));
  }

  public static PromotionQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    return new PromotionQueryServiceImplV1(
        new PromotionQueryDdbAdapterV1(dynamoDbClient, PROMOTION_TABLE, validator()));
  }

  public static PromotionPlacementOutboundPortV1 placementPort() {
    return PlacementHolder.INSTANCE;
  }

  private static final class PlacementHolder {
    private static final PromotionPlacementOutboundPortV1 INSTANCE =
        new PromotionPlacementOutboundPortImplV1(queryService());
  }

  private static PromotionQueryDdbAdapterV1 queryRepository() {
    return cachedQueryRepository.get(
        () -> new PromotionQueryDdbAdapterV1(ddbClient(), PROMOTION_TABLE, validator()));
  }

  private static PromotionQueryValidator validator() {
    return cachedValidator.get(() -> new PromotionQueryValidator());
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
