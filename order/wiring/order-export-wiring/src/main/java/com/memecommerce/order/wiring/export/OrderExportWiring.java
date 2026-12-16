package com.memecommerce.order.wiring.export;

import com.memecommerce.order.wiring.line.OrderLineWiring;

import com.memecommerce.order.infra.event.export.repository.OrderOutboundDdbAdapterV1;
import com.memecommerce.order.infra.event.export.service.OrderExportServiceImplV1;
import com.memecommerce.order.infra.event.export.validator.OrderOutboundValidator;
import com.memecommerce.order.port.export.service.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderExportWiring {
  private OrderExportWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final LazyWiring<OrderOutboundPortV1> cachedEventOutboundPort =
      new LazyWiring<>(OrderExportWiring.class);
  private static final LazyWiring<OrderOutboundDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(OrderExportWiring.class);
  private static final LazyWiring<OrderOutboundValidator> cachedValidator =
      new LazyWiring<>(OrderExportWiring.class);
  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  public static OrderOutboundPortV1 outboundPort() {
    return cachedEventOutboundPort.get(() -> new OrderExportServiceImplV1(clock(), adapter()));
  }

  public static OrderOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new OrderExportServiceImplV1(
        clock(),
        new OrderOutboundDdbAdapterV1(
            dynamoDbClient,
            ORDERS_TABLE,
            OUTBOX_ORDERS_TABLE,
            validator(),
            OrderLineWiring.service(dynamoDbClient, ORDERS_TABLE, OUTBOX_ORDERS_TABLE, System.getenv("RESERVATION_TABLE_NAME"))));
  }

  public static OrderCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return new OrderExportServiceImplV1(
        clock(),
        new OrderOutboundDdbAdapterV1(
            dynamoDbClient,
            ORDERS_TABLE,
            OUTBOX_ORDERS_TABLE,
            validator(),
            OrderLineWiring.service(dynamoDbClient, ORDERS_TABLE, OUTBOX_ORDERS_TABLE, System.getenv("RESERVATION_TABLE_NAME"))));
  }

  private static OrderOutboundDdbAdapterV1 adapter() {
    return cachedAdapter.get(
        () ->
            new OrderOutboundDdbAdapterV1(
                ddbClient(),
                ORDERS_TABLE,
                OUTBOX_ORDERS_TABLE,
                validator(),
                OrderLineWiring.service(
                    ddbClient(),
                    ORDERS_TABLE,
                    OUTBOX_ORDERS_TABLE,
                    System.getenv("RESERVATION_TABLE_NAME"))));
  }

  private static OrderOutboundValidator validator() {
    return cachedValidator.get(() -> new OrderOutboundValidator());
  }
}
