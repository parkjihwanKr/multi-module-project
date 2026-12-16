package com.memecommerce.order.wiring.prepare;

import com.memecommerce.order.wiring.line.OrderLineWiring;

import com.memecommerce.commerce.catalog.wiring.export.CommerceCatalogExportWiring;
import com.memecommerce.inventory.wiring.export.InventoryExportWiring;
import com.memecommerce.order.app.prepare.PrepareOrderApplicationServiceImplV1;
import com.memecommerce.order.app.prepare.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.prepare.repository.PrepareOrderDdbAdapterV1;
import com.memecommerce.order.infra.prepare.service.PrepareOrderServiceImplV1;
import com.memecommerce.order.infra.prepare.validator.PrepareOrderValidator;
import com.memecommerce.order.port.service.prepare.PrepareOrderServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.reservation.wiring.export.ReservationExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class PrepareOrderWiring {
  private PrepareOrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<PrepareOrderApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(PrepareOrderWiring.class);
  private static final LazyWiring<PrepareOrderPolicyImplV1> cachedPolicy =
      new LazyWiring<>(PrepareOrderWiring.class);
  private static final LazyWiring<PrepareOrderServiceV1> cachedService =
      new LazyWiring<>(PrepareOrderWiring.class);
  private static final LazyWiring<PrepareOrderDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(PrepareOrderWiring.class);
  private static final LazyWiring<PrepareOrderValidator> cachedValidator =
      new LazyWiring<>(PrepareOrderWiring.class);
  private static final LazyWiring<OrderFactory> cachedFactory =
      new LazyWiring<>(PrepareOrderWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  public static PrepareOrderApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new PrepareOrderApplicationServiceImplV1(
              policy(),
              prepareOrderService(dynamoDbClient),
              UserExportWiring.useOutboundPort(dynamoDbClient),
              CommerceCatalogExportWiring.outboundPort(dynamoDbClient),
              () -> PromotionExportWiring.outboundPort(dynamoDbClient),
              () -> InventoryExportWiring.outboundPort(dynamoDbClient),
              () -> InventoryExportWiring.commandOutboundPort(dynamoDbClient),
              () -> ReservationExportWiring.outboundPort(dynamoDbClient),
              () -> ReservationExportWiring.commandOutboundPort(dynamoDbClient));
        });
  }

  private static PrepareOrderPolicyImplV1 policy() {
    return cachedPolicy.get(() -> new PrepareOrderPolicyImplV1());
  }

  public static PrepareOrderServiceV1 prepareOrderService(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new PrepareOrderServiceImplV1(clock(), factory(), repository(dynamoDbClient)));
  }

  private static PrepareOrderDdbAdapterV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () -> {
          String reusableTable = ORDERS_TABLE;
          return new PrepareOrderDdbAdapterV1(
              dynamoDbClient,
              reusableTable,
              validator(),
              OrderLineWiring.service(
                  dynamoDbClient,
                  reusableTable,
                  System.getenv("OUTBOX_ORDERS_TABLE"),
                  System.getenv("RESERVATION_TABLE_NAME")));
        });
  }

  private static PrepareOrderValidator validator() {
    return cachedValidator.get(() -> new PrepareOrderValidator());
  }

  private static OrderFactory factory() {
    return cachedFactory.get(() -> new OrderFactory());
  }
}
