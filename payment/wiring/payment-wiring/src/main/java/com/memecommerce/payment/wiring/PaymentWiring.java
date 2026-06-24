package com.memecommerce.payment.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.port.export.EmojiQueryOutboundPortV1;
import com.memecommerce.memeemoji.port.export.MemeEmojiQueryOutboundPortV1;
import com.memecommerce.order.port.export.OrderQueryOutboundPortV1;
import com.memecommerce.payment.app.ConfirmPaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentCompensateApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentOutboxConsumeApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentRefundOutboundPortImplV1;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.infra.export.PaymentCommandOutboundPortImplV1;
import com.memecommerce.payment.infra.export.PaymentQueryOutboundPortImplV1;
import com.memecommerce.payment.infra.repository.PaymentAtomicRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentOutboxRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentQueryRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentTxnRepositoryImplV2;
import com.memecommerce.payment.infra.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentOutboxProcessorServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentProviderGatewayServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentQueryServiceImplV1;
import com.memecommerce.payment.infra.toss.service.TossPaymentServiceImplV1;
import com.memecommerce.payment.infra.toss.service.TossPaymentsClient;
import com.memecommerce.payment.infra.validator.PaymentOutboxValidator;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.port.app.PaymentCompensateApplicationServiceV1;
import com.memecommerce.payment.port.app.PaymentEventApplicationServiceV1;
import com.memecommerce.payment.port.export.PaymentCommandOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentQueryOutboundPortV1;
import com.memecommerce.payment.port.export.PaymentRefundOutboundPortV1;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderServiceV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.platform.aws.ddb.AwsClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.core.json.JsonMapperFactory;
import com.memecommerce.platform.core.time.PlatformClocks;
import com.memecommerce.product.port.export.service.ProductQueryOutboundPortV1;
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
          .orElse("memeowhub-payments");

  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElse("memeowhub-payments-outbox");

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

  private static volatile DynamoDbEnhancedClient cachedEnh;
  private static volatile DynamoDbClient cachedDdb;
  private static volatile SqsClient cachedSqs;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile PaymentValidator cachedValidator;
  private static volatile PaymentOutboxValidator cachedPaymentOutboxValidator;
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile TossPaymentsClient cachedTossClient;
  private static volatile PaymentProviderServiceV1 cachedTossProviderService;
  private static volatile PaymentProviderGatewayServiceV1 cachedTossGateway;

  private static volatile PaymentFactory cachedPaymentFactory;
  private static volatile PaymentQueryRepositoryV1 cachedPaymentQueryRepository;
  private static volatile PaymentAtomicRepositoryV1 cachedPaymentAtomicRepository;
  private static volatile PaymentTxnRepositoryV2 cachedPaymentTxnRepository;
  private static volatile PaymentOutboxRepositoryV1 cachedPaymentOutboxRepository;

  private static volatile PaymentQueryOutboundPortV1 cachedPaymentQueryOutboundPort;
  private static volatile PaymentCommandOutboundPortV1 cachedPaymentCommandOutboundPort;
  private static volatile PaymentRefundOutboundPortV1 cachedPaymentRefundOutboundPort;

  private static volatile PaymentQueryServiceV1 cachedPaymentQueryService;
  private static volatile PaymentCommandServiceV1 cachedPaymentCommandService;
  private static volatile PaymentOutboxProcessorServiceV1 cachedPaymentOutboxProcessorService;
  private static volatile PaymentProviderGatewayServiceV1 cachedPaymentProviderGatewayService;
  private static volatile ConfirmPaymentPolicy cachedConfirmPaymentPolicy;

  private static volatile PaymentApplicationServiceV1 cachedPaymentApplicationService;
  private static volatile PaymentCompensateApplicationServiceV1 cachedPaymentCompensateApplicationService;
  private static volatile PaymentEventApplicationServiceV1 cachedPaymentEventApplicationService;

  private static Clock clock() {
    return PlatformClocks.utc();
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
      if (cachedObjectMapper == null) {
        cachedObjectMapper = JsonMapperFactory.defaultMapper();
      }
      return cachedObjectMapper;
    }
  }

  private static PaymentValidator validator(){
    PaymentValidator local = cachedValidator;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedValidator == null) {
        cachedValidator = new PaymentValidator();
      }
      return cachedValidator;
    }
  }

  private static PaymentOutboxValidator paymentOutboxValidator() {
    PaymentOutboxValidator local = cachedPaymentOutboxValidator;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentOutboxValidator == null) {
        cachedPaymentOutboxValidator = new PaymentOutboxValidator();
      }
      return cachedPaymentOutboxValidator;
    }
  }

  private static String requireNonBlank(String name, String value) {
    if (value == null || value.trim().isEmpty()) {
      throw new IllegalStateException("Missing required env: " + name);
    }
    return value.trim();
  }

  private static String normalize(String value) {
    if (value == null) return "";
    return value.trim().toLowerCase(Locale.ROOT);
  }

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

  private static PaymentProviderGatewayServiceV1 buildProviderGateway(String providerRaw) {
    String provider = normalize(providerRaw);
    switch (provider) {
      case "toss":
        return tossGateway();
      default:
        throw new IllegalStateException(
            "Unsupported PAYMENT_PROVIDER=" + providerRaw + " (supported: toss)"
        );
    }
  }

  public static PaymentFactory paymentFactory() {
    PaymentFactory local = cachedPaymentFactory;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentFactory == null) {
        cachedPaymentFactory = new PaymentFactory();
      }
      return cachedPaymentFactory;
    }
  }

  public static PaymentQueryRepositoryV1 paymentQueryRepository() {
    PaymentQueryRepositoryV1 local = cachedPaymentQueryRepository;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentQueryRepository == null) {
        cachedPaymentQueryRepository =
            new PaymentQueryRepositoryImplV1(ddb(), ENV_TABLE, validator());
      }
      return cachedPaymentQueryRepository;
    }
  }

  public static PaymentAtomicRepositoryV1 paymentAtomicRepository() {
    PaymentAtomicRepositoryV1 local = cachedPaymentAtomicRepository;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentAtomicRepository == null) {
        cachedPaymentAtomicRepository =
            new PaymentAtomicRepositoryImplV1(ddb(), ENV_TABLE, validator());
      }
      return cachedPaymentAtomicRepository;
    }
  }

  public static PaymentTxnRepositoryV2 paymentTxnRepository() {
    PaymentTxnRepositoryV2 local = cachedPaymentTxnRepository;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentTxnRepository == null) {
        cachedPaymentTxnRepository =
            new PaymentTxnRepositoryImplV2(ddb(), ENV_TABLE, ENV_OUT_BOX, validator());
      }
      return cachedPaymentTxnRepository;
    }
  }

  public static PaymentOutboxRepositoryV1 paymentOutboxRepository() {
    PaymentOutboxRepositoryV1 local = cachedPaymentOutboxRepository;
    if (local != null) return local;
      synchronized (PaymentWiring.class) {
          if (cachedPaymentOutboxRepository == null) {
            cachedPaymentOutboxRepository =
            new PaymentOutboxRepositoryImplV1(ddb(), ENV_OUT_BOX, paymentOutboxValidator());
        }
        return cachedPaymentOutboxRepository;
      }
  }

  public static PaymentQueryOutboundPortV1 paymentQueryOutboundPort() {
    PaymentQueryOutboundPortV1 local = cachedPaymentQueryOutboundPort;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentQueryOutboundPort == null) {
        cachedPaymentQueryOutboundPort =
            new PaymentQueryOutboundPortImplV1(paymentQueryRepository());
      }
      return cachedPaymentQueryOutboundPort;
    }
  }

  public static PaymentCommandOutboundPortV1 paymentCommandOutboundPort() {
    PaymentCommandOutboundPortV1 local = cachedPaymentCommandOutboundPort;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentCommandOutboundPort == null) {
        cachedPaymentCommandOutboundPort =
            new PaymentCommandOutboundPortImplV1(
                clock(),
                paymentCommandService(),
                paymentQueryRepository(),
                paymentAtomicRepository());
      }
      return cachedPaymentCommandOutboundPort;
    }
  }

  public static PaymentRefundOutboundPortV1 paymentRefundOutboundPort() {
    PaymentRefundOutboundPortV1 local = cachedPaymentRefundOutboundPort;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedPaymentRefundOutboundPort == null) {
        cachedPaymentRefundOutboundPort =
            new PaymentRefundOutboundPortImplV1(
                clock(), paymentProviderGatewayService(), paymentCommandService());
      }
      return cachedPaymentRefundOutboundPort;
    }
  }

  public static PaymentCommandServiceV1 paymentCommandService() {
    PaymentCommandServiceV1 local = cachedPaymentCommandService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentCommandService == null) {
        cachedPaymentCommandService =
            new PaymentCommandServiceImplV1(
                clock(),
                paymentFactory(),
                paymentAtomicRepository(),
                paymentQueryRepository(),
                paymentTxnRepository());
      }
      return cachedPaymentCommandService;
    }
  }

  public static PaymentQueryServiceV1 paymentQueryService() {
    PaymentQueryServiceV1 local = cachedPaymentQueryService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentQueryService == null) {
        cachedPaymentQueryService =
            new PaymentQueryServiceImplV1(paymentQueryRepository());
      }
      return cachedPaymentQueryService;
    }
  }

  public static PaymentProviderGatewayServiceV1 paymentProviderGatewayService() {
    PaymentProviderGatewayServiceV1 local = cachedPaymentProviderGatewayService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentProviderGatewayService == null) {
        cachedPaymentProviderGatewayService = buildProviderGateway(ENV_PROVIDER);
      }
      return cachedPaymentProviderGatewayService;
    }
  }

  public static PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService() {
    PaymentOutboxProcessorServiceV1 local = cachedPaymentOutboxProcessorService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentOutboxProcessorService == null) {
          String queueUrl = requireNonBlank("PAYMENT_OUTBOX_QUEUE_URL", PAYMENT_OUTBOX_QUEUE_URL);
          cachedPaymentOutboxProcessorService =
            new PaymentOutboxProcessorServiceImplV1(
                clock(),
                paymentOutboxRepository(),
                sqsEventPublisher(),
                queueUrl);
      }
      return cachedPaymentOutboxProcessorService;
    }
  }

  private static ConfirmPaymentPolicy confirmPaymentPolicy() {
    ConfirmPaymentPolicy local = cachedConfirmPaymentPolicy;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedConfirmPaymentPolicy == null) {
        cachedConfirmPaymentPolicy = new ConfirmPaymentPolicyImplV1();
      }
      return cachedConfirmPaymentPolicy;
    }
  }

  private static PaymentCompensateApplicationServiceV1 paymentCompensateApplicationService() {
    PaymentCompensateApplicationServiceV1 local = cachedPaymentCompensateApplicationService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentCompensateApplicationService == null) {
        cachedPaymentCompensateApplicationService =
            new PaymentCompensateApplicationServiceImplV1(paymentProviderGatewayService());
      }
      return cachedPaymentCompensateApplicationService;
    }
  }

  public static PaymentApplicationServiceV1 paymentApplicationService(
      OrderQueryOutboundPortV1 orderQueryOutboundPort,
      ProductQueryOutboundPortV1 productQueryOutboundPort,
      InventoryReservationQueryOutboundPortV1 inventoryReservationQueryOutboundPort,
      EmojiQueryOutboundPortV1 emojiQueryOutboundPort,
      MemeEmojiQueryOutboundPortV1 memeEmojiQueryOutboundPort) {

    PaymentApplicationServiceV1 local = cachedPaymentApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedPaymentApplicationService == null) {
        cachedPaymentApplicationService =
            new ConfirmPaymentApplicationServiceImplV1(
                confirmPaymentPolicy(),
                paymentCommandService(),
                paymentProviderGatewayService(),
                paymentCompensateApplicationService(),
                productQueryOutboundPort,
                orderQueryOutboundPort,
                inventoryReservationQueryOutboundPort,
                emojiQueryOutboundPort,
                memeEmojiQueryOutboundPort);
      }
      return cachedPaymentApplicationService;
    }
  }

  public static PaymentEventApplicationServiceV1 paymentEventApplicationService() {

    PaymentEventApplicationServiceV1 local = cachedPaymentEventApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedPaymentEventApplicationService == null) {
        cachedPaymentEventApplicationService =
            new PaymentOutboxConsumeApplicationServiceImplV1(
                paymentCommandService(),
                paymentOutboxProcessorService());
      }
      return cachedPaymentEventApplicationService;
    }
  }
}
