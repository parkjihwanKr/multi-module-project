package com.memecommerce.payment.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.wiring.outbox.export.InventoryOutboxExportWiring;
import com.memecommerce.order.wiring.export.OrderExportWiring;
import com.memecommerce.payment.app.ConfirmPaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.ConfirmOrderPaymentApplicationServiceImplV1;
import com.memecommerce.payment.contract.app.ConfirmOrderPaymentApplicationServiceV1;
import com.memecommerce.payment.app.PaymentApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentCompensateApplicationServiceImplV1;
import com.memecommerce.payment.app.PaymentProviderGatewayServiceImplV1;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicy;
import com.memecommerce.payment.app.policy.ConfirmPaymentPolicyImplV1;
import com.memecommerce.payment.contract.app.ConfirmPaymentApplicationServiceV1;
import com.memecommerce.payment.contract.app.PaymentApplicationServiceV1;
import com.memecommerce.payment.domain.factory.PaymentFactory;
import com.memecommerce.payment.gateway.toss.TossPaymentGatewayPortV1;
import com.memecommerce.payment.infra.repository.PaymentAtomicDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentOutboxDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentQueryDdbAdapterV1;
import com.memecommerce.payment.infra.repository.PaymentTxnDdbAdapterV2;
import com.memecommerce.payment.infra.service.PaymentCommandServiceImplV1;
import com.memecommerce.payment.infra.service.PaymentQueryServiceImplV1;
import com.memecommerce.payment.port.service.PaymentQueryServiceV1;
import com.memecommerce.payment.infra.service.PaymentOutboxProcessorServiceImplV1;
import com.memecommerce.payment.infra.toss.client.TossPaymentsClient;
import com.memecommerce.payment.infra.toss.service.TossPaymentGatewayAdapterV1;
import com.memecommerce.payment.infra.validator.PaymentOutboxValidator;
import com.memecommerce.payment.infra.validator.PaymentValidator;
import com.memecommerce.payment.port.service.PaymentCommandServiceV1;
import com.memecommerce.payment.port.service.PaymentOutboxProcessorServiceV1;
import com.memecommerce.payment.port.service.PaymentProviderGatewayServiceV1;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.platform.aws.sqs.SqsEventPublisher;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.promotion.wiring.export.PromotionExportWiring;
import com.memecommerce.reservation.wiring.event.export.InventoryReservationEventExportWiring;
import com.memecommerce.platform.wiring.LazyWiring;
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
      Optional.ofNullable(System.getenv("PAYMENT_PROVIDER")).orElse("toss");
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("ENV_TABLE"))
          .orElseGet(
              () ->
                  Optional.ofNullable(System.getenv("PAYMENT_TABLE_NAME"))
                      .orElse("memeowhub-payments"));
  private static final String ENV_OUT_BOX =
      Optional.ofNullable(System.getenv("ENV_OUT_BOX"))
          .orElseGet(
              () ->
                  Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_TABLE_NAME"))
                      .orElse("memeowhub-payments-outbox"));
  private static final String PAYMENT_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("PAYMENT_OUTBOX_QUEUE_URL")).orElse("payments.outbox.fifo");
  private static final String ENV_TOSS_BASE_URL =
      Optional.ofNullable(System.getenv("TOSS_BASE_URL")).orElse("https://api.tosspayments.com");
  private static final String ENV_TOSS_SECRET_KEY =
      Optional.ofNullable(System.getenv("TOSS_SECRET_KEY")).orElse(null);

  private PaymentWiring() {}

  private static final LazyWiring<SdkHttpClient> cachedHttp = new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentValidator> cachedValidator =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentOutboxValidator> cachedPaymentOutboxValidator =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<SqsEventPublisher> cachedSqsPublisher =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<TossPaymentsClient> cachedTossClient =
      new LazyWiring<>(PaymentWiring.class);

  private static final LazyWiring<PaymentFactory> cachedPaymentFactory =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentQueryDdbAdapterV1> cachedPaymentQueryRepository =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentAtomicDdbAdapterV1> cachedPaymentAtomicRepository =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentTxnDdbAdapterV2> cachedPaymentTxnRepository =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentOutboxDdbAdapterV1> cachedPaymentOutboxRepository =
      new LazyWiring<>(PaymentWiring.class);

  private static final LazyWiring<PaymentCommandServiceV1> cachedPaymentCommandService =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentOutboxProcessorServiceV1>
      cachedPaymentOutboxProcessorService = new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<TossPaymentGatewayPortV1> cachedTossProviderService =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentProviderGatewayServiceV1> cachedTossGateway =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentProviderGatewayServiceV1>
      cachedPaymentProviderGatewayService = new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<ConfirmPaymentPolicy> cachedConfirmPaymentPolicy =
      new LazyWiring<>(PaymentWiring.class);

  private static final LazyWiring<PaymentApplicationServiceV1> cachedPaymentApplicationService =
      new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<ConfirmPaymentApplicationServiceV1>
      cachedConfirmPaymentApplicationService = new LazyWiring<>(PaymentWiring.class);
  private static final LazyWiring<PaymentCompensateApplicationServiceImplV1>
      cachedPaymentCompensateApplicationService = new LazyWiring<>(PaymentWiring.class);

  private static final LazyWiring<ConfirmOrderPaymentApplicationServiceV1>
      cachedOrderConfirmApplicationService = new LazyWiring<>(PaymentWiring.class);

  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static Region region() {
    return Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));
  }

  private static SdkHttpClient httpClient() {
    return cachedHttp.get(
        () ->
            UrlConnectionHttpClient.builder()
                // 타임 아웃 설정?
                .connectionTimeout(Duration.ofMillis(300))
                .socketTimeout(Duration.ofSeconds(3))
                .build());
  }

  public static DynamoDbClient dynamoDbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SqsClient sqs() {
    return com.memecommerce.platform.aws.sqs.SqsClients.sqs();
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> JsonMapperFactory.defaultMapper());
  }

  private static PaymentValidator validator() {
    return cachedValidator.get(() -> new PaymentValidator());
  }

  private static PaymentOutboxValidator paymentOutboxValidator() {
    return cachedPaymentOutboxValidator.get(() -> new PaymentOutboxValidator());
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
    return cachedSqsPublisher.get(() -> new SqsEventPublisher(sqs(), objectMapper()));
  }

  private static TossPaymentsClient tossClient() {
    return cachedTossClient.get(
        () -> {
          String secretKey = requireNonBlank("TOSS_SECRET_KEY", ENV_TOSS_SECRET_KEY);
          return new TossPaymentsClient(ENV_TOSS_BASE_URL, secretKey, Duration.ofSeconds(8));
        });
  }

  private static TossPaymentGatewayPortV1 tossProviderService() {
    return cachedTossProviderService.get(() -> new TossPaymentGatewayAdapterV1(tossClient()));
  }

  private static PaymentProviderGatewayServiceV1 tossGateway() {
    return cachedTossGateway.get(
        () -> new PaymentProviderGatewayServiceImplV1(tossProviderService()));
  }

  private static PaymentProviderGatewayServiceV1 buildProviderGateway(String providerRaw) {
    String provider = normalize(providerRaw);
    return switch (provider) {
      case "toss" -> tossGateway();
      default ->
          throw new IllegalStateException(
              "Unsupported PAYMENT_PROVIDER=" + providerRaw + " (supported: toss)");
    };
  }

  public static PaymentFactory paymentFactory() {
    return cachedPaymentFactory.get(() -> new PaymentFactory());
  }

  private static PaymentQueryDdbAdapterV1 paymentQueryDdbAdapter() {
    return cachedPaymentQueryRepository.get(
        () -> new PaymentQueryDdbAdapterV1(dynamoDbClient(), ENV_TABLE, validator()));
  }

  private static PaymentAtomicDdbAdapterV1 paymentAtomicRepository(DynamoDbClient dynamoDbClient) {
    return cachedPaymentAtomicRepository.get(
        () -> new PaymentAtomicDdbAdapterV1(dynamoDbClient, ENV_TABLE, validator()));
  }

  private static PaymentTxnDdbAdapterV2 paymentTxnRepository(DynamoDbClient dynamoDbClient) {
    return cachedPaymentTxnRepository.get(
        () -> new PaymentTxnDdbAdapterV2(dynamoDbClient, ENV_TABLE, ENV_OUT_BOX, validator()));
  }

  private static PaymentOutboxDdbAdapterV1 paymentOutboxRepository(DynamoDbClient dynamoDbClient) {
    return cachedPaymentOutboxRepository.get(
        () -> new PaymentOutboxDdbAdapterV1(dynamoDbClient, ENV_OUT_BOX, paymentOutboxValidator()));
  }

  public static PaymentCommandServiceV1 paymentCommandService() {
    return cachedPaymentCommandService.get(
        () ->
            new PaymentCommandServiceImplV1(
                clock(),
                paymentFactory(),
                paymentAtomicRepository(dynamoDbClient()),
                paymentTxnRepository(dynamoDbClient())));
  }

  public static PaymentCommandServiceV1 paymentCommandService(DynamoDbClient dynamoDbClient) {
    return new PaymentCommandServiceImplV1(
        clock(),
        paymentFactory(),
        paymentAtomicRepository(dynamoDbClient),
        paymentTxnRepository(dynamoDbClient));
  }

  public static PaymentProviderGatewayServiceV1 paymentProviderGatewayService() {
    return cachedPaymentProviderGatewayService.get(() -> buildProviderGateway(ENV_PROVIDER));
  }

  public static PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService() {
    return cachedPaymentOutboxProcessorService.get(
        () -> {
          String queueUrl = requireNonBlank("PAYMENT_OUTBOX_QUEUE_URL", PAYMENT_OUTBOX_QUEUE_URL);
          return new PaymentOutboxProcessorServiceImplV1(
              clock(),
              paymentOutboxRepository(dynamoDbClient()),
              sqsEventPublisher(),
              queueUrl,
              retryAdapter(dynamoDbClient()));
        });
  }

  public static PaymentOutboxProcessorServiceV1 paymentOutboxProcessorService(
      DynamoDbClient dynamoDbClient) {
    String queueUrl = requireNonBlank("PAYMENT_OUTBOX_QUEUE_URL", PAYMENT_OUTBOX_QUEUE_URL);
    return new PaymentOutboxProcessorServiceImplV1(
        clock(), paymentOutboxRepository(dynamoDbClient), sqsEventPublisher(), queueUrl, retryAdapter(dynamoDbClient));
  }

  private static ConfirmPaymentPolicy confirmPaymentPolicy() {
    return cachedConfirmPaymentPolicy.get(() -> new ConfirmPaymentPolicyImplV1());
  }

  private static PaymentCompensateApplicationServiceImplV1 paymentCompensateApplicationService() {
    return cachedPaymentCompensateApplicationService.get(
        () ->
            new PaymentCompensateApplicationServiceImplV1(
                PaymentWiring::paymentProviderGatewayService));
  }

  public static PaymentApplicationServiceV1 applicationService() {
    return cachedPaymentApplicationService.get(
        () -> new PaymentApplicationServiceImplV1(confirmApplicationService()));
  }

  public static ConfirmPaymentApplicationServiceV1 confirmApplicationService() {
    return cachedConfirmPaymentApplicationService.get(
        () -> {
          DynamoDbClient dynamoDbClient = dynamoDbClient();
          return new ConfirmPaymentApplicationServiceImplV1(
              confirmPaymentPolicy(),
              paymentCommandService(),
              paymentProviderGatewayService(),
              paymentCompensateApplicationService(),
              () -> OrderExportWiring.outboundPort(dynamoDbClient),
              () -> PromotionExportWiring.outboxOutboundPort(dynamoDbClient),
              () -> InventoryOutboxExportWiring.outboundPort(dynamoDbClient),
              () -> InventoryReservationEventExportWiring.eventOutboundPort(dynamoDbClient),
              orderConfirmApplicationService());
        });
  }

  public static ConfirmOrderPaymentApplicationServiceV1 orderConfirmApplicationService() {
    return cachedOrderConfirmApplicationService.get(
        () ->
            new ConfirmOrderPaymentApplicationServiceImplV1(
                confirmPaymentPolicy(),
                paymentCommandService(),
                paymentProviderGatewayService(),
                () -> OrderExportWiring.outboundPort(dynamoDbClient()),
                new com.memecommerce.payment.infra.service.PaymentConfirmationRetryServiceImplV1(
                    retryAdapter(dynamoDbClient()), clock()),
                Optional.ofNullable(System.getenv("PAYMENT_STORAGE_SCOPE")).orElse("GENERAL")));
  }

  public static PaymentQueryServiceV1 paymentQueryService() {
    return new PaymentQueryServiceImplV1(paymentQueryDdbAdapter());
  }
  private static com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter retryAdapter(DynamoDbClient ddb) {
    return new com.memecommerce.platform.aws.ddb.retry.RetryTaskDdbAdapter(ddb,
        requireNonBlank("PAYMENT_RETRY_TABLE", System.getenv("PAYMENT_RETRY_TABLE")), clock(), 8);
  }
}