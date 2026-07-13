package com.memecommerce.payment.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.emoji.entitlement.wiring.export.EmojiEntitlementExportWiring;
import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.memeemoji.entitlement.wiring.export.MemeEmojiEntitlementExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.payment.app.ConfirmPaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentCompensateApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentProviderGatewayServiceImplV1;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.contract.app.ConfirmPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.gateway.toss.TossPaymentGatewayPortV1;
import com.memecommerce.payment.infra.repository.PaymentAtomicRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentOutboxRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentQueryRepositoryImplV1;
import com.memecommerce.payment.infra.repository.PaymentTxnRepositoryImplV2;
import com.memecommerce.payment.infra.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentOutboxProcessorServiceImplV1;
import com.memecommerce.payment.infra.toss.client.TossPaymentsClient;
import com.memecommerce.payment.infra.toss.service.TossPaymentGatewayAdapterV1;
import com.memecommerce.payment.infra.validator.PaymentOutboxValidator;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.repository.PaymentAtomicRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentOutboxRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentQueryRepositoryV1;
import com.memecommerce.payment.port.repository.PaymentTxnRepositoryV2;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sqs.SqsClient;

public class PaymentWiring {

  private static final String ENV_PROVIDER =
      Optional.ofNullable(System.getenv("PAYMENT_PROVIDER"))
          .orElse("toss");
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElseGet(() -> Optional.ofNullable(System.getenv("PAYMENT_TABLE_NAME"))
              .orElse("memeowhub-payments"));
  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElseGet(() -> Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE_NAME"))
              .orElse("memeowhub-payments-outbox"));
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

  private static volatile SdkHttpClient cachedHttp;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SqsClient cachedSqs;
  private static volatile ObjectMapper cachedObjectMapper;
  private static volatile PaymentValidator cachedValidator;
  private static volatile PaymentOutboxValidator cachedPaymentOutboxValidator;
  private static volatile SqsEventPublisher cachedSqsPublisher;
  private static volatile TossPaymentsClient cachedTossClient;

  private static volatile PaymentFactory cachedPaymentFactory;
  private static volatile PaymentQueryRepositoryV1 cachedPaymentQueryRepository;
  private static volatile PaymentAtomicRepositoryV1 cachedPaymentAtomicRepository;
  private static volatile PaymentTxnRepositoryV2 cachedPaymentTxnRepository;
  private static volatile PaymentOutboxRepositoryV1 cachedPaymentOutboxRepository;

  private static volatile PaymentCommandServiceV1 cachedPaymentCommandService;
  private static volatile PaymentOutboxProcessorServiceV1 cachedPaymentOutboxProcessorService;
  private static volatile TossPaymentGatewayPortV1 cachedTossProviderService;
  private static volatile PaymentProviderGatewayServiceV1 cachedTossGateway;
  private static volatile PaymentProviderGatewayServiceV1 cachedPaymentProviderGatewayService;
  private static volatile ConfirmPaymentPolicy cachedConfirmPaymentPolicy;

  private static volatile PaymentApplicationServiceV1 cachedPaymentApplicationService;
  private static volatile ConfirmPaymentApplicationServiceV1 cachedConfirmPaymentApplicationService;
  private static volatile PaymentCompensateApplicationServiceImplV1
      cachedPaymentCompensateApplicationService;

  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static Region region() {
    return Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
  }

  private static SdkHttpClient httpClient() {
    SdkHttpClient local = cachedHttp;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedHttp == null) {
        cachedHttp =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(300))
                .socketTimeout(Duration.ofSeconds(3))
                .build();
      }
      return cachedHttp;
    }
  }

  public static DynamoDbClient dynamoDbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SqsClient sqs() {
    SqsClient local = cachedSqs;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedSqs == null) {
        cachedSqs =
            SqsClient.builder()
                .region(region())
                .httpClient(httpClient())
                .overrideConfiguration(
                    ClientOverrideConfiguration.builder()
                        .apiCallAttemptTimeout(Duration.ofSeconds(2))
                        .apiCallTimeout(Duration.ofSeconds(8))
                        .retryPolicy(RetryPolicy.defaultRetryPolicy())
                        .build())
                .build();
      }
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

  private static PaymentValidator validator() {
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
        cachedSqsPublisher = new SqsEventPublisher(sqs(), objectMapper());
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
        cachedTossClient = new TossPaymentsClient(ENV_TOSS_BASE_URL, secretKey, Duration.ofSeconds(8));
      }
      return cachedTossClient;
    }
  }

  private static TossPaymentGatewayPortV1 tossProviderService() {
    TossPaymentGatewayPortV1 local = cachedTossProviderService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedTossProviderService == null) {
        cachedTossProviderService = new TossPaymentGatewayAdapterV1(tossClient());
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
    return switch (provider) {
      case "toss" -> tossGateway();
      default -> throw new IllegalStateException(
          "Unsupported PAYMENT_PROVIDER=" + providerRaw + " (supported: toss)");
    };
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
            new PaymentQueryRepositoryImplV1(dynamoDbClient(), ENV_TABLE, validator());
      }
      return cachedPaymentQueryRepository;
    }
  }

  public static PaymentAtomicRepositoryV1 paymentAtomicRepository(DynamoDbClient dynamoDbClient) {
    PaymentAtomicRepositoryV1 local = cachedPaymentAtomicRepository;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentAtomicRepository == null) {
        cachedPaymentAtomicRepository =
            new PaymentAtomicRepositoryImplV1(dynamoDbClient, ENV_TABLE, validator());
      }
      return cachedPaymentAtomicRepository;
    }
  }

  public static PaymentTxnRepositoryV2 paymentTxnRepository(DynamoDbClient dynamoDbClient) {
    PaymentTxnRepositoryV2 local = cachedPaymentTxnRepository;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentTxnRepository == null) {
        cachedPaymentTxnRepository =
            new PaymentTxnRepositoryImplV2(dynamoDbClient, ENV_TABLE, ENV_OUT_BOX, validator());
      }
      return cachedPaymentTxnRepository;
    }
  }

  public static PaymentOutboxRepositoryV1 paymentOutboxRepository(DynamoDbClient dynamoDbClient) {
    PaymentOutboxRepositoryV1 local = cachedPaymentOutboxRepository;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentOutboxRepository == null) {
        cachedPaymentOutboxRepository =
            new PaymentOutboxRepositoryImplV1(dynamoDbClient, ENV_OUT_BOX, paymentOutboxValidator());
      }
      return cachedPaymentOutboxRepository;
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
                paymentAtomicRepository(dynamoDbClient()),
                paymentTxnRepository(dynamoDbClient()));
      }
      return cachedPaymentCommandService;
    }
  }

  public static PaymentCommandServiceV1 paymentCommandService(DynamoDbClient dynamoDbClient) {
    return new PaymentCommandServiceImplV1(
                clock(),
                paymentFactory(),
                paymentAtomicRepository(dynamoDbClient),
                paymentTxnRepository(dynamoDbClient));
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
                paymentOutboxRepository(dynamoDbClient()),
                sqsEventPublisher(),
                queueUrl);
      }
      return cachedPaymentOutboxProcessorService;
    }
  }

  public static PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService(DynamoDbClient dynamoDbClient) {
    String queueUrl = requireNonBlank("PAYMENT_OUTBOX_QUEUE_URL", PAYMENT_OUTBOX_QUEUE_URL);
    return new PaymentOutboxProcessorServiceImplV1(
                clock(),
                paymentOutboxRepository(dynamoDbClient),
                sqsEventPublisher(),
                queueUrl);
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

  private static PaymentCompensateApplicationServiceImplV1 paymentCompensateApplicationService() {
    PaymentCompensateApplicationServiceImplV1 local =
        cachedPaymentCompensateApplicationService;
    if (local != null) return local;
    synchronized (PaymentWiring.class) {
      if (cachedPaymentCompensateApplicationService == null) {
        cachedPaymentCompensateApplicationService =
            new PaymentCompensateApplicationServiceImplV1(PaymentWiring::paymentProviderGatewayService);
      }
      return cachedPaymentCompensateApplicationService;
    }
  }

  public static PaymentApplicationServiceV1 applicationService() {
    PaymentApplicationServiceV1 local = cachedPaymentApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedPaymentApplicationService == null) {
        cachedPaymentApplicationService =
            new PaymentApplicationServiceImplV1(
                confirmApplicationService());
      }
      return cachedPaymentApplicationService;
    }
  }

  public static ConfirmPaymentApplicationServiceV1 confirmApplicationService() {
    ConfirmPaymentApplicationServiceV1 local = cachedConfirmPaymentApplicationService;
    if (local != null) return local;

    synchronized (PaymentWiring.class) {
      if (cachedConfirmPaymentApplicationService == null) {
        DynamoDbClient dynamoDbClient = dynamoDbClient();
        cachedConfirmPaymentApplicationService =
            new ConfirmPaymentApplicationServiceImplV1(
                confirmPaymentPolicy(),
                paymentCommandService(),
                paymentProviderGatewayService(),
                paymentCompensateApplicationService(),
                () -> OrderExportWiring.outboundPort(dynamoDbClient),
                () -> PromotionExportWiring.outboxOutboundPort(dynamoDbClient),
                () -> InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
                () -> InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient),
                () -> EmojiEntitlementExportWiring.commandOutboundPort(dynamoDbClient),
                () -> MemeEmojiEntitlementExportWiring.outboundPort(dynamoDbClient));
      }
      return cachedConfirmPaymentApplicationService;
    }
  }
}
