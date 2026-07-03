package com.memecommerce.order.wiring.cancel;

import com.memecommerce.inventory.wiring.event.export.InventoryEventExportWiring;
import com.memecommerce.order.app.cancel.CancelUnpaidOrderApplicationServiceImplV1;
import com.memecommerce.order.app.cancel.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.usecase.request.CancelOrderRequest;
import com.memecommerce.order.contract.usecase.response.CancelOrderResponse;
import com.memecommerce.order.infra.cancel.repository.CancelOrderRepositoryV1;
import com.memecommerce.order.infra.cancel.service.CancelOrderServiceImplV1;
import com.memecommerce.order.infra.cancel.validator.CancelOrderValidator;
import com.memecommerce.order.port.cancel.service.CancelOrderServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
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

public class CancelOrderWiring {
  private CancelOrderWiring(){}
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile CancelUnpaidOrderApplicationServiceV1 cachedApplicationService;
  private static volatile CancelOrderServiceV1 cachedService;
  private static volatile CancelOrderRepositoryV1 cachedRepository;
  private static volatile CancelOrderValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static CancelUnpaidOrderApplicationServiceV1 applicationService() {
    CancelUnpaidOrderApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService = new CancelUnpaidOrderApplicationServiceImplV1(
            UserExportWiring.useOutboundPort(),
            QueryOrderWiring.service(),
            new CancelOrderPolicyImplV1(),
            service(),
            InventoryEventExportWiring.eventOutboundPort(),
            InventoryReservationEventExportWiring.eventOutboundPort()
        );
      }
      return cachedApplicationService;
    }
  }

  public static CancelOrderServiceV1 service() {
    CancelOrderServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedService == null) {
        cachedService = new CancelOrderServiceImplV1(
            clock(), repository()
        );
      }
      return cachedService;
    }
  }

  public static CancelOrderRepositoryV1 repository() {
    CancelOrderRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new CancelOrderRepositoryV1(
            ddbClient(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator()
        );
      }
      return cachedRepository;
    }
  }

  public static CancelOrderValidator validator() {
    CancelOrderValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new CancelOrderValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (CancelOrderWiring.class) {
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
    if (local != null) {
      return local;
    }

    synchronized (CancelOrderWiring.class) {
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
