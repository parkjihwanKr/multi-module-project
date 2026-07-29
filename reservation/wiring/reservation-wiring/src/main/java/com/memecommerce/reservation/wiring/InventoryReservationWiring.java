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
  private static volatile InventoryReservationFactory cachedInventoryReservationFactory;
  private static volatile InventoryReservationCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile InventoryReservationOutboxStreamProcessorServiceV1 cachedStreamProcessorService;
  private static volatile InventoryReservationExpiryServiceV1 cachedExpiryService;
  private static volatile InventoryReservationQueryRepositoryV1 cachedInventoryReservationQueryRepository;
  private static volatile InventoryReservationAtomicRepositoryV1 cachedInventoryReservationAtomicRepository;
  private static volatile InventoryReservationTxnRepositoryV1 cachedInventoryReservationTxnRepository;
  private static volatile InventoryReservationOutboxRepositoryV1 cachedInventoryReservationOutboxRepository;
  private static volatile SqsClient cachedSqs;
  private static volatile SdkHttpClient cachedSqsHttpClient;
  private static volatile ObjectMapper cachedObjectMapper;

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static Clock clock() {
    return UTC_CLOCK;
  }

  private static InventoryReservationFactory inventoryReservationFactory() {
    InventoryReservationFactory local = cachedInventoryReservationFactory;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationFactory == null) {
        cachedInventoryReservationFactory = new InventoryReservationFactory();
      }
      return cachedInventoryReservationFactory;
    }
  }

  public static InventoryReservationOutboxStreamProcessorServiceV1 consumeProcessorService() {
    return streamProcessorService();
  }

  public static InventoryReservationExpiryServiceV1 expiryService() {
    InventoryReservationExpiryServiceV1 local = cachedExpiryService;
    if (local != null) return local;
    synchronized (InventoryReservationWiring.class) {
      if (cachedExpiryService == null) {
        cachedExpiryService = new InventoryReservationExpiryServiceImplV1(
            inventoryReservationQueryRepository(ddbClient()),
            inventoryReservationTxnRepository(ddbClient()),
            clock());
      }
      return cachedExpiryService;
    }
  }

  public static InventoryReservationOutboxStreamProcessorServiceV1 streamProcessorService() {
    InventoryReservationOutboxStreamProcessorServiceV1 local = cachedStreamProcessorService;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedStreamProcessorService == null) {
        DynamoDbClient dynamoDbClient = ddbClient();
        cachedStreamProcessorService =
            new InventoryReservationOutboxStreamProcessorServiceImplV1(
                clock(),
                inventoryReservationFactory(),
                inventoryReservationQueryRepository(dynamoDbClient),
                inventoryReservationAtomicRepository(dynamoDbClient),
                inventoryReservationOutboxRepository(dynamoDbClient),
                sqsClient(),
                RESERVATION_OUTBOX_QUEUE_URL,
                objectMapper());
      }
      return cachedStreamProcessorService;
    }
  }

  private static InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository(
      DynamoDbClient dynamoDbClient) {
    InventoryReservationQueryRepositoryV1 local = cachedInventoryReservationQueryRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationQueryRepository == null) {
        cachedInventoryReservationQueryRepository =
            new InventoryReservationQueryRepositoryImplV1(dynamoDbClient, ENV_TABLE);
      }
      return cachedInventoryReservationQueryRepository;
    }
  }

  private static InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository(DynamoDbClient dynamoDbClient) {
    InventoryReservationAtomicRepositoryV1 local = cachedInventoryReservationAtomicRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationAtomicRepository == null) {
        cachedInventoryReservationAtomicRepository =
            new InventoryReservationAtomicRepositoryImplV1(dynamoDbClient, ENV_TABLE);
      }
      return cachedInventoryReservationAtomicRepository;
    }
  }

  private static InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository(DynamoDbClient dynamoDbClient) {
    InventoryReservationTxnRepositoryV1 local = cachedInventoryReservationTxnRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationTxnRepository == null) {
        cachedInventoryReservationTxnRepository =
            new InventoryReservationTxnRepositoryImplV1(
                dynamoDbClient, ENV_TABLE, RESERVATION_OUTBOX_TABLE);
      }
      return cachedInventoryReservationTxnRepository;
    }
  }

  private static InventoryReservationOutboxRepositoryV1 inventoryReservationOutboxRepository(DynamoDbClient dynamoDbClient) {
    InventoryReservationOutboxRepositoryV1 local = cachedInventoryReservationOutboxRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationOutboxRepository == null) {
        cachedInventoryReservationOutboxRepository =
            new InventoryReservationOutboxRepositoryV1(dynamoDbClient, RESERVATION_OUTBOX_TABLE);
      }
      return cachedInventoryReservationOutboxRepository;
    }
  }

  private static SqsClient sqsClient() {
    SqsClient local = cachedSqs;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedSqs == null) {
        SqsClientBuilder builder =
            SqsClient.builder()
                .httpClient(sqsHttpClient())
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(sqsOverrideConfiguration());
        region().ifPresent(builder::region);
        cachedSqs = builder.build();
      }
      return cachedSqs;
    }
  }

  private static SdkHttpClient sqsHttpClient() {
    SdkHttpClient local = cachedSqsHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedSqsHttpClient == null) {
        cachedSqsHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(2))
                .socketTimeout(Duration.ofSeconds(5))
                .build();
      }
      return cachedSqsHttpClient;
    }
  }

  private static ClientOverrideConfiguration sqsOverrideConfiguration() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofSeconds(3))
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
    ObjectMapper local = cachedObjectMapper;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = new ObjectMapper();
      }
      return cachedObjectMapper;
    }
  }
}
