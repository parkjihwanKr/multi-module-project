package com.memecommerce.order.wiring.prepare;

import com.memecommerce.inventory.wiring.event.export.InventoryEventExportWiring;
import com.memecommerce.order.app.prepare.PrepareOrderApplicationServiceImplV1;
import com.memecommerce.order.app.prepare.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.prepare.repository.PrepareOrderRepositoryV1;
import com.memecommerce.order.infra.prepare.service.PrepareOrderServiceImplV1;
import com.memecommerce.order.infra.prepare.validator.PrepareOrderValidator;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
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

public class PrepareOrderWiring {
  private PrepareOrderWiring(){}
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile PrepareOrderApplicationServiceV1 cachedApplicationService;
  private static volatile PrepareOrderPolicyImplV1 cachedPolicy;
  private static volatile PrepareOrderServiceV1 cachedService;
  private static volatile PrepareOrderRepositoryV1 cachedRepository;
  private static volatile PrepareOrderValidator cachedValidator;
  private static volatile OrderFactory cachedFactory;
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (PrepareOrderWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(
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
    if (local != null) {
      return local;
    }

    synchronized (PrepareOrderWiring.class) {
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

  public static PrepareOrderApplicationServiceV1 applicationService(){
    PrepareOrderApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;
    synchronized (PrepareOrderWiring.class) {
      if (cachedApplicationService == null) cachedApplicationService
          = new PrepareOrderApplicationServiceImplV1(
              policy(), prepareOrderService(),
          UserExportWiring.useOutboundPort(),
          InventoryEventExportWiring.eventOutboundPort(),
          InventoryReservationEventExportWiring.eventOutboundPort());
      return cachedApplicationService;
    }
  }

  private static PrepareOrderPolicyImplV1 policy() {
    PrepareOrderPolicyImplV1 local = cachedPolicy;
    if (local != null) return local;
    synchronized (PrepareOrderWiring.class) {
      if (cachedPolicy == null) cachedPolicy = new PrepareOrderPolicyImplV1();
      return cachedPolicy;
    }
  }

  public static PrepareOrderServiceV1 prepareOrderService() {
    PrepareOrderServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (PrepareOrderWiring.class) {
      if (cachedService == null) cachedService = new PrepareOrderServiceImplV1(
          clock(), factory(), repository());
      return cachedService;
    }
  }

  private static PrepareOrderRepositoryV1 repository() {
    PrepareOrderRepositoryV1 local = cachedRepository;
    if (local != null) return local;
    synchronized (PrepareOrderWiring.class) {
      if (cachedRepository == null) cachedRepository
          = new PrepareOrderRepositoryV1(ddbClient(), ORDERS_TABLE, validator());
      return cachedRepository;
    }
  }

  private static PrepareOrderValidator validator() {
    PrepareOrderValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (PrepareOrderWiring.class) {
      if (cachedValidator == null) cachedValidator = new PrepareOrderValidator();
      return cachedValidator;
    }
  }

  private static OrderFactory factory() {
    OrderFactory local = cachedFactory;
    if (local != null) return local;
    synchronized (PrepareOrderWiring.class) {
      if (cachedFactory == null) cachedFactory = new OrderFactory();
      return cachedFactory;
    }
  }
}
