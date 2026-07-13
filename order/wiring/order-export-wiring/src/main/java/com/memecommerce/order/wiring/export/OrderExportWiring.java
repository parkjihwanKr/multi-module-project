package com.memecommerce.order.wiring.export;

import com.memecommerce.order.infra.event.export.repository.OrderOutboundDdbAdapterV1;
import com.memecommerce.order.infra.event.export.service.OrderOutboundPortImplV1;
import com.memecommerce.order.infra.event.export.validator.OrderOutboundValidator;
import com.memecommerce.order.port.export.service.OrderOutboundPortV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderExportWiring {
  private OrderExportWiring(){}
  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile OrderOutboundPortV1 cachedEventOutboundPort;
  private static volatile OrderOutboundDdbAdapterV1 cachedAdapter;
  private static volatile OrderOutboundValidator cachedValidator;
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  public static OrderOutboundPortV1 outboundPort() {
    OrderOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) return local;

    synchronized (OrderExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort = new OrderOutboundPortImplV1(clock(), adapter());
      }
      return cachedEventOutboundPort;
    }
  }

  public static OrderOutboundPortV1 outboundPort(DynamoDbClient dynamoDbClient) {
    return new OrderOutboundPortImplV1(
        clock(),
        new OrderOutboundDdbAdapterV1(
            dynamoDbClient,
            ORDERS_TABLE,
            OUTBOX_ORDERS_TABLE,
            validator()));
  }

  private static OrderOutboundDdbAdapterV1 adapter(){
    OrderOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (OrderExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new OrderOutboundDdbAdapterV1(
            ddbClient(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator());
      }
      return cachedAdapter;
    }
  }

  private static OrderOutboundValidator validator() {
    OrderOutboundValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (OrderExportWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new OrderOutboundValidator();
      }
      return cachedValidator;
    }
  }
}
