package com.memecommerce.order.wiring.create;

import com.memecommerce.cart.wiring.export.CartExportWiring;
import com.memecommerce.inventory.wiring.event.export.InventoryEventExportWiring;
import com.memecommerce.order.app.create.CheckoutOrderApplicationServiceImplV1;
import com.memecommerce.order.app.create.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.create.policy.CheckoutOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.infra.create.repository.CreateOrderOutboxCompensateDdbAdapterV1;
import com.memecommerce.order.infra.create.service.OrderOutboxCompensateServiceImplV1;
import com.memecommerce.order.port.create.compensate.service.CreateOrderOutboxCompensateServiceV1;
import com.memecommerce.order.wiring.prepare.PrepareOrderWiring;
import com.memecommerce.platform.json.JsonMapperFactory;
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

public class CreateOrderWiring {
  private CreateOrderWiring() {}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String ORDER_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE"))
          .orElse("memeowhub-order-outbox");

  private static volatile CheckoutOrderApplicationServiceV1 cachedApplicationService;
  private static volatile OrderCompensateApplicationServiceV1 cachedCompensateApplicationService;
  private static volatile CreateOrderOutboxCompensateServiceV1 cachedOrderOutboxCompensateService;
  private static volatile CheckoutOrderPolicyImplV1 cachedPolicy;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile CreateOrderOutboxCompensateDdbAdapterV1 cachedAdapter;
  public static CheckoutOrderApplicationServiceV1 applicationService() {
    CheckoutOrderApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CreateOrderWiring.class) {
      if (cachedApplicationService == null) {
        cachedApplicationService =
            new CheckoutOrderApplicationServiceImplV1(
                PrepareOrderWiring.prepareOrderService(),
                compensateApplicationService(),
                policy(),
                UserExportWiring.useOutboundPort(),
                CartExportWiring.queryOutboundPort(),
                InventoryEventExportWiring.eventOutboundPort(),
                InventoryReservationEventExportWiring.eventOutboundPort());
      }
      return cachedApplicationService;
    }
  }

  private static OrderCompensateApplicationServiceV1 compensateApplicationService() {
    OrderCompensateApplicationServiceV1 local = cachedCompensateApplicationService;
    if (local != null) return local;

    synchronized (CreateOrderWiring.class) {
      if (cachedCompensateApplicationService == null) {
        cachedCompensateApplicationService =
            new OrderCompensateApplicationServiceImplV1(
                InventoryReservationEventExportWiring.eventOutboundPort(),
                InventoryEventExportWiring.eventOutboundPort(),
                orderOutboxCompensateService());
      }
      return cachedCompensateApplicationService;
    }
  }

  private static CreateOrderOutboxCompensateServiceV1 orderOutboxCompensateService() {
    CreateOrderOutboxCompensateServiceV1 local = cachedOrderOutboxCompensateService;
    if (local != null) return local;

    synchronized (CreateOrderWiring.class) {
      if (cachedOrderOutboxCompensateService == null) {
        cachedOrderOutboxCompensateService =
            new OrderOutboxCompensateServiceImplV1(
                UTC_CLOCK,
                adapter());
      }
      return cachedOrderOutboxCompensateService;
    }
  }

  private static CheckoutOrderPolicyImplV1 policy() {
    CheckoutOrderPolicyImplV1 local = cachedPolicy;
    if (local != null) return local;

    synchronized (CreateOrderWiring.class) {
      if (cachedPolicy == null) {
        cachedPolicy = new CheckoutOrderPolicyImplV1();
      }
      return cachedPolicy;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) return local;

    synchronized (CreateOrderWiring.class) {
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

    synchronized (CreateOrderWiring.class) {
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

  private static CreateOrderOutboxCompensateDdbAdapterV1 adapter(){
    CreateOrderOutboxCompensateDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (CreateOrderWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new CreateOrderOutboxCompensateDdbAdapterV1(
            JsonMapperFactory.defaultMapper(),
            ddbClient(),
            ORDER_OUTBOX_TABLE);
      }
      return cachedAdapter;
    }
  }
}
