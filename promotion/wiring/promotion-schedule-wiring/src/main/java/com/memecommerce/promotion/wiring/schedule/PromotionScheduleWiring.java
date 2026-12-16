package com.memecommerce.promotion.wiring.schedule;

import com.memecommerce.commerce.metric.wiring.export.CommerceMetricExportWiring;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.s3.S3Clients;
import com.memecommerce.promotion.app.schedule.ProcessDuePromotionScheduleApplicationServiceImplV1;
import com.memecommerce.promotion.app.schedule.ProcessPromotionScheduleApplicationServiceImplV1;
import com.memecommerce.promotion.app.schedule.PromotionRetentionApplicationServiceImplV1;
import com.memecommerce.promotion.app.schedule.policy.ProcessPromotionSchedulePolicyImplV1;
import com.memecommerce.promotion.contract.app.ProcessDuePromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.ProcessPromotionScheduleApplicationServiceV1;
import com.memecommerce.promotion.contract.app.PromotionRetentionApplicationServiceV1;
import com.memecommerce.promotion.infra.schedule.repository.PromotionScheduleDdbAdapterV1;
import com.memecommerce.promotion.infra.schedule.service.PromotionScheduleServiceImplV1;
import com.memecommerce.promotion.infra.schedule.service.S3PromotionBannerManifestServiceV1;
import com.memecommerce.promotion.infra.schedule.validator.PromotionScheduleValidator;
import com.memecommerce.promotion.port.schedule.service.PromotionBannerManifestServiceV1;
import com.memecommerce.promotion.port.schedule.service.PromotionScheduleServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PromotionScheduleWiring {
  private PromotionScheduleWiring() {}
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String PUBLIC_BUCKET =
      Optional.ofNullable(System.getenv("PUBLIC_BUCKET_NAME")).orElse("");
  private static final LazyWiring<ProcessPromotionScheduleApplicationServiceV1>
      cachedScheduleApplicationService = new LazyWiring<>(PromotionScheduleWiring.class);
  private static final LazyWiring<ProcessDuePromotionScheduleApplicationServiceV1>
      cachedDueScheduleApplicationService = new LazyWiring<>(PromotionScheduleWiring.class);
  private static final LazyWiring<PromotionRetentionApplicationServiceV1>
      cachedRetentionApplicationService = new LazyWiring<>(PromotionScheduleWiring.class);
  private static final LazyWiring<PromotionScheduleServiceV1> cachedService =
      new LazyWiring<>(PromotionScheduleWiring.class);
  private static final LazyWiring<PromotionScheduleDdbAdapterV1> cachedRepository =
      new LazyWiring<>(PromotionScheduleWiring.class);
  private static final LazyWiring<PromotionScheduleValidator> cachedValidator =
      new LazyWiring<>(PromotionScheduleWiring.class);
  private static final LazyWiring<PromotionBannerManifestServiceV1>
      cachedPromotionBannerManifestService = new LazyWiring<>(PromotionScheduleWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static ProcessPromotionScheduleApplicationServiceV1 scheduleApplicationService() {
    return cachedScheduleApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ProcessPromotionScheduleApplicationServiceImplV1(
              clock(),
              new ProcessPromotionSchedulePolicyImplV1(),
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              service(dynamoDbClient),
              OrderExportWiring.outboundPort(dynamoDbClient),
              CommerceMetricExportWiring.queryOutboundPort(dynamoDbClient),
              NotificationExportWiring.outboundPort(dynamoDbClient),
              promotionBannerManifestService());
        });
  }

  private static PromotionBannerManifestServiceV1 promotionBannerManifestService() {
    return cachedPromotionBannerManifestService.get(
        () -> new S3PromotionBannerManifestServiceV1(S3Clients.s3(), PUBLIC_BUCKET));
  }

  public static PromotionRetentionApplicationServiceV1 retentionApplicationService() {
    return cachedRetentionApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new PromotionRetentionApplicationServiceImplV1(
              clock(),
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              service(dynamoDbClient),
              new ProcessPromotionSchedulePolicyImplV1());
        });
  }

  public static ProcessDuePromotionScheduleApplicationServiceV1 dueScheduleApplicationService() {
    return cachedDueScheduleApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new ProcessDuePromotionScheduleApplicationServiceImplV1(
              clock(),
              PromotionQueryExportWiring.queryService(dynamoDbClient),
              scheduleApplicationService(),
              promotionBannerManifestService());
        });
  }

  private static PromotionScheduleServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new PromotionScheduleServiceImplV1(clock(), repository(dynamoDbClient)));
  }

  private static PromotionScheduleDdbAdapterV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedRepository.get(
        () -> new PromotionScheduleDdbAdapterV1(dynamoDbClient, PROMOTION_TABLE, validator()));
  }

  private static PromotionScheduleValidator validator() {
    return cachedValidator.get(() -> new PromotionScheduleValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
