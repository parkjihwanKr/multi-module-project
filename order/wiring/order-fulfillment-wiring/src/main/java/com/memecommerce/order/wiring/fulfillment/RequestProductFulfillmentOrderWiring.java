package com.memecommerce.order.wiring.fulfillment;

import com.memecommerce.order.infra.fulfillment.repository.RequestProductFulfillmentOrderDdbAdapterV1;
import com.memecommerce.order.infra.fulfillment.service.FulfillmentOrderServiceImplV1;
import com.memecommerce.order.infra.fulfillment.validator.RequestProductFulfillmentOrderValidator;
import com.memecommerce.order.port.fulfillment.service.FulfillmentOrderServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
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

  private static final LazyWiring<FulfillmentOrderServiceV1> cachedService =
      new LazyWiring<>(RequestProductFulfillmentOrderWiring.class);
  private static final LazyWiring<RequestProductFulfillmentOrderDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(RequestProductFulfillmentOrderWiring.class);
  private static final LazyWiring<RequestProductFulfillmentOrderValidator> cachedValidator =
      new LazyWiring<>(RequestProductFulfillmentOrderWiring.class);
  private static final LazyWiring<DynamoDbClient> cachedDdbClient =
      new LazyWiring<>(RequestProductFulfillmentOrderWiring.class);

  public static FulfillmentOrderServiceV1 fulfillmentService() {
    return cachedService.get(() -> new FulfillmentOrderServiceImplV1(UTC_CLOCK, adapter()));
  }

  private static RequestProductFulfillmentOrderDdbAdapterV1 adapter() {
    return cachedAdapter.get(
        () ->
            new RequestProductFulfillmentOrderDdbAdapterV1(
                ddbClient(), ORDERS_TABLE, ORDER_OUTBOX_TABLE, validator()));
  }

  private static RequestProductFulfillmentOrderValidator validator() {
    return cachedValidator.get(() -> new RequestProductFulfillmentOrderValidator());
  }

  private static DynamoDbClient ddbClient() {
    return cachedDdbClient.get(() -> AwsDdbClients.ddbClient());
  }
}
