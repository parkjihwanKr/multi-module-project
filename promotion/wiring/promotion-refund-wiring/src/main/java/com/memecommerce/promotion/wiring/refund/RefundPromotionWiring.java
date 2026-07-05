package com.memecommerce.promotion.wiring.refund;

import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.promotion.app.refund.RefundPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.contract.app.RefundPromotionApplicationServiceV1;
import com.memecommerce.promotion.infra.refund.repsitory.RefundPromotionRepositoryV1;
import com.memecommerce.promotion.infra.refund.service.RefundPromotionServiceImplV1;
import com.memecommerce.promotion.infra.refund.validator.RefundPromotionValidator;
import com.memecommerce.promotion.port.refund.service.RefundPromotionServiceV1;
import com.memecommerce.promotion.wiring.query.export.PromotionQueryExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class RefundPromotionWiring {
  private RefundPromotionWiring(){}
  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE"))
          .orElse("memeowhub-promotions");
  private static final String ADMIN_NOTIFICATION_TARGET_KEY =
      Optional.ofNullable(System.getenv("ADMIN_NOTIFICATION_TARGET_KEY"))
          .orElse("ADMIN");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile RefundPromotionApplicationServiceV1 cachedApplicationService;
  private static volatile RefundPromotionServiceV1 cachedService;
  private static volatile RefundPromotionRepositoryV1 cachedRepository;
  private static volatile RefundPromotionValidator cachedValidator;

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static RefundPromotionApplicationServiceV1 applicationService(){
    RefundPromotionApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (RefundPromotionWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new RefundPromotionApplicationServiceImplV1(
            PromotionQueryExportWiring.queryService(),
            service(),
            UserExportWiring.useOutboundPort(ddbClient()),
            OrderExportWiring.outboundPort(ddbClient()),
            NotificationExportWiring.outboundPort(ddbClient()),
            ADMIN_NOTIFICATION_TARGET_KEY
        );
      }
      return cachedApplicationService;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (RefundPromotionWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (RefundPromotionWiring.class) {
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

  private static RefundPromotionServiceV1 service(){
    RefundPromotionServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (RefundPromotionWiring.class) {
      if (cachedService == null) {
        cachedService = new RefundPromotionServiceImplV1(
            clock(), repository()
        );
      }
      return cachedService;
    }
  }

  private static RefundPromotionRepositoryV1 repository(){
    RefundPromotionRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (RefundPromotionWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new RefundPromotionRepositoryV1(
            ddbClient(), PROMOTION_TABLE, validator());
      }
      return cachedRepository;
    }
  }

  private static RefundPromotionValidator validator(){
    RefundPromotionValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (RefundPromotionWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new RefundPromotionValidator();
      }
      return cachedValidator;
    }
  }
}
