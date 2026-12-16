package com.memecommerce.promotion.wiring.performance;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.app.performance.GetDailyPerformancePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.performance.ProcessDailyPromotionPerformanceApplicationServiceImplV1;
import com.memecommerce.promotion.contract.app.GetDailyPerformancePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessDailyPromotionPerformanceApplicationServiceV1;
import com.memecommerce.promotion.domain.factory.DailyPromotionPerformanceFactory;
import com.memecommerce.promotion.infra.performance.repository.DailyPromotionPerformanceCommandDdbAdapterV1;
import com.memecommerce.promotion.infra.performance.repository.DailyPromotionPerformanceQueryDdbAdapterV1;
import com.memecommerce.promotion.infra.performance.service.DailyPromotionPerformanceCommandServiceImplV1;
import com.memecommerce.promotion.infra.performance.service.DailyPromotionPerformanceQueryServiceImplV1;
import com.memecommerce.promotion.infra.performance.validator.DailyPromotionPerformanceValidator;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceCommandServiceV1;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PerformancePromotionWiring {
  private PerformancePromotionWiring() {}

  private static final String DAILY_PROMOTION_PERFORMANCE_TABLE =
      Optional.ofNullable(System.getenv("DAILY_PROMOTION_PERFORMANCE_TABLE"))
          .orElse("memeowhub-daily-promotion-performances");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<DailyPromotionPerformanceFactory> cachedFactory =
      new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<GetDailyPerformancePromotionApplicationServiceV1>
      cachedApplicationService = new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<ProcessDailyPromotionPerformanceApplicationServiceV1>
      cachedProcessApplicationService = new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<DailyPromotionPerformanceQueryServiceV1> cachedQueryService =
      new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<DailyPromotionPerformanceQueryDdbAdapterV1>
      cachedQueryRepository = new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<DailyPromotionPerformanceCommandServiceV1> cachedCommandService =
      new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<DailyPromotionPerformanceCommandDdbAdapterV1>
      cachedCommandRepository = new LazyWiring<>(PerformancePromotionWiring.class);
  private static final LazyWiring<DailyPromotionPerformanceValidator> cachedValidator =
      new LazyWiring<>(PerformancePromotionWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static GetDailyPerformancePromotionApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient ddbClient = ddbClient();
          return new GetDailyPerformancePromotionApplicationServiceImplV1(
              PromotionQueryExportWiring.queryService(ddbClient),
              queryService(ddbClient),
              UserExportWiring.useOutboundPort(ddbClient),
              OrderExportWiring.outboundPort(ddbClient),
              CommerceMetricExportWiring.queryOutboundPort(ddbClient),
              clock());
        });
  }

  public static ProcessDailyPromotionPerformanceApplicationServiceV1 processApplicationService() {
    return cachedProcessApplicationService.get(
        () -> {
          DynamoDbClient ddbClient = ddbClient();
          return new ProcessDailyPromotionPerformanceApplicationServiceImplV1(
              clock(),
              PromotionQueryExportWiring.queryService(ddbClient),
              queryService(ddbClient),
              commandService(ddbClient),
              CommerceMetricExportWiring.queryOutboundPort(ddbClient),
              OrderExportWiring.outboundPort(ddbClient));
        });
  }

  private static DailyPromotionPerformanceQueryServiceV1 queryService(
      DynamoDbClient dynamoDbClient) {
    return cachedQueryService.get(
        () ->
            new DailyPromotionPerformanceQueryServiceImplV1(
                dailyPromotionPerformanceQueryRepository(dynamoDbClient)));
  }

  private static DailyPromotionPerformanceFactory factory() {
    return cachedFactory.get(() -> new DailyPromotionPerformanceFactory());
  }

  public static DailyPromotionPerformanceCommandServiceV1 commandService(
      DynamoDbClient dynamoDbClient) {
    return cachedCommandService.get(
        () ->
            new DailyPromotionPerformanceCommandServiceImplV1(
                factory(), dailyPromotionPerformanceCommandRepository(dynamoDbClient)));
  }

  private static DailyPromotionPerformanceQueryDdbAdapterV1
      dailyPromotionPerformanceQueryRepository(DynamoDbClient dynamoDbClient) {
    return cachedQueryRepository.get(
        () ->
            new DailyPromotionPerformanceQueryDdbAdapterV1(
                dynamoDbClient, DAILY_PROMOTION_PERFORMANCE_TABLE, validator()));
  }

  private static DailyPromotionPerformanceCommandDdbAdapterV1
      dailyPromotionPerformanceCommandRepository(DynamoDbClient dynamoDbClient) {
    return cachedCommandRepository.get(
        () ->
            new DailyPromotionPerformanceCommandDdbAdapterV1(
                dynamoDbClient, DAILY_PROMOTION_PERFORMANCE_TABLE, validator()));
  }

  private static DailyPromotionPerformanceValidator validator() {
    return cachedValidator.get(() -> new DailyPromotionPerformanceValidator());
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
