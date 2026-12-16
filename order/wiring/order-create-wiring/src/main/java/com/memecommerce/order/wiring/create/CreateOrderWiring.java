package com.memecommerce.order.wiring.create;

import com.memecommerce.cart.wiring.export.CartExportWiring;
import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.order.app.create.CheckoutOrderApplicationServiceImplV1;
import com.memecommerce.order.app.create.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.create.policy.CheckoutOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.OrderCompensateApplicationServiceV1;
import com.memecommerce.order.infra.create.repository.CreateOrderOutboxCompensateDdbAdapterV1;
import com.memecommerce.order.infra.create.service.OrderOutboxCompensateServiceImplV1;
import com.memecommerce.order.port.create.compensate.service.CreateOrderOutboxCompensateServiceV1;
import com.memecommerce.order.wiring.prepare.PrepareOrderWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CreateOrderWiring {
  private CreateOrderWiring() {}

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final String ORDER_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE")).orElse("memeowhub-order-outbox");

  private static final LazyWiring<CheckoutOrderApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(CreateOrderWiring.class);
  private static final LazyWiring<OrderCompensateApplicationServiceV1>
      cachedCompensateApplicationService = new LazyWiring<>(CreateOrderWiring.class);
  private static final LazyWiring<CreateOrderOutboxCompensateServiceV1>
      cachedOrderOutboxCompensateService = new LazyWiring<>(CreateOrderWiring.class);
  private static final LazyWiring<CheckoutOrderPolicyImplV1> cachedPolicy =
      new LazyWiring<>(CreateOrderWiring.class);
  private static final LazyWiring<CreateOrderOutboxCompensateDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CreateOrderWiring.class);

  public static CheckoutOrderApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CheckoutOrderApplicationServiceImplV1(
              PrepareOrderWiring.prepareOrderService(dynamoDbClient),
              compensateApplicationService(dynamoDbClient),
              policy(),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              CartExportWiring.queryOutboundPort(dynamoDbClient),
              CommerceCatalogExportWiring.outboundPort(dynamoDbClient),
              InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
              InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient));
        });
  }

  private static OrderCompensateApplicationServiceV1 compensateApplicationService(
      DynamoDbClient dynamoDbClient) {
    return cachedCompensateApplicationService.get(
        () ->
            new OrderCompensateApplicationServiceImplV1(
                InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient),
                InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
                orderOutboxCompensateService(dynamoDbClient)));
  }

  private static CreateOrderOutboxCompensateServiceV1 orderOutboxCompensateService(
      DynamoDbClient dynamoDbClient) {
    return cachedOrderOutboxCompensateService.get(
        () -> new OrderOutboxCompensateServiceImplV1(UTC_CLOCK, adapter(dynamoDbClient)));
  }

  private static CheckoutOrderPolicyImplV1 policy() {
    return cachedPolicy.get(() -> new CheckoutOrderPolicyImplV1());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static CreateOrderOutboxCompensateDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new CreateOrderOutboxCompensateDdbAdapterV1(
                JsonMapperFactory.defaultMapper(), dynamoDbClient, ORDER_OUTBOX_TABLE));
  }
}
