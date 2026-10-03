package com.memecommerce.order.wiring.fulfillment;

import com.memecommerce.order.infra.fulfillment.repository.RequestProductFulfillmentOrderDdbAdapterV1;
import com.memecommerce.order.infra.fulfillment.service.FulfillmentOrderServiceImplV1;
import com.memecommerce.order.infra.fulfillment.validator.RequestProductFulfillmentOrderValidator;
import com.memecommerce.order.port.fulfillment.service.FulfillmentOrderServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class RequestProductFulfillmentOrderWiring {
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String ORDER_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private RequestProductFulfillmentOrderWiring() {}

  private static volatile FulfillmentOrderServiceV1 cachedService;
  private static volatile RequestProductFulfillmentOrderDdbAdapterV1 cachedAdapter;
  private static volatile RequestProductFulfillmentOrderValidator cachedValidator;
  private static volatile DynamoDbClient cachedDdbClient;

  public static FulfillmentOrderServiceV1 fulfillmentService() {
    FulfillmentOrderServiceV1 local = cachedService;
    if (local != null) return local;
    synchronized (RequestProductFulfillmentOrderWiring.class) {
      if (cachedService == null) {
        cachedService = new FulfillmentOrderServiceImplV1(UTC_CLOCK, adapter());
      }
      return cachedService;
    }
  }

  private static RequestProductFulfillmentOrderDdbAdapterV1 adapter() {
    RequestProductFulfillmentOrderDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;
    synchronized (RequestProductFulfillmentOrderWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter =
            new RequestProductFulfillmentOrderDdbAdapterV1(
                ddbClient(), ORDERS_TABLE, ORDER_OUTBOX_TABLE, validator());
      }
      return cachedAdapter;
    }
  }

  private static RequestProductFulfillmentOrderValidator validator() {
    RequestProductFulfillmentOrderValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (RequestProductFulfillmentOrderWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new RequestProductFulfillmentOrderValidator();
      }
      return cachedValidator;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }
    synchronized (RequestProductFulfillmentOrderWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient = AwsDdbClients.ddbClient();
      }
      return cachedDdbClient;
    }
  }
}
