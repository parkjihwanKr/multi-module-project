package com.memecommerce.promotion.wiring.query.export;

import com.memecommerce.promotion.infra.query.repsitory.PromotionQueryRepositoryImplV1;
import com.memecommerce.promotion.infra.query.service.PromotionQueryServiceImplV1;
import com.memecommerce.promotion.infra.query.validator.PromotionQueryValidator;
import com.memecommerce.promotion.port.query.service.PromotionQueryServiceV1;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionQueryExportWiring {
  private PromotionQueryExportWiring(){}
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile PromotionQueryServiceV1 cachedQueryService;
  private static volatile PromotionQueryRepositoryImplV1 cachedQueryRepository;
  private static volatile PromotionQueryValidator cachedValidator;
  public static PromotionQueryServiceV1 queryService(){
    PromotionQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (PromotionQueryExportWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new PromotionQueryServiceImplV1(queryRepository());
      }
      return cachedQueryService;
    }
  }

  public static PromotionQueryServiceV1 queryService(DynamoDbClient dynamoDbClient) {
    return new PromotionQueryServiceImplV1(
        new PromotionQueryRepositoryImplV1(
            dynamoDbClient,
            PROMOTION_TABLE,
            validator()));
  }

  private static PromotionQueryRepositoryImplV1 queryRepository() {
    PromotionQueryRepositoryImplV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (PromotionQueryExportWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new PromotionQueryRepositoryImplV1(
            ddbClient(), PROMOTION_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  private static PromotionQueryValidator validator() {
    PromotionQueryValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PromotionQueryExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PromotionQueryValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (PromotionQueryExportWiring.class) {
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

  // 경량 Lambda 사용을 위해 사용, 공식 AWS 문서 참조
  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (PromotionQueryExportWiring.class) {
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
        .retryStrategy(
            StandardRetryStrategy.builder()
                .maxAttempts(2)
                .build())
        .build();
  }
}
