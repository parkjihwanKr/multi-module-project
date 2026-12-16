package com.memecommerce.promotion.wiring.register;

import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.platform.aws.autoscaling.AutoscalingClients;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter;
import com.memecommerce.product.wiring.export.ProductExportWiring;
import com.memecommerce.promotion.app.register.PrepareTimeSalePromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.register.RegisterPromotionApplicationServiceImplV1;
import com.memecommerce.promotion.app.register.policy.RegisterPromotionPolicyImplV1;
import com.memecommerce.promotion.contract.app.PrepareTimeSalePromotionApplicationServiceV1;
import com.memecommerce.promotion.contract.app.RegisterPromotionApplicationServiceV1;
import com.memecommerce.promotion.domain.factory.PromotionFactory;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionQueryDdbAdapterV1;
import com.memecommerce.promotion.infra.register.repository.RegisterPromotionTxnDdbAdapterV1;
import com.memecommerce.promotion.infra.register.repository.TimeSalePreparationDdbAdapterV1;
import com.memecommerce.promotion.infra.register.service.RegisterPromotionServiceImplV1;
import com.memecommerce.promotion.infra.register.service.TimeSaleCapacityService;
import com.memecommerce.promotion.infra.register.service.TimeSalePreparationServiceImplV1;
import com.memecommerce.promotion.infra.register.validator.RegisterPromotionValidator;
import com.memecommerce.promotion.port.register.service.RegisterPromotionServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Arrays;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class RegisterPromotionWiring {
  public static PrepareTimeSalePromotionApplicationServiceV1 timeSaleApplicationService() {
    // 1) 타임세일 준비에 필요한 저장소와 재시도 작업을 구성한다.
    DynamoDbClient dynamoDbClient = ddbClient();
    Clock clock = clock();
    TimeSalePreparationDdbAdapterV1 preparationAdapter =
        timeSalePreparationAdapter(dynamoDbClient, clock);
    RetryTaskDdbAdapter retryAdapter =
        new RetryTaskDdbAdapter(dynamoDbClient, required("ORDER_RETRY_TABLE"), clock, 4);

    // 2) 준비 Service와 용량 관리 Service를 조립한다.
    TimeSalePreparationServiceImplV1 preparationService =
        new TimeSalePreparationServiceImplV1(
            preparationAdapter, retryAdapter, clock, timeSaleCapacityService());
    return new PrepareTimeSalePromotionApplicationServiceImplV1(preparationService, clock);
  }

  private static TimeSalePreparationDdbAdapterV1 timeSalePreparationAdapter(
      DynamoDbClient dynamoDbClient, Clock clock) {
    return new TimeSalePreparationDdbAdapterV1(
        dynamoDbClient,
        required("PROMOTION_TABLE"),
        required("PRODUCTS_TABLE"),
        required("COMMERCE_CATALOG_TABLE"),
        required("INVENTORY_TABLE"),
        required("BURST_PRODUCTS_TABLE"),
        required("BURST_COMMERCE_CATALOG_TABLE"),
        required("BURST_INVENTORY_TABLE"),
        required("PROMOTION_ANALYSIS_TABLE"),
        required("ORDER_RETRY_TABLE"),
        clock,
        required("ORDERS_TABLE"), System.getenv("TIME_SALE_ROUTING_TABLE"));
  }

  private static TimeSaleCapacityService timeSaleCapacityService() {
    return new TimeSaleCapacityService(
        AutoscalingClients.scaling(),
        AutoscalingClients.lambda(),
        Arrays.stream(required("BURST_PREWARM_FUNCTIONS").split(",")).map(String::trim).toList(),
        Integer.parseInt(required("BURST_BASELINE_PC")),
        Integer.parseInt(required("BURST_MIN_PC")),
        Integer.parseInt(required("BURST_MAX_PC")),
        Boolean.parseBoolean(System.getenv().getOrDefault("BURST_PC_ENABLED", "false")));
  }

  private static String required(String key) {
    String value = System.getenv(key);
    if (value == null || value.isBlank()) throw new IllegalStateException(key + " 설정이 필요합니다.");
    return value;
  }

  private RegisterPromotionWiring() {}

  private static final String PROMOTION_TABLE =
      Optional.ofNullable(System.getenv("PROMOTION_TABLE")).orElse("memeowhub-promotions");
  private static final String NOTIFICATION_ADMIN_TARGET_KEY =
      Optional.ofNullable(System.getenv("NOTIFICATION_ADMIN_TARGET_KEY")).orElse("ADMIN");
  private static final LazyWiring<RegisterPromotionApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(RegisterPromotionWiring.class);
  private static final LazyWiring<RegisterPromotionServiceV1> cachedService =
      new LazyWiring<>(RegisterPromotionWiring.class);
  private static final LazyWiring<PromotionFactory> cachedFactory =
      new LazyWiring<>(RegisterPromotionWiring.class);
  private static final LazyWiring<RegisterPromotionTxnDdbAdapterV1> cachedTxnAdapter =
      new LazyWiring<>(RegisterPromotionWiring.class);
  private static final LazyWiring<RegisterPromotionValidator> cachedValidator =
      new LazyWiring<>(RegisterPromotionWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static RegisterPromotionApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new RegisterPromotionApplicationServiceImplV1(
              service(dynamoDbClient),
              new RegisterPromotionPolicyImplV1(clock()),
              NotificationExportWiring.outboundPort(dynamoDbClient),
              NOTIFICATION_ADMIN_TARGET_KEY,
              () -> ProductExportWiring.queryOutboundPort(dynamoDbClient),
              () -> InventoryExportWiring.outboundPort(dynamoDbClient),
              CommerceCatalogExportWiring.outboundPort(dynamoDbClient));
        });
  }

  private static RegisterPromotionServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () ->
            new RegisterPromotionServiceImplV1(
                clock(),
                factory(),
                txnAdapter(dynamoDbClient),
                new RegisterPromotionQueryDdbAdapterV1(
                    dynamoDbClient, PROMOTION_TABLE, validator())));
  }

  private static PromotionFactory factory() {
    return cachedFactory.get(() -> new PromotionFactory());
  }

  private static RegisterPromotionTxnDdbAdapterV1 txnAdapter(DynamoDbClient dynamoDbClient) {
    return cachedTxnAdapter.get(
        () -> new RegisterPromotionTxnDdbAdapterV1(dynamoDbClient, PROMOTION_TABLE, validator()));
  }

  private static RegisterPromotionValidator validator() {
    return cachedValidator.get(() -> new RegisterPromotionValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
