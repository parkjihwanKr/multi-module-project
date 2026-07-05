package com.memecommerce.promotion.wiring.schedule;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.promotion.app.schedule.ProcessDuePromotionScheduleApplicationServiceImplV1;
import com.memecommerce.promotion.app.schedule.ProcessPromotionScheduleApplicationServiceImplV1;
import com.memecommerce.promotion.app.schedule.PromotionRetentionApplicationServiceImplV1;
import com.memecommerce.promotion.app.schedule.policy.ProcessPromotionSchedulePolicyImplV1;
import com.memecommerce.promotion.contract.app.ProcessDuePromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.infra.schedule.repository.PromotionScheduleRepositoryV1;
import com.memecommerce.promotion.infra.schedule.service.PromotionScheduleServiceImplV1;
import com.memecommerce.promotion.infra.schedule.service.PromotionScheduleServiceV1;
import com.memecommerce.promotion.infra.schedule.validator.PromotionScheduleValidator;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.retries.StandardRetryStrategy;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionScheduleWiring {
  private PromotionScheduleWiring(){}
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile ProcessPromotionScheduleApplicationServiceV1 cachedScheduleApplicationService;
  private static volatile ProcessDuePromotionScheduleApplicationServiceV1 cachedDueScheduleApplicationService;
  private static volatile PromotionRetentionApplicationServiceV1 cachedRetentionApplicationService;
  private static volatile PromotionScheduleServiceV1 cachedService;
  private static volatile PromotionScheduleRepositoryV1 cachedRepository;
  private static volatile PromotionScheduleValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static ProcessPromotionScheduleApplicationServiceV1 scheduleApplicationService(){
    ProcessPromotionScheduleApplicationServiceV1 local = cachedScheduleApplicationService;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
      if (cachedScheduleApplicationService == null) {
        cachedScheduleApplicationService = new ProcessPromotionScheduleApplicationServiceImplV1(
            clock(),
            new ProcessPromotionSchedulePolicyImplV1(),
            PromotionQueryExportWiring.queryService(ddbClient()),
            service(),
            OrderExportWiring.outboundPort(ddbClient()),
            CommerceMetricExportWiring.queryOutboundPort(ddbClient()),
            NotificationExportWiring.outboundPort(ddbClient())
        );
      }
      return cachedScheduleApplicationService;
    }
  }

  public static PromotionRetentionApplicationServiceV1 retentionApplicationService(){
    PromotionRetentionApplicationServiceV1 local = cachedRetentionApplicationService;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
      if (cachedRetentionApplicationService == null) {
        cachedRetentionApplicationService = new PromotionRetentionApplicationServiceImplV1(
            clock(),
            PromotionQueryExportWiring.queryService(ddbClient()),
            service(),
            new ProcessPromotionSchedulePolicyImplV1()
        );
      }
      return cachedRetentionApplicationService;
    }
  }

  public static ProcessDuePromotionScheduleApplicationServiceV1 dueScheduleApplicationService() {
    ProcessDuePromotionScheduleApplicationServiceV1 local = cachedDueScheduleApplicationService;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
      if (cachedDueScheduleApplicationService == null) {
        cachedDueScheduleApplicationService =
            new ProcessDuePromotionScheduleApplicationServiceImplV1(
                clock(),
                PromotionQueryExportWiring.queryService(ddbClient()),
                scheduleApplicationService());
      }
      return cachedDueScheduleApplicationService;
    }
  }

  private static PromotionScheduleServiceV1 service(){
    PromotionScheduleServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
      if (cachedService == null) {
        cachedService = new PromotionScheduleServiceImplV1(clock(), repository());
      }
      return cachedService;
    }
  }

  private static PromotionScheduleRepositoryV1 repository() {
    PromotionScheduleRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new PromotionScheduleRepositoryV1(ddbClient(), PROMOTION_TABLE, validator());
      }
      return cachedRepository;
    }
  }

  private static PromotionScheduleValidator validator(){
    PromotionScheduleValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PromotionScheduleValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (PromotionScheduleWiring.class) {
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

    synchronized (PromotionScheduleWiring.class) {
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
