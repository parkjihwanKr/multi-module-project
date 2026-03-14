package com.memecommerce.payment.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.common.infra.aws.AwsClients;
import com.memecommerce.inventory.port.export.InventoryQueryOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.payment.app.service.PaymentApplicationServiceImplV1;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.export.PaymentCommandOutboundPortImplV1;
import com.memecommerce.payment.infra.export.PaymentQueryOutboundPortImplV1;
import com.memecommerce.payment.infra.repository.PaymentAtomicRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentCrudRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentOutboxRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentTxnRepositoryImplV2;
import com.memecommerce.payment.infra.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentOutboxProcessorServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentQueryServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentProviderGatewayServiceImplV1;
import com.memecommerce.payment.infra.toss.service.TossPaymentServiceImplV1;
import com.memecommerce.payment.infra.toss.service.TossPaymentsClient;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentCrudRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.platform.adapters.core.json.JsonMapperFactory;
import com.memecommerce.platform.adapters.sqs.SqsEventPublisher;
import com.memecommerce.product.port.export.ProductQueryOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sqs.SqsClient;

public class PaymentWiring {

  private static final String ENV_PROVIDER =
      Optional.ofNullable(System.getenv("PAYMENT_PROVIDER"))
          .orElse("toss");

  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElse("memecommerce-payments");

  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElse("memecommerce-payments-outbox");

  private static final String PAYMENT_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_QUEUE_URL"))
          .orElse("payments.outbox.fifo");

  private static final String ENV_TOSS_BASE_URL =
      Optional.ofNullable(System.getenv("TOSS_BASE_URL"))
          .orElse("https://api.tosspayments.com");

  private static final String ENV_TOSS_SECRET_KEY =
      Optional.ofNullable(System.getenv("TOSS_SECRET_KEY"))
          .orElse(null);

  private PaymentWiring() {}

  private static volatile Clock cachedClock;
  private static volatile DynamoDbEnhancedClient cachedEnh;
  private static volatile DynamoDbClient cachedDdb;
  private static volatile SqsClient cachedSqs;
  private static volatile ObjectMapper cachedObjectMapper;

  private static Clock clock() {
    Clock local = cachedClock;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedClock == null) cachedClock = Clock.systemUTC();
      return cachedClock;
    }
  }

  private static DynamoDbEnhancedClient enh() {
    DynamoDbEnhancedClient local = cachedEnh;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedEnh == null) cachedEnh = AwsClients.ENH;
      return cachedEnh;
    }
  }

  private static DynamoDbClient ddb() {
    DynamoDbClient local = cachedDdb;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedDdb == null) cachedDdb = AwsClients.DDB;
      return cachedDdb;
    }
  }

  private static SqsClient sqs() {
    SqsClient local = cachedSqs;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedSqs == null) cachedSqs = SqsClient.builder().build();
      return cachedSqs;
    }
  }

  private static ObjectMapper objectMapper() {
    ObjectMapper local = cachedObjectMapper;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedObjectMapper == null) cachedObjectMapper = JsonMapperFactory.defaultMapper();
      return cachedObjectMapper;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile PaymentFactory paymentFactory;
  private static volatile PaymentQueryServiceV1 paymentQueryService;
  private static volatile PaymentCommandServiceV1 paymentCommandService;
  private static volatile PaymentQueryOutboundPortV1 paymentQueryOutboundPort;
  private static volatile PaymentCommandOutboundPortV1 paymentCommandOutboundPort;
  private static volatile PaymentProviderGatewayServiceV1 paymentProviderGatewayService;
  private static volatile PaymentApplicationServiceV1 paymentApplicationService;
  private static volatile PaymentEventApplicationServiceV1 paymentEventApplicationService;
  private static volatile PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService;
  private static volatile PaymentCrudRepositoryV1 paymentCrudRepository;
  private static volatile PaymentAtomicRepositoryV1 paymentAtomicRepository;
  private static volatile PaymentTxnRepositoryV2 paymentTxnRepository;
  private static volatile PaymentOutboxRepositoryV1 paymentOutboxRepository;

  // ===== Toss provider singletons (new) =====
  private static volatile TossPaymentsClient cachedTossClient;
  private static volatile PaymentProviderServiceV1 cachedTossProviderService;
  private static volatile PaymentProviderGatewayServiceV1 cachedTossGateway;

  private static SqsEventPublisher sqsEventPublisher() {
    SqsEventPublisher local = cachedSqsPublisher;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedSqsPublisher == null) {
        cachedSqsPublisher = new SqsEventPublisher(objectMapper());
      }
      return cachedSqsPublisher;
    }
  }

  private static TossPaymentsClient tossClient() {
    TossPaymentsClient local = cachedTossClient;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedTossClient == null) {
        String secretKey = requireNonBlank("TOSS_SECRET_KEY", ENV_TOSS_SECRET_KEY);
        cachedTossClient = new TossPaymentsClient(
            ENV_TOSS_BASE_URL,
            secretKey,
            Duration.ofSeconds(8)
        );
      }
      return cachedTossClient;
    }
  }

  private static PaymentProviderServiceV1 tossProviderService() {
    PaymentProviderServiceV1 local = cachedTossProviderService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedTossProviderService == null) {
        cachedTossProviderService = new TossPaymentServiceImplV1(tossClient());
      }
      return cachedTossProviderService;
    }
  }

  private static PaymentProviderGatewayServiceV1 tossGateway() {
    PaymentProviderGatewayServiceV1 local = cachedTossGateway;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedTossGateway == null) {
        cachedTossGateway = new PaymentProviderGatewayServiceImplV1(tossProviderService());
      }
      return cachedTossGateway;
    }
  }

  public static PaymentFactory paymentFactory() {
    PaymentFactory local = paymentFactory;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentFactory == null) {
        paymentFactory = new PaymentFactory(clock());
      }
      return paymentFactory;
    }
  }

  public static PaymentCrudRepositoryV1 paymentCrudRepository() {
    PaymentCrudRepositoryV1 local = paymentCrudRepository;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentCrudRepository == null) {
        paymentCrudRepository = new PaymentCrudRepositoryImplV1(enh(), ENV_TABLE);
      }
      return paymentCrudRepository;
    }
  }

  public static PaymentAtomicRepositoryV1 paymentAtomicRepository() {
    PaymentAtomicRepositoryV1 local = paymentAtomicRepository;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentAtomicRepository == null) {
        paymentAtomicRepository = new PaymentAtomicRepositoryImplV1(ddb(), ENV_TABLE);
      }
      return paymentAtomicRepository;
    }
  }

  public static PaymentTxnRepositoryV2 paymentTxnRepository() {
    PaymentTxnRepositoryV2 local = paymentTxnRepository;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentTxnRepository == null) {
        paymentTxnRepository = new PaymentTxnRepositoryImplV2(ddb(), ENV_TABLE, ENV_OUT_BOX);
      }
      return paymentTxnRepository;
    }
  }

  public static PaymentOutboxRepositoryV1 paymentOutboxRepository() {
    PaymentOutboxRepositoryV1 local = paymentOutboxRepository;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentOutboxRepository == null) {
        paymentOutboxRepository = new PaymentOutboxRepositoryImplV1(enh(), ENV_OUT_BOX, clock());
      }
      return paymentOutboxRepository;
    }
  }

  public static PaymentQueryOutboundPortV1 paymentQueryOutboundPort() {
    PaymentQueryOutboundPortV1 local = paymentQueryOutboundPort;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentQueryOutboundPort == null) {
        paymentQueryOutboundPort =
            new PaymentQueryOutboundPortImplV1(
                clock(), paymentCrudRepository(), paymentAtomicRepository());
      }
      return paymentQueryOutboundPort;
    }
  }

  public static PaymentProviderGatewayServiceV1 paymentProviderGatewayService() {
    PaymentProviderGatewayServiceV1 local = paymentProviderGatewayService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentProviderGatewayService == null) {
        paymentProviderGatewayService = buildCommandServiceByProvider(ENV_PROVIDER);
      }
      return paymentProviderGatewayService;
    }
  }

  public static PaymentCommandOutboundPortV1 paymentCommandOutboundPort() {
    PaymentCommandOutboundPortV1 local = paymentCommandOutboundPort;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentCommandOutboundPort == null) {
        paymentCommandOutboundPort =
            new PaymentCommandOutboundPortImplV1(
                clock(), paymentProviderGatewayService(), paymentTxnRepository());
      }
      return paymentCommandOutboundPort;
    }
  }

  public static PaymentQueryServiceV1 paymentQueryService() {
    PaymentQueryServiceV1 local = paymentQueryService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentQueryService == null) {
        paymentQueryService =
            new PaymentQueryServiceImplV1(paymentFactory(), paymentCrudRepository());
      }
      return paymentQueryService;
    }
  }

  public static PaymentCommandServiceV1 paymentCommandService() {
    PaymentCommandServiceV1 local = paymentCommandService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentCommandService == null) {
        paymentCommandService =
            new PaymentCommandServiceImplV1(paymentFactory(), paymentTxnRepository());
      }
      return paymentCommandService;
    }
  }

  public static PaymentApplicationServiceV1 paymentApplicationService(
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      OrderQueryOutboundPortV1 orderQueryOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort) {

    PaymentApplicationServiceV1 local = paymentApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentApplicationService == null) {
        paymentApplicationService =
            new PaymentApplicationServiceImplV1(
                paymentQueryService(),
                paymentCommandService(),
                paymentProviderGatewayService(),
                paymentOutboxProcessorService(),
                productQueryOutboundPort,
                orderQueryOutboundPort,
                inventoryQueryOutboundPort,
                inventoryReservationQueryOutboundPort);
      }
      return paymentApplicationService;
    }
  }

  public static PaymentEventApplicationServiceV1 paymentEventApplicationService(
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      OrderQueryOutboundPortV1 orderQueryOutboundPort,
      InventoryQueryOutboundPortV1 inventoryQueryOutboundPort,
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort) {

    PaymentEventApplicationServiceV1 local = paymentEventApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentEventApplicationService == null) {
        paymentEventApplicationService =
            new PaymentApplicationServiceImplV1(
                paymentQueryService(),
                paymentCommandService(),
                paymentProviderGatewayService(),
                paymentOutboxProcessorService(),
                productQueryOutboundPort,
                orderQueryOutboundPort,
                inventoryQueryOutboundPort,
                inventoryReservationQueryOutboundPort);
      }
      return paymentEventApplicationService;
    }
  }

  public static PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService() {
    PaymentOutboxProcessorServiceV1 local = paymentOutboxProcessorService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (paymentOutboxProcessorService == null) {
        String queueUrl = requireNonBlank("PAYMENT_OUTBOX_QUEUE_URL", PAYMENT_OUTBOX_QUEUE_URL);

        paymentOutboxProcessorService =
            new PaymentOutboxProcessorServiceImplV1(
                paymentOutboxRepository(),
                sqsEventPublisher(), queueUrl);
      }
      return paymentOutboxProcessorService;
    }
  }

  private static PaymentProviderGatewayServiceV1 buildCommandServiceByProvider(String providerRaw) {
    String p = normalize(providerRaw);

    switch (p) {
      case "toss":
        return tossGateway();
      default:
        throw new IllegalStateException(
            "Unsupported PAYMENT_PROVIDER=" + providerRaw + " (supported: toss)"
        );
    }
  }

  private static String normalize(String v) {
    if (v == null) return "";
    return v.trim().toLowerCase(Locale.ROOT);
  }
}
