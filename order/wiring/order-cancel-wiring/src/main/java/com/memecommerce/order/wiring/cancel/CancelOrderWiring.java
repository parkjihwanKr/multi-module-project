package com.memecommerce.order.wiring.cancel;

import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.order.app.cancel.CancelUnpaidOrderApplicationServiceImplV1;
import com.memecommerce.order.app.cancel.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.infra.cancel.repository.CancelOrderRepositoryV1;
import com.memecommerce.order.infra.cancel.service.CancelOrderServiceImplV1;
import com.memecommerce.order.infra.cancel.validator.CancelOrderValidator;
import com.memecommerce.order.port.cancel.service.CancelOrderServiceV1;
import com.memecommerce.order.wiring.query.QueryOrderWiring;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import com.memecommerce.user.wiring.export.UserExportWiring;
import java.time.Clock;
import java.util.Optional;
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
  private static Clock clock() {
    return UTC_CLOCK;
  }
  public static CancelUnpaidOrderApplicationServiceV1 applicationService() {
    CancelUnpaidOrderApplicationServiceV1 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedApplicationService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedApplicationService = new CancelUnpaidOrderApplicationServiceImplV1(
            UserExportWiring.useOutboundPort(dynamoDbClient),
            QueryOrderWiring.service(dynamoDbClient),
            new CancelOrderPolicyImplV1(),
            service(dynamoDbClient),
            InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
            InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient)
        );
      }
      return cachedApplicationService;
    }
  }

  public static CancelOrderServiceV1 service(DynamoDbClient dynamoDbClient) {
    CancelOrderServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedService == null) {
        cachedService = new CancelOrderServiceImplV1(
            clock(), repository(dynamoDbClient)
        );
      }
      return cachedService;
    }
  }

  public static CancelOrderRepositoryV1 repository(DynamoDbClient dynamoDbClient) {
    CancelOrderRepositoryV1 local = cachedRepository;
    if (local != null) return local;

    synchronized (CancelOrderWiring.class) {
      if (cachedRepository == null) {
        cachedRepository = new CancelOrderRepositoryV1(
            dynamoDbClient, ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator()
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
    return AwsDdbClients.ddbClient();
  }
}
