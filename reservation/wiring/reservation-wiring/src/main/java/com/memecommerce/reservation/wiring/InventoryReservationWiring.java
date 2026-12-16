package com.memecommerce.reservation.wiring;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.platform.aws.ddb.AwsDdbClients;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxRepositoryV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationAtomicRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationQueryRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationTxnRepositoryImplV1;
import com.memecommerce.reservation.infra.service.InventoryReservationExpiryServiceImplV1;
import com.memecommerce.reservation.infra.service.InventoryReservationOutboxStreamProcessorServiceImplV1;
import com.memecommerce.reservation.port.event.service.InventoryReservationOutboxStreamProcessorServiceV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
import com.memecommerce.reservation.port.service.InventoryReservationExpiryServiceV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

public final class InventoryReservationWiring {
  private InventoryReservationWiring() {}
  private static final String ENV_TABLE =
      Optional.ofNullable(System.getenv("RESERVATION_TABLE_NAME"))
          .orElse(System.getenv().getOrDefault("ENV_TABLE", "memeowhub-inventory"));
  private static final String RESERVATION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-reservations-outbox");
  private static final String RESERVATION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_QUEUE_URL"))
          .orElse("reservation.outbox.fifo");
  private static final LazyWiring<InventoryReservationFactory> cachedInventoryReservationFactory =
      new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<InventoryReservationOutboxStreamProcessorServiceV1>
      cachedStreamProcessorService = new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<InventoryReservationExpiryServiceV1> cachedExpiryService =
      new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<InventoryReservationQueryRepositoryV1>
      cachedInventoryReservationQueryRepository =
          new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<InventoryReservationAtomicRepositoryV1>
      cachedInventoryReservationAtomicRepository =
          new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<InventoryReservationTxnRepositoryV1>
      cachedInventoryReservationTxnRepository = new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<InventoryReservationOutboxRepositoryV1>
      cachedInventoryReservationOutboxRepository =
          new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<SqsClient> cachedSqs =
      new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<SdkHttpClient> cachedSqsHttpClient =
      new LazyWiring<>(InventoryReservationWiring.class);
  private static final LazyWiring<ObjectMapper> cachedObjectMapper =
      new LazyWiring<>(InventoryReservationWiring.class);

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static InventoryReservationFactory inventoryReservationFactory() {
    return cachedInventoryReservationFactory.get(() -> new InventoryReservationFactory());
  }

  public static InventoryReservationOutboxStreamProcessorServiceV1 consumeProcessorService() {
    return streamProcessorService();
  }

  public static InventoryReservationExpiryServiceV1 expiryService() {
    return cachedExpiryService.get(
        () ->
            new InventoryReservationExpiryServiceImplV1(
                inventoryReservationQueryRepository(ddbClient()),
                inventoryReservationTxnRepository(ddbClient()),
                clock(),
                Integer.parseInt(
                    System.getenv().getOrDefault("RESERVATION_EXPIRY_PAGE_SIZE", "25")),
                Integer.parseInt(
                    System.getenv().getOrDefault("RESERVATION_EXPIRY_MAX_PAGES", "10")),
                Duration.ofSeconds(
                    Long.parseLong(
                        System.getenv().getOrDefault("RESERVATION_EXPIRY_BUDGET_SECONDS", "45")))));
  }

  public static InventoryReservationOutboxStreamProcessorServiceV1 streamProcessorService() {
    return cachedStreamProcessorService.get(
        () -> {
          DynamoDbClient dynamoDbClient = ddbClient();
          return new InventoryReservationOutboxStreamProcessorServiceImplV1(
              clock(),
              inventoryReservationFactory(),
              inventoryReservationQueryRepository(dynamoDbClient),
              inventoryReservationAtomicRepository(dynamoDbClient),
              inventoryReservationOutboxRepository(dynamoDbClient),
              sqsClient(),
              RESERVATION_OUTBOX_QUEUE_URL,
              objectMapper());
        });
  }

  private static InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository(
      DynamoDbClient dynamoDbClient) {
    return cachedInventoryReservationQueryRepository.get(
        () -> new InventoryReservationQueryRepositoryImplV1(dynamoDbClient, ENV_TABLE));
  }

  private static InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository(
      DynamoDbClient dynamoDbClient) {
    return cachedInventoryReservationAtomicRepository.get(
        () -> new InventoryReservationAtomicRepositoryImplV1(dynamoDbClient, ENV_TABLE));
  }

  private static InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository(
      DynamoDbClient dynamoDbClient) {
    return cachedInventoryReservationTxnRepository.get(
        () ->
            new InventoryReservationTxnRepositoryImplV1(
                dynamoDbClient, ENV_TABLE, RESERVATION_OUTBOX_TABLE));
  }

  private static InventoryReservationOutboxRepositoryV1 inventoryReservationOutboxRepository(
      DynamoDbClient dynamoDbClient) {
    return cachedInventoryReservationOutboxRepository.get(
        () -> new InventoryReservationOutboxRepositoryV1(dynamoDbClient, RESERVATION_OUTBOX_TABLE));
  }

  private static SqsClient sqsClient() {
    return cachedSqs.get(
        () -> {
          SqsClientBuilder builder =
              SqsClient.builder()
                  .httpClient(sqsHttpClient())
                  .credentialsProvider(DefaultCredentialsProvider.create())
                  .overrideConfiguration(sqsOverrideConfiguration());
          region().ifPresent(builder::region);
          return builder.build();
        });
  }

  private static SdkHttpClient sqsHttpClient() {
    return cachedSqsHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(2))
                .socketTimeout(Duration.ofSeconds(2))
                .build());
  }

  private static ClientOverrideConfiguration sqsOverrideConfiguration() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofSeconds(3))
        .apiCallTimeout(Duration.ofSeconds(10))
        .retryPolicy(RetryPolicy.defaultRetryPolicy())
        .build();
  }

  private static Optional<Region> region() {
    String value = System.getenv("AWS_REGION");
    if (value == null || value.isBlank()) {
      value = System.getenv("AWS_DEFAULT_REGION");
    }
    return value == null || value.isBlank() ? Optional.empty() : Optional.of(Region.of(value));
  }

  private static ObjectMapper objectMapper() {
    return cachedObjectMapper.get(() -> new ObjectMapper());
  }
}
