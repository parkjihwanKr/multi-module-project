package com.memecommerce.order.infra.factory;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.repository.OrderRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderTxnRepositoryImplV2;
import com.memecommerce.order.infra.service.OrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.service.OrderServiceImplV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.sqs.SqsEventPublisher;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.sqs.SqsClient;

public class OrderServiceFactory {
  private static final String ENV_TABLE
      = Optional.ofNullable(System.getenv("ORDERS_TABLE"))
      .orElse("memecommerce-orders");
  private static final String QUEUE_URL = System.getenv()
      .getOrDefault("ORDER_OUTBOX_QUEUE_URL", "orders.fifo");
  private static final ObjectMapper OM = JsonMapperFactory.defaultMapper();
  private static volatile OrderServiceV1 SINGLETON;
  private static volatile OrderOutboxProcessorServiceImplV1 OUTBOX_SINGLETON;
  private OrderServiceFactory() {}

  public static OrderServiceV1 fromEnv() {
    if (SINGLETON == null)
      synchronized (OrderServiceFactory.class) {
        if (SINGLETON == null)
          SINGLETON = build(ENV_TABLE, Clock.systemUTC());
      }
    return SINGLETON;
  }

  public static OrderOutboxProcessorServiceImplV1 fromOutboxEnv() {
    if (OUTBOX_SINGLETON == null)
      synchronized (OrderServiceFactory.class) {
        if (OUTBOX_SINGLETON == null)
          OUTBOX_SINGLETON = buildOutbox();
      }
    return OUTBOX_SINGLETON;
  }

  private static OrderServiceV1 build(
      String tableName, Clock clock) {
    OrderRepositoryV1 repo = new OrderRepositoryImplV1(AwsClients.ENH, tableName);
    OrderFactory orderFactory = new OrderFactory(clock);
    return new OrderServiceImplV1(orderFactory,  repo);
  }

  private static OrderOutboxProcessorServiceImplV1 buildOutbox() {
    SqsEventPublisher publisher = new SqsEventPublisher(
        SqsClient.builder().build(), OM);
    InventoryCommandOutboundPortV1 inventoryOutboundPort = null;
    InventoryReservationOutboundPortV1 inventoryReservationOutboundPort = null;
    OrderTxnRepositoryV2 orderTxnRepository
        = new OrderTxnRepositoryImplV2(null, null, null, null);
    return new OrderOutboxProcessorServiceImplV1(
        QUEUE_URL, publisher, OM,
        inventoryOutboundPort, inventoryReservationOutboundPort, orderTxnRepository);
  }
}
