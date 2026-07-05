package com.memecommerce.promotion.wiring.performance;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.promotion.app.performance.GetDailyPerformancePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.performance.ProcessDailyPromotionPerformanceApplicationServiceImplV1;
import com.memecommerce.promotion.contract.app.GetDailyPerformancePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessDailyPromotionPerformanceApplicationServiceV1;
import com.memecommerce.promotion.domain.factory.DailyPromotionPerformanceFactory;
import com.memecommerce.promotion.infra.performance.repository.DailyPromotionPerformanceCommandRepositoryImplV1;
import com.memecommerce.promotion.infra.performance.repository.DailyPromotionPerformanceQueryRepositoryImplV1;
import com.memecommerce.promotion.infra.performance.service.DailyPromotionPerformanceCommandServiceImplV1;
import com.memecommerce.promotion.infra.performance.service.DailyPromotionPerformanceQueryServiceImplV1;
import com.memecommerce.promotion.infra.performance.validator.DailyPromotionPerformanceValidator;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceCommandServiceV1;
import com.memecommerce.promotion.port.performance.service.DailyPromotionPerformanceQueryServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PerformancePromotionWiring {
  private PerformancePromotionWiring(){}
  private static final String DAILY_PROMOTION_PERFORMANCE_TABLE =
      Optional.ofNullable(System.getenv("DAILY_PROMOTION_PERFORMANCE_TABLE"))
          .orElse("memeowhub-daily-promotion-performances");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile DailyPromotionPerformanceFactory cachedFactory;
  private static volatile GetDailyPerformancePromotionApplicationServiceV1 cachedApplicationService;
  private static volatile ProcessDailyPromotionPerformanceApplicationServiceV1 cachedProcessApplicationService;
  private static volatile DailyPromotionPerformanceQueryServiceV1 cachedQueryService;
  private static volatile DailyPromotionPerformanceQueryRepositoryImplV1 cachedQueryRepository;
  private static volatile DailyPromotionPerformanceCommandServiceV1 cachedCommandService;
  private static volatile DailyPromotionPerformanceCommandRepositoryImplV1 cachedCommandRepository;
  private static volatile DailyPromotionPerformanceValidator cachedValidator;
  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static GetDailyPerformancePromotionApplicationServiceV1 applicationService(){
    GetDailyPerformancePromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient ddbClient = ddbClient();
        cachedApplicationService = new GetDailyPerformancePromotionApplicationServiceImplV1(
            PromotionQueryExportWiring.queryService(ddbClient),
            queryService(),
            UserExportWiring.useOutboundPort(ddbClient),
            OrderExportWiring.outboundPort(ddbClient),
            CommerceMetricExportWiring.queryOutboundPort(ddbClient),
            clock()
        );
      }
      return cachedApplicationService;
    }
  }

  public static ProcessDailyPromotionPerformanceApplicationServiceV1 processApplicationService(){
    ProcessDailyPromotionPerformanceApplicationServiceV1 local = cachedProcessApplicationService;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedProcessApplicationService == null) {
        DynamoDbClient ddbClient = ddbClient();
        cachedProcessApplicationService = new ProcessDailyPromotionPerformanceApplicationServiceImplV1(
            clock(),
            PromotionQueryExportWiring.queryService(ddbClient),
            queryService(),
            commandService(),
            CommerceMetricExportWiring.queryOutboundPort(ddbClient),
            OrderExportWiring.outboundPort(ddbClient)
        );
      }
      return cachedProcessApplicationService;
    }
  }


  private static DailyPromotionPerformanceQueryServiceV1 queryService(){
    DailyPromotionPerformanceQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedQueryService == null) {
        cachedQueryService = new DailyPromotionPerformanceQueryServiceImplV1(
            dailyPromotionPerformanceQueryRepository());
      }
      return cachedQueryService;
    }
  }

  private static DailyPromotionPerformanceFactory factory() {
    DailyPromotionPerformanceFactory local = cachedFactory;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedFactory != null) return cachedFactory;
      cachedFactory = new DailyPromotionPerformanceFactory();
      return cachedFactory;
    }
  }

  public static DailyPromotionPerformanceCommandServiceV1 commandService() {
    DailyPromotionPerformanceCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedCommandService == null) {
        cachedCommandService = new DailyPromotionPerformanceCommandServiceImplV1(
            factory(), dailyPromotionPerformanceCommandRepository());
      }
      return cachedCommandService;
    }
  }

  private static DailyPromotionPerformanceQueryRepositoryImplV1 dailyPromotionPerformanceQueryRepository() {
    DailyPromotionPerformanceQueryRepositoryImplV1 local = cachedQueryRepository;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedQueryRepository == null) {
        cachedQueryRepository = new DailyPromotionPerformanceQueryRepositoryImplV1(
            ddbClient(), DAILY_PROMOTION_PERFORMANCE_TABLE, validator());
      }
      return cachedQueryRepository;
    }
  }

  private static DailyPromotionPerformanceCommandRepositoryImplV1 dailyPromotionPerformanceCommandRepository() {
    DailyPromotionPerformanceCommandRepositoryImplV1 local = cachedCommandRepository;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedCommandRepository == null) {
        cachedCommandRepository = new DailyPromotionPerformanceCommandRepositoryImplV1(
            ddbClient(), DAILY_PROMOTION_PERFORMANCE_TABLE, validator());
      }
      return cachedCommandRepository;
    }
  }

  private static DailyPromotionPerformanceValidator validator() {
    DailyPromotionPerformanceValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new DailyPromotionPerformanceValidator();
      }
      return cachedValidator;
    }
  }


  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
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
    if (local != null) return local;

    synchronized (PerformancePromotionWiring.class) {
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
