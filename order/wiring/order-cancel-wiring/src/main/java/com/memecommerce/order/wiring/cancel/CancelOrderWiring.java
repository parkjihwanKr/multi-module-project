package com.memecommerce.order.wiring.cancel;

import com.memecommerce.order.wiring.line.OrderLineWiring;

import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.notification.wiring.export.NotificationExportWiring;
import com.memecommerce.order.app.cancel.CancelUnpaidOrderApplicationServiceImplV1;
import com.memecommerce.order.app.cancel.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.SellerCancelProductOrderApplicationServiceV1;
import com.memecommerce.order.infra.cancel.repository.CancelOrderTxnDdbAdapterV1;
import com.memecommerce.order.infra.cancel.service.CancelOrderServiceImplV1;
import com.memecommerce.order.infra.cancel.validator.CancelOrderValidator;
import com.memecommerce.order.port.cancel.service.CancelOrderServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import com.memecommerce.order.wiring.refund.RefundOrderWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class CancelOrderWiring {
  private CancelOrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<CancelUnpaidOrderApplicationServiceV1> cachedApplicationService =
      new LazyWiring<>(CancelOrderWiring.class);
  private static final LazyWiring<SellerCancelProductOrderApplicationServiceV1>
      cachedSellerCancelApplicationService = new LazyWiring<>(CancelOrderWiring.class);
  private static final LazyWiring<CancelOrderServiceV1> cachedService =
      new LazyWiring<>(CancelOrderWiring.class);
  private static final LazyWiring<CancelOrderTxnDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CancelOrderWiring.class);
  private static final LazyWiring<CancelOrderValidator> cachedValidator =
      new LazyWiring<>(CancelOrderWiring.class);

  private static Clock clock() {
    return UTC_CLOCK;
  }

  public static CancelUnpaidOrderApplicationServiceV1 applicationService() {
    return cachedApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new CancelUnpaidOrderApplicationServiceImplV1(
              QueryOrderWiring.service(dynamoDbClient),
              new CancelOrderPolicyImplV1(),
              service(dynamoDbClient),
              InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
              InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient));
        });
  }

  public static SellerCancelProductOrderApplicationServiceV1 sellerCancelApplicationService() {
    return cachedSellerCancelApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new com.memecommerce.order.app.cancel
              .SellerCancelProductOrderApplicationServiceImplV1(
              QueryOrderWiring.service(dynamoDbClient),
              RefundOrderWiring.service(dynamoDbClient),
              NotificationExportWiring.outboundPort(dynamoDbClient));
        });
  }

  public static CancelOrderServiceV1 service(DynamoDbClient dynamoDbClient) {
    return cachedService.get(
        () -> new CancelOrderServiceImplV1(clock(), repository(dynamoDbClient)));
  }

  private static CancelOrderTxnDdbAdapterV1 repository(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () ->
            new CancelOrderTxnDdbAdapterV1(
                dynamoDbClient,
                ORDERS_TABLE,
                OUTBOX_ORDERS_TABLE,
                validator(),
                OrderLineWiring.service(
                    dynamoDbClient,
                    ORDERS_TABLE,
                    OUTBOX_ORDERS_TABLE,
                    System.getenv("RESERVATION_TABLE_NAME"))));
  }

  public static CancelOrderValidator validator() {
    return cachedValidator.get(() -> new CancelOrderValidator());
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }
}
