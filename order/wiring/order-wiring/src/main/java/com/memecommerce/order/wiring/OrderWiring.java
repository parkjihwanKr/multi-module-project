package com.memecommerce.order.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.cart.port.export.CartQueryOutboundPortV1;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.inventory.port.event.export.service.InventoryEventOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.order.app.CancelUnpaidOrderApplicationServiceImplV1;
import com.memecommerce.order.app.CheckoutOrderApplicationServiceImplV1;
import com.memecommerce.order.app.DeleteOrderApplicationServiceImplV1;
import com.memecommerce.order.app.GetOrderApplicationServiceImplV1;
import com.memecommerce.order.app.OrderApplicationServiceImplV2;
import com.memecommerce.order.app.PrepareOrderApplicationServiceImplV1;
import com.memecommerce.order.app.RefundOrderApplicationServiceImplV1;
import com.memecommerce.order.app.compensate.OrderCompensateApplicationServiceImplV1;
import com.memecommerce.order.app.policy.OrderPolicies;
import com.memecommerce.order.app.policy.cancel.CancelOrderPolicyImplV1;
import com.memecommerce.order.app.policy.checkout.OrderCheckoutPolicyImplV1;
import com.memecommerce.order.app.policy.create.CreateOrderPolicyImplV1;
import com.memecommerce.order.app.policy.get.GetOrderPolicyImplV1;
import com.memecommerce.order.app.policy.prepare.PrepareOrderPolicyImplV1;
import com.memecommerce.order.app.policy.refund.RefundOrderPolicyImplV1;
import com.memecommerce.order.app.policy.softdelete.DeleteRestoreOrderPolicyImplV1;
import com.memecommerce.order.app.support.OrderConfirmedPaymentCompletionService;
import com.memecommerce.order.contract.app.CancelUnpaidOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.CheckoutOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.DeleteOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.GetOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.OrderApplicationServiceV2;
import com.memecommerce.order.contract.app.OrderEventApplicationServiceV1;
import com.memecommerce.order.contract.app.PrepareOrderApplicationServiceV1;
import com.memecommerce.order.contract.app.RefundOrderApplicationServiceV1;
import com.memecommerce.order.domain.factory.OrderFactory;
import com.memecommerce.order.infra.event.repository.OrderEventDdbAdapterV1;
import com.memecommerce.order.infra.event.service.RefundOrderOutboxProcessorServiceImplV1;
import com.memecommerce.order.infra.export.OrderCommandOutboundPortImplV1;
import com.memecommerce.order.infra.export.OrderQueryOutboundPortImplV1;
import com.memecommerce.order.infra.repository.OrderAtomicRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderQueryRepositoryImplV1;
import com.memecommerce.order.infra.repository.OrderTxnRepositoryImplV2;
import com.memecommerce.order.infra.service.OrderCommandServiceImplV1;
import com.memecommerce.order.infra.service.OrderOutboxCompensateServiceImplV1;
import com.memecommerce.order.infra.service.OrderQueryServiceImplV1;
import com.memecommerce.order.infra.validator.OrderValidator;
import com.memecommerce.order.port.event.service.RefundOrderOutboxProcessorServiceV1;
import com.memecommerce.order.port.export.OrderCommandOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.order.port.repository.OrderAtomicRepositoryV1;
import com.memecommerce.order.port.repository.OrderQueryRepositoryV1;
import com.memecommerce.order.port.repository.OrderTxnRepositoryV2;
import com.memecommerce.order.port.service.OrderCommandServiceV1;
import com.memecommerce.order.port.service.OrderOutboxCompensateServiceV1;
import com.memecommerce.order.port.service.OrderQueryServiceV1;
import com.memecommerce.payment.port.export.service.PaymentOutboundPortV1;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.product.port.export.service.ProductCommandOutboundPortV1;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.user.port.export.service.UserQueryOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public class OrderWiring {
  private OrderWiring() {}

  private static final String ORDERS_TABLE =
      Optional.ofNullable(System.getenv("ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_TABLE_NAME")))
          .orElse("memeowhub-orders");
  private static final String OUTBOX_ORDERS_TABLE =
      Optional.ofNullable(System.getenv("OUTBOX_ORDERS_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("ORDER_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-orders-outbox");
  private static final String REFUND_ORDER_QUEUE_URL =
      Optional.ofNullable(System.getenv("REFUND_ORDER_QUEUE_URL"))
          .orElse("orders.refund.fifo");
  private static volatile ObjectMapper cachedObjectMapper;

  private static volatile SqsEventPublisher cachedSqsPublisher;

  private static volatile OrderQueryRepositoryV1 cachedCrudRepo;
  private static volatile OrderAtomicRepositoryV1 cachedAtomicRepo;
  private static volatile OrderTxnRepositoryV2 cachedTxnRepo;
  private static volatile OrderValidator cachedValidator;
  private static volatile OrderOutboxCompensateServiceV1 cachedCompensateService;
  private static volatile OrderEventDdbAdapterV1 cachedOrderEventDdbAdapter;
  private static volatile RefundOrderOutboxProcessorServiceV1 cachedRefundOutboxInfraService;
  private static volatile OrderCommandServiceV1 cachedCommandService;
  private static volatile OrderQueryServiceV1 cachedQueryService;
  private static volatile OrderPolicies cachedPolicies;
  private static volatile PrepareOrderApplicationServiceV1 cachedPrepareApplicationService;
  private static volatile OrderCompensateApplicationServiceImplV1 cachedPrepareCompensateService;
  private static volatile RefundOrderApplicationServiceV1 cachedRefundApplicationService;
  private static volatile DeleteOrderApplicationServiceV1 cachedDeleteRestoreApplicationService;
  private static volatile GetOrderApplicationServiceV1 cachedQueryApplicationService;
  private static volatile CancelUnpaidOrderApplicationServiceV1 cachedCancelApplicationService;
  private static volatile CheckoutOrderApplicationServiceV1 cachedCheckoutApplicationService;
  private static volatile OrderApplicationServiceV2 cachedApplicationService;
  private static volatile OrderEventApplicationServiceV1 cachedEventApplicationService;
  private static volatile OrderQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile OrderCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }
  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (OrderWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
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
            ddbClient(), ORDERS_TABLE, OUTBOX_ORDERS_TABLE, validator());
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
            ddbClient(), ORDERS_TABLE, validator());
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
            = new OrderAtomicRepositoryImplV1(ORDERS_TABLE, ddbClient(), validator());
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

  public static OrderPolicies policies() {
    OrderPolicies local = cachedPolicies;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedPolicies != null) return cachedPolicies;

      cachedPolicies =
          new OrderPolicies(
              new PrepareOrderPolicyImplV1(),
              new CreateOrderPolicyImplV1(),
              new CancelOrderPolicyImplV1(),
              new DeleteRestoreOrderPolicyImplV1(),
              new GetOrderPolicyImplV1(),
              new OrderCheckoutPolicyImplV1());
      return cachedPolicies;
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

  public static PrepareOrderApplicationServiceV1 prepareApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      InventoryEventOutboundPortV1 inventoryEventOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort) {
    PrepareOrderApplicationServiceV1 local = cachedPrepareApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedPrepareApplicationService != null) return cachedPrepareApplicationService;

      cachedPrepareApplicationService =
          new PrepareOrderApplicationServiceImplV1(
              policies(),
              queryService(),
              commandService(),
              userOutboundPort,
              inventoryEventOutboundPort,
              inventoryReservationEventOutboundPort);
      return cachedPrepareApplicationService;
    }
  }

  public static RefundOrderApplicationServiceV1 refundApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      PaymentOutboundPortV1 paymentOutboundPort,
      InventoryEventOutboundPortV1 inventoryEventOutboundPort) {
    RefundOrderApplicationServiceV1 local = cachedRefundApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedRefundApplicationService != null) return cachedRefundApplicationService;

      cachedRefundApplicationService =
          new RefundOrderApplicationServiceImplV1(
              new RefundOrderPolicyImplV1(),
              queryService(),
              commandService());
      return cachedRefundApplicationService;
    }
  }

  public static DeleteOrderApplicationServiceV1 deleteRestoreApplicationService(
      UserQueryOutboundPortV1 userOutboundPort) {
    DeleteOrderApplicationServiceV1 local = cachedDeleteRestoreApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedDeleteRestoreApplicationService != null) {
        return cachedDeleteRestoreApplicationService;
      }

      cachedDeleteRestoreApplicationService =
          new DeleteOrderApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              policies(),
              commandService());
      return cachedDeleteRestoreApplicationService;
    }
  }

  public static GetOrderApplicationServiceV1 queryApplicationService(
      UserQueryOutboundPortV1 userOutboundPort) {
    GetOrderApplicationServiceV1 local = cachedQueryApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedQueryApplicationService != null) return cachedQueryApplicationService;

      cachedQueryApplicationService =
          new GetOrderApplicationServiceImplV1(
              queryService(),
              policies());
      return cachedQueryApplicationService;
    }
  }

  public static CancelUnpaidOrderApplicationServiceV1 cancelApplicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      InventoryEventOutboundPortV1 inventoryEventOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort) {
    CancelUnpaidOrderApplicationServiceV1 local = cachedCancelApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCancelApplicationService != null) return cachedCancelApplicationService;

      cachedCancelApplicationService =
          new CancelUnpaidOrderApplicationServiceImplV1(
              userOutboundPort,
              queryService(),
              policies(),
              commandService(),
              inventoryEventOutboundPort,
              inventoryReservationEventOutboundPort);
      return cachedCancelApplicationService;
    }
  }

  public static CheckoutOrderApplicationServiceV1 checkoutApplicationService(
      CartQueryOutboundPortV1 cartQueryOutboundPort,
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort) {
    CheckoutOrderApplicationServiceV1 local = cachedCheckoutApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedCheckoutApplicationService != null) return cachedCheckoutApplicationService;

      cachedCheckoutApplicationService =
          new CheckoutOrderApplicationServiceImplV1(
              commandService(),
              prepareCompensateApplicationService(
                  inventoryReservationOutboundPort, inventoryCommandOutboundPort),
              policies(),
              userOutboundPort,
              cartQueryOutboundPort,
              productQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort);
      return cachedCheckoutApplicationService;
    }
  }

  public static OrderApplicationServiceV2 applicationService(
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      PaymentOutboundPortV1 paymentOutboundPort,
      InventoryEventOutboundPortV1 inventoryEventOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort) {
    return applicationService(
        null,
        userOutboundPort,
        productQueryOutboundPort,
        inventoryReservationOutboundPort,
        inventoryCommandOutboundPort,
        inventoryQueryOutboundPort,
        paymentOutboundPort,
        inventoryEventOutboundPort,
        inventoryReservationEventOutboundPort,
        emojiQueryOutboundPort,
        memeEmojiQueryOutboundPort);
  }

  public static OrderApplicationServiceV2 applicationService(
      CartQueryOutboundPortV1 cartQueryOutboundPort,
      UserQueryOutboundPortV1 userOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      PaymentOutboundPortV1 paymentOutboundPort,
      InventoryEventOutboundPortV1 inventoryEventOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort) {
    OrderApplicationServiceV2 local = cachedApplicationService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedApplicationService != null) return cachedApplicationService;

      cachedApplicationService = new OrderApplicationServiceImplV2(
          prepareApplicationService(
              userOutboundPort,
              inventoryEventOutboundPort,
              inventoryReservationEventOutboundPort),
          cancelApplicationService(
              userOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort,
              inventoryQueryOutboundPort,
              inventoryEventOutboundPort,
              inventoryReservationEventOutboundPort),
          queryApplicationService(userOutboundPort),
          refundApplicationService(
              userOutboundPort, paymentOutboundPort, inventoryEventOutboundPort),
          deleteRestoreApplicationService(userOutboundPort),
          checkoutApplicationService(
              cartQueryOutboundPort,
              userOutboundPort,
              productQueryOutboundPort,
              inventoryReservationOutboundPort,
              inventoryCommandOutboundPort));
      return cachedApplicationService;
    }
  }

  private static OrderConfirmedPaymentCompletionService confirmedPaymentCompletionService(
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort,
      InventoryReservationCommandOutboundPortV1 inventoryReservationOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      InventoryCommandOutboundPortV1 inventoryCommandOutboundPort,
      ProductCommandOutboundPortV1 productCommandOutboundPort,
      InventoryEventOutboundPortV1 inventoryEventOutboundPort,
      InventoryReservationEventOutboundPortV1 inventoryReservationEventOutboundPort) {
    return new OrderConfirmedPaymentCompletionService(
        queryService(),
        commandService(),
        inventoryReservationQueryOutboundPort,
        inventoryReservationOutboundPort,
        inventoryQueryOutboundPort,
        inventoryCommandOutboundPort,
        productCommandOutboundPort,
        inventoryEventOutboundPort,
        inventoryReservationEventOutboundPort);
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

  private static OrderEventDdbAdapterV1 orderEventDdbAdapter() {
    OrderEventDdbAdapterV1 local = cachedOrderEventDdbAdapter;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedOrderEventDdbAdapter != null) return cachedOrderEventDdbAdapter;

      cachedOrderEventDdbAdapter = new OrderEventDdbAdapterV1(ddbClient(), OUTBOX_ORDERS_TABLE);
      return cachedOrderEventDdbAdapter;
    }
  }

  public static RefundOrderOutboxProcessorServiceV1 refundOrderOutboxProcessorService() {
    RefundOrderOutboxProcessorServiceV1 local = cachedRefundOutboxInfraService;
    if (local != null) return local;

    synchronized (OrderWiring.class) {
      if (cachedRefundOutboxInfraService != null) return cachedRefundOutboxInfraService;

      String queueUrl = requireNonBlank("REFUND_ORDER_QUEUE_URL", REFUND_ORDER_QUEUE_URL);
      cachedRefundOutboxInfraService = new RefundOrderOutboxProcessorServiceImplV1(
          clock(), queueUrl, sqsEventPublisher(), objectMapper(), orderEventDdbAdapter());

      return cachedRefundOutboxInfraService;
    }
  }
}
