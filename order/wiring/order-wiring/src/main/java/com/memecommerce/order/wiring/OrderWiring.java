package com.memecommerce.order.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.wiring.InventoryWiring;
import com.memecommerce.order.app.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CancelOrderPolicyV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyV1;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyV1;
import com.memecommerce.order.app.service.OrderApplicationServiceImplV2;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.export.OrderOutboundPortImplV1;
import com.memecommerce.order.infra.repository.OrderCrudRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderTxnRepositoryImplV2;
import com.memecommerce.order.infra.service.OrderCommandServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxCompensateServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.service.OrderQueryServiceImplV1;
import com.memecommerce.order.infra.service.OrderServiceImplV1;
import com.memecommerce.order.port.export.OrderOutboundPortV1;
import com.memecommerce.order.port.repository.OrderCrudRepositoryV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderApplicationServiceV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.core.sqs.SqsEventPublisher;
import com.memecommerce.product.port.export.ProductOutboundPortV1;
import com.memecommerce.product.wiring.ProductWiring;
import com.memecommerce.reservation.port.export.InventoryReservationOutboundPortV1;
import com.memecommerce.reservation.wiring.InventoryReservationWiring;
import com.memecommerce.user.port.export.UserOutboundPortV1;
import com.memecommerce.user.wiring.UserWiring;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sqs.SqsClient;

public class OrderWiring {
  private OrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .orElse("memecommerce-orders");

  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .orElse("memecommerce-orders-outbox");

  private static final String ORDER_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_QUEUE_URL"))
          .orElse("orders.fifo");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile DynamoDbEnhancedClient cachedEnhanced;
  private static volatile Clock cachedClock;
  private static volatile ObjectMapper cachedObjectMapper;

  private static volatile OrderRepositoryV1 cachedRepo;
  private static volatile OrderCrudRepositoryV1 cachedCrudRepo;
  private static volatile OrderTxnRepositoryV2 cachedTxnRepo;

  private static volatile OrderServiceV1 cachedService;
  private static volatile OrderOutboxCompensateServiceV1 cachedCompensateService;
  private static volatile OrderOutboxProcessorServiceV1 cachedOutboxInfraService;
  private static volatile OrderCommandServiceV1 cachedCommandService;
  private static volatile OrderQueryServiceV1 cachedQueryService;
  private static volatile OrderApplicationServiceV2 cachedApplicationService;
  private static volatile OrderOutboundPortV1 cachedPort;

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;
    synchronized (OrderWiring.class) {
      if (cachedDdb == null) cachedDdb = AwsClients.DDB;
      return cachedDdb;
    }
  }

  private static DynamoDbEnhancedClient enhanced() {
    DynamoDbEnhancedClient local = cachedEnhanced;
    if (local != null) return local;
    synchronized (OrderWiring.class) {
      if (cachedEnhanced == null) cachedEnhanced = AwsClients.ENH;
      return cachedEnhanced;
    }
  }

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (OrderWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (OrderWiring.class) {
      if (cachedObjectMapper == null)
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  public static OrderRepositoryV1 orderRepository() {
    OrderRepositoryV1 local = cachedRepo;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedRepo == null) {
        cachedRepo = new OrderRepositoryImplV1(enhanced(), ORDERS_TABLE);
      }
      return cachedRepo;
    }
  }

  public static OrderTxnRepositoryV2 orderTxnRepository() {
    OrderTxnRepositoryV2 local = cachedTxnRepo;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedTxnRepo == null) {
        cachedTxnRepo = new OrderTxnRepositoryImplV2(
            ddb(), clock(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE);
      }
      return cachedTxnRepo;
    }
  }

  public static OrderCrudRepositoryV1 orderCrudRepository() {
    OrderCrudRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new OrderCrudRepositoryImplV1(
            enhanced(), ORDERS_TABLE);
      }
      return cachedCrudRepo;
    }
  }

  public static OrderServiceV1 orderService() {
    OrderServiceV1 local = cachedService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedService != null) return cachedService;

      OrderFactory orderFactory = new OrderFactory(clock());
      cachedService = new OrderServiceImplV1(orderFactory, orderRepository());
      return cachedService;
    }
  }

  public static OrderCommandServiceV1 orderCommandService() {
    OrderCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;

      OrderFactory orderFactory = new OrderFactory(clock());
      cachedCommandService = new OrderCommandServiceImplV1(
          orderFactory, orderTxnRepository());
      return cachedCommandService;
    }
  }

  public static OrderQueryServiceV1 orderQueryService() {
    OrderQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;

      OrderFactory orderFactory = new OrderFactory(clock());
      cachedQueryService = new OrderQueryServiceImplV1(orderCrudRepository());
      return cachedQueryService;
    }
  }

  public static OrderApplicationServiceV2 orderApplicationService() {
    OrderApplicationServiceV2 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      InventoryReservationOutboundPortV1 inventoryReservationOutboundPort
          = InventoryReservationWiring.useOutboundPort();

      // OrderPolicy 조립
      PrepareOrderPolicyV1 preparePolicy = new PrepareOrderPolicyImplV1();
      CreateOrderPolicyV1 createPolicy = new CreateOrderPolicyImplV1();
      CancelOrderPolicyV1 cancelPolicy = new CancelOrderPolicyImplV1();
      UpdateOrderPolicyV1 updatePolicy = new UpdateOrderPolicyImplV1();
      OrderPolicies policies
          = new OrderPolicies(preparePolicy, createPolicy, cancelPolicy, updatePolicy);

      UserOutboundPortV1 userOutboundPort = UserWiring.useOutboundPort();
      ProductOutboundPortV1 productOutboundPort = ProductWiring.useOutboundPort();
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort
          = InventoryWiring.useCommandOutboundPort();

      cachedApplicationService = new OrderApplicationServiceImplV2(
          policies,
          orderService(),
          orderQueryService(),
          orderCommandService(),
          orderCompensateService(),
          userOutboundPort,
          productOutboundPort,
          inventoryReservationOutboundPort,
          inventoryCommandOutboundPort
      );
      return cachedApplicationService;
    }
  }

  public static OrderOutboundPortV1 useOutboundPort() {
    OrderOutboundPortV1 local = cachedPort;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedPort == null) {
        cachedPort = new OrderOutboundPortImplV1(orderRepository());
      }
      return cachedPort;
    }
  }

  public static OrderOutboxCompensateServiceV1 orderCompensateService() {
    OrderOutboxCompensateServiceV1 local = cachedCompensateService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCompensateService != null) return cachedCompensateService;

      cachedCompensateService = new OrderOutboxCompensateServiceImplV1(
          JsonMapperFactory.defaultMapper(),
          orderTxnRepository()
      );
      return cachedCompensateService;
    }
  }

  public static OrderOutboxProcessorServiceV1 orderOutboxProcessorService() {
    OrderOutboxProcessorServiceV1 local = cachedOutboxInfraService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedOutboxInfraService != null) return cachedOutboxInfraService;

      SqsEventPublisher publisher = new SqsEventPublisher(
          SqsClient.builder().build(), objectMapper());

      cachedOutboxInfraService = new OrderOutboxProcessorServiceImplV1(
          ORDER_OUTBOX_QUEUE_URL,
          publisher,
          JsonMapperFactory.defaultMapper(),
          InventoryWiring.useCommandOutboundPort(),
          InventoryReservationWiring.useOutboundPort(),
          orderTxnRepository());
      return cachedOutboxInfraService;
    }
  }
}
