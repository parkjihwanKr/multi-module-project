package com.memecommerce.order.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.app.OrderApplicationServiceImplV2;
import com.memecommerce.order.app.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CancelOrderPolicyV1;
import com.memecommerce.order.app.policy.CheckoutOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CheckoutOrderPolicyV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CreateOrderPolicyV1;
import com.memecommerce.order.app.policy.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.app.policy.DeleteRestoreOrderPolicyV1;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.policy.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.PrepareOrderPolicyV1;
import com.memecommerce.order.app.policy.RefundOrderPolicyImplV1;
import com.memecommerce.order.app.policy.RefundOrderPolicyV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyV1;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.export.OrderCommandOutboundPortImplV1;
import com.memecommerce.order.infra.export.OrderQueryOutboundPortImplV1;
import com.memecommerce.order.infra.repository.OrderAtomicRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderQueryRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderTxnRepositoryImplV2;
import com.memecommerce.order.infra.service.OrderCommandServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxCompensateServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.service.OrderQueryServiceImplV1;
import com.memecommerce.order.infra.service.OrderServiceImplV1;
import com.memecommerce.order.infra.service.RefundOrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.repository.OrderRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.OrderServiceV1;
import com.memecommerce.order.port.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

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
          .orElse("orders.outbox.fifo");
  private static final String REFUND_ORDER_QUEUE_URL =
      Optional.ofNullable(System.getenv("REFUND_ORDER_QUEUE_URL"))
          .orElse("orders.refund.fifo");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile DynamoDbEnhancedClient cachedEnhanced;

  private static volatile Clock cachedClock;
  private static volatile ObjectMapper cachedObjectMapper;

  private static volatile SqsEventPublisher cachedSqsPublisher;

  private static volatile OrderRepositoryV1 cachedRepo;
  private static volatile OrderQueryRepositoryV1 cachedCrudRepo;
  private static volatile OrderAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile OrderTxnRepositoryV2 cachedTxnRepo;
  private static volatile OrderValidator cachedValidator;
  private static volatile OrderServiceV1 cachedService;
  private static volatile OrderOutboxCompensateServiceV1 cachedCompensateService;
  private static volatile OrderOutboxProcessorServiceV1 cachedOutboxInfraService;
  private static volatile RefundOrderOutboxProcessorServiceV1 cachedRefundOutboxInfraService;
  private static volatile OrderCommandServiceV1 cachedCommandService;
  private static volatile OrderQueryServiceV1 cachedQueryService;
  private static volatile OrderApplicationServiceV2 cachedApplicationService;
  private static volatile OrderEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile OrderQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile OrderCommandOutboundPortV1 cachedCommandOutboundPort;
  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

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
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;
    synchronized (OrderWiring.class) {
      if (cachedSqsPublisher == null) {
        cachedSqsPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsPublisher;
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
            ddb(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE);
      }
      return cachedTxnRepo;
    }
  }

  public static OrderValidator validator(){
    OrderValidator local = cachedValidator;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedValidator == null) cachedValidator = new OrderValidator();
      return cachedValidator;
    }
  }

  public static OrderQueryRepositoryV1 orderCrudRepository() {
    OrderQueryRepositoryV1 local = cachedCrudRepo;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCrudRepo == null) {
        cachedCrudRepo = new OrderQueryRepositoryImplV1(
            ddb(), ORDERS_TABLE, objectMapper(), validator());
      }
      return cachedCrudRepo;
    }
  }

  public static OrderAtomicRepositoryV1 orderAtomicRepository() {
    OrderAtomicRepositoryV1 local = cachedAtomicRepo;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedAtomicRepo == null) {
        cachedAtomicRepo
            = new OrderAtomicRepositoryImplV1(ORDERS_TABLE, ddb(), validator());
      }
      return cachedAtomicRepo;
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

  public static OrderCommandServiceV1 commandService() {
    OrderCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;

      OrderFactory orderFactory = new OrderFactory(clock());
      cachedCommandService = new OrderCommandServiceImplV1(
          clock(), orderFactory, orderAtomicRepository(), orderTxnRepository());
      return cachedCommandService;
    }
  }

  public static OrderQueryServiceV1 queryService() {
    OrderQueryServiceV1 local = cachedQueryService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedQueryService != null) return cachedQueryService;

      cachedQueryService = new OrderQueryServiceImplV1(orderCrudRepository());
      return cachedQueryService;
    }
  }

  public static OrderApplicationServiceV2 applicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort) {
    OrderApplicationServiceV2 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      PrepareOrderPolicyV1 preparePolicy = new PrepareOrderPolicyImplV1();
      CreateOrderPolicyV1 createPolicy = new CreateOrderPolicyImplV1();
      CancelOrderPolicyV1 cancelPolicy = new CancelOrderPolicyImplV1();
      UpdateOrderPolicyV1 updatePolicy = new UpdateOrderPolicyImplV1();
      RefundOrderPolicyV1 refundPolicy = new RefundOrderPolicyImplV1();
      CheckoutOrderPolicyV1 checkoutOrderPolicy = new CheckoutOrderPolicyImplV1();
      DeleteRestoreOrderPolicyV1 deleteRestorePolicy = new DeleteRestoreOrderPolicyImplV1();

      OrderPolicies policies =
          new OrderPolicies(preparePolicy, createPolicy, cancelPolicy,
              updatePolicy, refundPolicy, checkoutOrderPolicy, deleteRestorePolicy);

      cachedApplicationService = new OrderApplicationServiceImplV2(
          policies,
          orderService(),
          queryService(),
          commandService(),
          orderOutboxProcessorService(),
          refundOrderOutboxProcessorService(),
          orderCompensateService(),
          userOutboundPort,
          productQueryOutboundPort,
          inventoryReservationOutboundPort,
          inventoryCommandOutboundPort,
          paymentQueryOutboundPort,
          paymentCommandOutboundPort);
      return cachedApplicationService;
    }
  }

  public static OrderEventApplicationServiceV1 orderEventApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort) {
    OrderEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedEventApplicationService != null) return cachedEventApplicationService;

      PrepareOrderPolicyV1 preparePolicy = new PrepareOrderPolicyImplV1();
      CreateOrderPolicyV1 createPolicy = new CreateOrderPolicyImplV1();
      CancelOrderPolicyV1 cancelPolicy = new CancelOrderPolicyImplV1();
      UpdateOrderPolicyV1 updatePolicy = new UpdateOrderPolicyImplV1();
      RefundOrderPolicyV1 refundPolicy = new RefundOrderPolicyImplV1();
      CheckoutOrderPolicyV1 checkoutOrderPolicy = new CheckoutOrderPolicyImplV1();
      DeleteRestoreOrderPolicyV1 deleteRestorePolicy = new DeleteRestoreOrderPolicyImplV1();

      OrderPolicies policies =
          new OrderPolicies(preparePolicy, createPolicy, cancelPolicy,
              updatePolicy, refundPolicy, checkoutOrderPolicy, deleteRestorePolicy);

      cachedEventApplicationService = new OrderApplicationServiceImplV2(
          policies,
          orderService(),
          queryService(),
          commandService(),
          orderOutboxProcessorService(),
          refundOrderOutboxProcessorService(),
          orderCompensateService(),
          userOutboundPort,
          productQueryOutboundPort,
          inventoryReservationOutboundPort,
          inventoryCommandOutboundPort,
          paymentQueryOutboundPort,
          paymentCommandOutboundPort);
      return cachedEventApplicationService;
    }
  }

  public static OrderQueryOutboundPortV1 outboundPort() {
    OrderQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new OrderQueryOutboundPortImplV1(orderCrudRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static OrderCommandOutboundPortV1 commandOutboundPort() {
    OrderCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new OrderCommandOutboundPortImplV1(orderAtomicRepository());
      }
      return cachedCommandOutboundPort;
    }
  }
  
  public static OrderOutboxCompensateServiceV1 orderCompensateService() {
    OrderOutboxCompensateServiceV1 local = cachedCompensateService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCompensateService != null) return cachedCompensateService;

      cachedCompensateService = new OrderOutboxCompensateServiceImplV1(
          clock(),
          objectMapper(),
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

      String queueUrl = requireNonBlank("ORDER_OUTBOX_QUEUE_URL", ORDER_OUTBOX_QUEUE_URL);

      cachedOutboxInfraService = new OrderOutboxProcessorServiceImplV1(
          clock(), queueUrl, sqsEventPublisher(), objectMapper(), orderTxnRepository());

      return cachedOutboxInfraService;
    }
  }

  public static RefundOrderOutboxProcessorServiceV1 refundOrderOutboxProcessorService() {
    RefundOrderOutboxProcessorServiceV1 local = cachedRefundOutboxInfraService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedRefundOutboxInfraService != null) return cachedRefundOutboxInfraService;

      String queueUrl = requireNonBlank("REFUND_ORDER_QUEUE_URL", REFUND_ORDER_QUEUE_URL);
      cachedRefundOutboxInfraService = new RefundOrderOutboxProcessorServiceImplV1(
          clock(), queueUrl, sqsEventPublisher(), objectMapper(), orderTxnRepository());

      return cachedRefundOutboxInfraService;
    }
  }
}