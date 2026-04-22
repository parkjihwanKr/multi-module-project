package com.memecommerce.order.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.order.app.OrderApplicationServiceImplV2;
import com.memecommerce.order.app.OrderCancelApplicationServiceImplV1;
import com.memecommerce.order.app.OrderCheckoutApplicationServiceImplV1;
import com.memecommerce.order.app.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.OrderDeleteRestoreApplicationServiceImplV1;
import com.memecommerce.order.app.OrderEventApplicationServiceImplV1;
import com.memecommerce.order.app.OrderGetApplicationServiceImplV1;
import com.memecommerce.order.app.OrderMyProductOrderPageApplicationServiceImplV1;
import com.memecommerce.order.app.OrderRefundApplicationServiceImplV1;
import com.memecommerce.order.app.OrderUpdateApplicationServiceImplV1;
import com.memecommerce.order.app.policy.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.CheckoutOrderPolicyImplV1;
import com.memecommerce.order.app.policy.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.app.policy.GetOrderPolicyImplV1;
import com.memecommerce.order.app.policy.UpdateOrderPolicyImplV1;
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
import com.memecommerce.order.port.app.OrderCancelApplicationServiceV1;
import com.memecommerce.order.port.app.OrderCheckoutApplicationServiceV1;
import com.memecommerce.order.port.app.OrderDeleteRestoreApplicationServiceV1;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.app.OrderGetApplicationServiceV1;
import com.memecommerce.order.port.app.OrderMyProductOrderPageApplicationServiceV1;
import com.memecommerce.order.port.app.OrderRefundApplicationServiceV1;
import com.memecommerce.order.port.app.OrderUpdateApplicationServiceV1;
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
  private static volatile OrderCheckoutApplicationServiceV1 cachedCheckoutApplicationService;
  private static volatile OrderCompensateApplicationServiceImplV1 cachedCheckoutCompensateService;
  private static volatile OrderRefundApplicationServiceV1 cachedRefundApplicationService;
  private static volatile OrderDeleteRestoreApplicationServiceV1 cachedDeleteRestoreApplicationService;
  private static volatile OrderGetApplicationServiceV1 cachedGetApplicationService;
  private static volatile OrderCancelApplicationServiceV1 cachedCancelApplicationService;
  private static volatile OrderUpdateApplicationServiceV1 cachedUpdateApplicationService;
  private static volatile OrderMyProductOrderPageApplicationServiceV1 cachedMyProductOrderPageApplicationService;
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

  public static OrderCompensateApplicationServiceImplV1 checkoutCompensateApplicationService(
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort) {
    OrderCompensateApplicationServiceImplV1 local = cachedCheckoutCompensateService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCheckoutCompensateService != null) return cachedCheckoutCompensateService;

      cachedCheckoutCompensateService =
          new OrderCompensateApplicationServiceImplV1(
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort,
              orderCompensateService());
      return cachedCheckoutCompensateService;
    }
  }

  public static OrderCheckoutApplicationServiceV1 checkoutApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort) {
    OrderCheckoutApplicationServiceV1 local = cachedCheckoutApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCheckoutApplicationService != null) return cachedCheckoutApplicationService;

      cachedCheckoutApplicationService =
          new OrderCheckoutApplicationServiceImplV1(
              new CheckoutOrderPolicyImplV1(),
              queryService(),
              commandService(),
              checkoutCompensateApplicationService(
                  inventoryReservationOutboundPort, inventoryCommandOutboundPort),
              userOutboundPort,
              productQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort);
      return cachedCheckoutApplicationService;
    }
  }

  public static OrderRefundApplicationServiceV1 refundApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort) {
    OrderRefundApplicationServiceV1 local = cachedRefundApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedRefundApplicationService != null) return cachedRefundApplicationService;

      cachedRefundApplicationService =
          new OrderRefundApplicationServiceImplV1(
              userOutboundPort,
              paymentQueryOutboundPort,
              commandService());
      return cachedRefundApplicationService;
    }
  }

  public static OrderDeleteRestoreApplicationServiceV1 deleteRestoreApplicationService(
      UserQueryOutboundPortV1 userOutboundPort) {
    OrderDeleteRestoreApplicationServiceV1 local = cachedDeleteRestoreApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedDeleteRestoreApplicationService != null) {
        return cachedDeleteRestoreApplicationService;
      }

      cachedDeleteRestoreApplicationService =
          new OrderDeleteRestoreApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              new DeleteRestoreOrderPolicyImplV1(),
              commandService());
      return cachedDeleteRestoreApplicationService;
    }
  }

  public static OrderGetApplicationServiceV1 getApplicationService(
      UserQueryOutboundPortV1 userOutboundPort) {
    OrderGetApplicationServiceV1 local = cachedGetApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedGetApplicationService != null) return cachedGetApplicationService;

      cachedGetApplicationService =
          new OrderGetApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              new GetOrderPolicyImplV1());
      return cachedGetApplicationService;
    }
  }

  public static OrderCancelApplicationServiceV1 cancelApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort) {
    OrderCancelApplicationServiceV1 local = cachedCancelApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCancelApplicationService != null) return cachedCancelApplicationService;

      cachedCancelApplicationService =
          new OrderCancelApplicationServiceImplV1(
              userOutboundPort,
              productQueryOutboundPort,
              queryService(),
              new CancelOrderPolicyImplV1(),
              commandService());
      return cachedCancelApplicationService;
    }
  }

  public static OrderUpdateApplicationServiceV1 updateApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort) {
    OrderUpdateApplicationServiceV1 local = cachedUpdateApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedUpdateApplicationService != null) return cachedUpdateApplicationService;

      cachedUpdateApplicationService =
          new OrderUpdateApplicationServiceImplV1(
              userOutboundPort,
              orderService(),
              productQueryOutboundPort,
              new UpdateOrderPolicyImplV1());
      return cachedUpdateApplicationService;
    }
  }

  public static OrderMyProductOrderPageApplicationServiceV1 myProductOrderPageApplicationService(
      UserQueryOutboundPortV1 userOutboundPort) {
    OrderMyProductOrderPageApplicationServiceV1 local = cachedMyProductOrderPageApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedMyProductOrderPageApplicationService != null) {
        return cachedMyProductOrderPageApplicationService;
      }

      cachedMyProductOrderPageApplicationService =
          new OrderMyProductOrderPageApplicationServiceImplV1(
              userOutboundPort,
              orderService());
      return cachedMyProductOrderPageApplicationService;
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

      cachedApplicationService = new OrderApplicationServiceImplV2(
          checkoutApplicationService(
              userOutboundPort,
              productQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort),
          cancelApplicationService(userOutboundPort, productQueryOutboundPort),
          myProductOrderPageApplicationService(userOutboundPort),
          updateApplicationService(userOutboundPort, productQueryOutboundPort),
          refundApplicationService(userOutboundPort, paymentQueryOutboundPort),
          deleteRestoreApplicationService(userOutboundPort),
          getApplicationService(userOutboundPort));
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

      cachedEventApplicationService = new OrderEventApplicationServiceImplV1(
          queryService(),
          orderOutboxProcessorService(),
          refundOrderOutboxProcessorService(),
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
