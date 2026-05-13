package com.memecommerce.order.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.order.app.OrderApplicationServiceImplV2;
import com.memecommerce.order.app.OrderCancelApplicationServiceImplV1;
import com.memecommerce.order.app.OrderConfirmPaymentApplicationServiceImplV1;
import com.memecommerce.order.app.OrderPrepareApplicationServiceImplV1;
import com.memecommerce.order.app.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.OrderDeleteRestoreApplicationServiceImplV1;
import com.memecommerce.order.app.OrderEventApplicationServiceImplV1;
import com.memecommerce.order.app.OrderQueryApplicationServiceImplV1;
import com.memecommerce.order.app.OrderRefundApplicationServiceImplV1;
import com.memecommerce.order.app.OrderPatchApplicationServiceImplV1;
import com.memecommerce.order.app.policy.cancel.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.confirm.ConfirmOrderPaymentPolicyImplV1;
import com.memecommerce.order.app.policy.prepare.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.softdelete.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.app.policy.get.GetOrderPolicyImplV1;
import com.memecommerce.order.app.policy.patch.PatchOrderPolicyImplV1;
import com.memecommerce.order.app.support.OrderConfirmedPaymentCompletionService;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.export.OrderCommandOutboundPortImplV1;
import com.memecommerce.order.infra.export.OrderQueryOutboundPortImplV1;
import com.memecommerce.order.infra.repository.OrderAtomicRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderQueryRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderTxnRepositoryImplV2;
import com.memecommerce.order.infra.service.OrderCommandServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxCompensateServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.service.OrderQueryServiceImplV1;
import com.memecommerce.order.infra.service.RefundOrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.app.OrderApplicationServiceV2;
import com.memecommerce.order.port.app.OrderCancelApplicationServiceV1;
import com.memecommerce.order.port.app.OrderConfirmPaymentApplicationServiceV1;
import com.memecommerce.order.port.app.OrderPrepareApplicationServiceV1;
import com.memecommerce.order.port.app.OrderDeleteRestoreApplicationServiceV1;
import com.memecommerce.order.port.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.port.app.OrderQueryApplicationServiceV1;
import com.memecommerce.order.port.app.OrderRefundApplicationServiceV1;
import com.memecommerce.order.port.app.OrderPatchApplicationServiceV1;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.service.OrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.order.port.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.notifcation.port.export.NotificationCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.product.port.export.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.user.port.export.UserQueryOutboundPortV1;
import java.time.Clock;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderWiring {
  private OrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memecommerce-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memecommerce-orders-outbox");
  private static final String ORDER_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("ORDER_OUTBOX_QUEUE_URL"))
          .orElse("orders.outbox.fifo");
  private static final String REFUND_ORDER_QUEUE_URL =
      Optional.ofNullable(System.getenv("REFUND_ORDER_QUEUE_URL"))
          .orElse("orders.refund.fifo");

  private static volatile DynamoDbClient cachedDdb;
  private static volatile ObjectMapper cachedObjectMapper;

  private static volatile SqsEventPublisher cachedSqsPublisher;

  private static volatile OrderQueryRepositoryV1 cachedCrudRepo;
  private static volatile OrderAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile OrderTxnRepositoryV2 cachedTxnRepo;
  private static volatile OrderValidator cachedValidator;
  private static volatile OrderOutboxCompensateServiceV1 cachedCompensateService;
  private static volatile OrderOutboxProcessorServiceV1 cachedOutboxInfraService;
  private static volatile RefundOrderOutboxProcessorServiceV1 cachedRefundOutboxInfraService;
  private static volatile OrderCommandServiceV1 cachedCommandService;
  private static volatile OrderQueryServiceV1 cachedQueryService;
  private static volatile OrderPrepareApplicationServiceV1 cachedPrepareApplicationService;
  private static volatile OrderCompensateApplicationServiceImplV1 cachedPrepareCompensateService;
  private static volatile OrderRefundApplicationServiceV1 cachedRefundApplicationService;
  private static volatile OrderDeleteRestoreApplicationServiceV1 cachedDeleteRestoreApplicationService;
  private static volatile OrderQueryApplicationServiceV1 cachedQueryApplicationService;
  private static volatile OrderCancelApplicationServiceV1 cachedCancelApplicationService;
  private static volatile OrderPatchApplicationServiceV1 cachedPatchApplicationService;
  private static volatile OrderConfirmPaymentApplicationServiceV1 cachedConfirmPaymentApplicationService;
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

  private static Clock clock() {
    return PlatformClocks.utc();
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

  public static OrderTxnRepositoryV2 orderTxnRepository() {
    OrderTxnRepositoryV2 local = cachedTxnRepo;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedTxnRepo == null) {
        cachedTxnRepo = new OrderTxnRepositoryImplV2(
            ddb(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator());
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
            ddb(), ORDERS_TABLE, validator());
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

  public static OrderCommandServiceV1 commandService() {
    OrderCommandServiceV1 local = cachedCommandService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCommandService != null) return cachedCommandService;

      OrderFactory orderFactory = new OrderFactory();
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

  public static OrderCompensateApplicationServiceImplV1 prepareCompensateApplicationService(
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort) {
    OrderCompensateApplicationServiceImplV1 local = cachedPrepareCompensateService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedPrepareCompensateService != null) return cachedPrepareCompensateService;

      cachedPrepareCompensateService =
          new OrderCompensateApplicationServiceImplV1(
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort,
              orderCompensateService());
      return cachedPrepareCompensateService;
    }
  }

  public static OrderPrepareApplicationServiceV1 prepareApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort) {
    OrderPrepareApplicationServiceV1 local = cachedPrepareApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedPrepareApplicationService != null) return cachedPrepareApplicationService;

      cachedPrepareApplicationService =
          new OrderPrepareApplicationServiceImplV1(
              new PrepareOrderPolicyImplV1(),
              queryService(),
              commandService(),
              prepareCompensateApplicationService(
                  inventoryReservationOutboundPort, inventoryCommandOutboundPort),
              userOutboundPort,
              productQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort);
      return cachedPrepareApplicationService;
    }
  }

  public static OrderRefundApplicationServiceV1 refundApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort) {
    OrderRefundApplicationServiceV1 local = cachedRefundApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedRefundApplicationService != null) return cachedRefundApplicationService;

      cachedRefundApplicationService =
          new OrderRefundApplicationServiceImplV1(
              userOutboundPort,
              paymentQueryOutboundPort,
              paymentCommandOutboundPort,
              queryService(),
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

  public static OrderQueryApplicationServiceV1 queryApplicationService(
      UserQueryOutboundPortV1 userOutboundPort) {
    OrderQueryApplicationServiceV1 local = cachedQueryApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedQueryApplicationService != null) return cachedQueryApplicationService;

      cachedQueryApplicationService =
          new OrderQueryApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              new GetOrderPolicyImplV1());
      return cachedQueryApplicationService;
    }
  }

  public static OrderCancelApplicationServiceV1 cancelApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort) {
    OrderCancelApplicationServiceV1 local = cachedCancelApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCancelApplicationService != null) return cachedCancelApplicationService;

      cachedCancelApplicationService =
          new OrderCancelApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              new CancelOrderPolicyImplV1(),
              commandService(),
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort,
              inventoryQueryOutboundPort);
      return cachedCancelApplicationService;
    }
  }

  public static OrderPatchApplicationServiceV1 patchApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort) {
    OrderPatchApplicationServiceV1 local = cachedPatchApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedPatchApplicationService != null) return cachedPatchApplicationService;

      cachedPatchApplicationService =
          new OrderPatchApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              productQueryOutboundPort,
              new PatchOrderPolicyImplV1(),
              commandService());
      return cachedPatchApplicationService;
    }
  }

  public static OrderConfirmPaymentApplicationServiceV1 confirmPaymentApplicationService(
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      ProductCommandOutboundPortV1 productCommandOutboundPort,
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationCommandOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort
  ) {
    OrderConfirmPaymentApplicationServiceV1 local = cachedConfirmPaymentApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedConfirmPaymentApplicationService != null)
        return cachedConfirmPaymentApplicationService;
      cachedConfirmPaymentApplicationService =
          new OrderConfirmPaymentApplicationServiceImplV1(
              queryService(), commandService(),
              productQueryOutboundPort,
              inventoryReservationQueryOutboundPort,
              paymentQueryOutboundPort,
              paymentProviderGatewayService,
              prepareCompensateApplicationService(
                  inventoryReservationCommandOutboundPort,
                  inventoryCommandOutboundPort),
              new ConfirmOrderPaymentPolicyImplV1(),
              paymentCommandOutboundPort,
              notificationCommandOutboundPort,
              confirmedPaymentCompletionService(
                  inventoryReservationQueryOutboundPort,
                  inventoryReservationCommandOutboundPort,
                  inventoryQueryOutboundPort,
                  inventoryCommandOutboundPort,
                  productCommandOutboundPort));
      return cachedConfirmPaymentApplicationService;
    }
  }

  public static OrderApplicationServiceV2 applicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      ProductCommandOutboundPortV1 productCommandOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentProviderGatewayServiceV1 paymentProviderGatewayService,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort,
      NotificationCommandOutboundPortV1 notificationCommandOutboundPort) {
    OrderApplicationServiceV2 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new OrderApplicationServiceImplV2(
          prepareApplicationService(
              userOutboundPort,
              productQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort),
          cancelApplicationService(
              userOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort,
              inventoryQueryOutboundPort),
          queryApplicationService(userOutboundPort),
          patchApplicationService(userOutboundPort, productQueryOutboundPort),
          refundApplicationService(userOutboundPort, paymentQueryOutboundPort, paymentCommandOutboundPort),
          deleteRestoreApplicationService(userOutboundPort),
          confirmPaymentApplicationService(
              productQueryOutboundPort,
              productCommandOutboundPort,
              inventoryReservationQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort,
              inventoryQueryOutboundPort,
              paymentQueryOutboundPort,
              paymentProviderGatewayService,
              paymentCommandOutboundPort,
              notificationCommandOutboundPort));
      return cachedApplicationService;
    }
  }

  public static OrderEventApplicationServiceV1 orderEventApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      ProductCommandOutboundPortV1 productCommandOutboundPort,
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      PaymentQueryOutboundPortV1 paymentQueryOutboundPort,
      PaymentCommandOutboundPortV1 paymentCommandOutboundPort) {
    OrderEventApplicationServiceV1 local = cachedEventApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedEventApplicationService != null) return cachedEventApplicationService;

      cachedEventApplicationService = new OrderEventApplicationServiceImplV1(
          queryService(),
          commandService(),
          orderOutboxProcessorService(),
          refundOrderOutboxProcessorService(),
          inventoryReservationOutboundPort,
          inventoryCommandOutboundPort,
          confirmedPaymentCompletionService(
              inventoryReservationQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryQueryOutboundPort,
              inventoryCommandOutboundPort,
              productCommandOutboundPort),
          paymentQueryOutboundPort,
          paymentCommandOutboundPort);
      return cachedEventApplicationService;
    }
  }

  private static OrderConfirmedPaymentCompletionService confirmedPaymentCompletionService(
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      ProductCommandOutboundPortV1 productCommandOutboundPort) {
    return new OrderConfirmedPaymentCompletionService(
        queryService(),
        commandService(),
        inventoryReservationQueryOutboundPort,
        inventoryReservationOutboundPort,
        inventoryQueryOutboundPort,
        inventoryCommandOutboundPort,
        productCommandOutboundPort);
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
