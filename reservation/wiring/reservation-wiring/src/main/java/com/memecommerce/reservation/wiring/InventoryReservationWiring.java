package com.memecommerce.reservation.wiring;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.reservation.domain.factory.InventoryReservationFactory;
import com.memecommerce.reservation.infra.export.InventoryReservationCommandOutboundPortImplV1;
import com.memecommerce.reservation.infra.export.InventoryReservationQueryOutboundPortImplV1;
import com.memecommerce.reservation.infra.outbox.InventoryReservationOutboxRepositoryV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationAtomicRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationQueryRepositoryImplV1;
import com.memecommerce.reservation.infra.repository.InventoryReservationTxnRepositoryImplV1;
import com.memecommerce.reservation.infra.service.InventoryReservationOutboxStreamProcessorServiceImplV1;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
import com.memecommerce.reservation.port.event.service.InventoryReservationOutboxStreamProcessorServiceV1;
import com.memecommerce.reservation.port.export.InventoryReservationCommandOutboundPortV1;
import com.memecommerce.reservation.port.export.InventoryReservationQueryOutboundPortV1;
import com.memecommerce.reservation.port.repository.InventoryReservationAtomicRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationQueryRepositoryV1;
import com.memecommerce.reservation.port.repository.InventoryReservationTxnRepositoryV1;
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
          .orElse("memeowhub-reservation-outbox");
  private static final String RESERVATION_OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_QUEUE_URL"))
          .orElse("reservation.outbox.fifo");

  private static volatile InventoryReservationFactory cachedInventoryReservationFactory;
  private static volatile InventoryReservationCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile InventoryReservationEventOutboundPortV1 cachedEventOutboundPort;
  private static volatile InventoryReservationOutboxStreamProcessorServiceV1 cachedStreamProcessorService;
  private static volatile InventoryReservationQueryOutboundPortV1 cachedQueryOutboundPort;
  private static volatile InventoryReservationQueryRepositoryV1 cachedInventoryReservationQueryRepository;
  private static volatile InventoryReservationAtomicRepositoryV1 cachedInventoryReservationAtomicRepository;
  private static volatile InventoryReservationTxnRepositoryV1 cachedInventoryReservationTxnRepository;
  private static volatile InventoryReservationOutboxRepositoryV1 cachedInventoryReservationOutboxRepository;
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile SqsClient cachedSqs;
  private static volatile SdkHttpClient cachedSqsHttpClient;
  private static volatile ObjectMapper cachedObjectMapper;

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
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

  private static ClientOverrideConfiguration ddbOverrideConfiguration() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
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

  public static InventoryReservationCommandOutboundPortV1 commandOutboundPort() {
    InventoryReservationCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort =
            new InventoryReservationCommandOutboundPortImplV1(
                clock(),
                inventoryReservationFactory(),
                inventoryReservationQueryRepository(),
                inventoryReservationAtomicRepository(),
                inventoryReservationTxnRepository());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static InventoryReservationQueryOutboundPortV1 queryOutboundPort() {
    InventoryReservationQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort =
            new InventoryReservationQueryOutboundPortImplV1(
                inventoryReservationQueryRepository());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static InventoryReservationOutboxStreamProcessorServiceV1 consumeProcessorService() {
    return streamProcessorService();
  }

  public static InventoryReservationOutboxStreamProcessorServiceV1 streamProcessorService() {
    InventoryReservationOutboxStreamProcessorServiceV1 local = cachedStreamProcessorService;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedStreamProcessorService == null) {
        cachedStreamProcessorService =
            new InventoryReservationOutboxStreamProcessorServiceImplV1(
                clock(),
                inventoryReservationFactory(),
                inventoryReservationQueryRepository(),
                inventoryReservationAtomicRepository(),
                inventoryReservationOutboxRepository(),
                sqsClient(),
                RESERVATION_OUTBOX_QUEUE_URL,
                objectMapper());
      }
      return cachedStreamProcessorService;
    }
  }

  private static InventoryReservationQueryRepositoryV1 inventoryReservationQueryRepository() {
    InventoryReservationQueryRepositoryV1 local = cachedInventoryReservationQueryRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationQueryRepository == null) {
        cachedInventoryReservationQueryRepository =
            new InventoryReservationQueryRepositoryImplV1(ddbClient(), ENV_TABLE);
      }
      return cachedInventoryReservationQueryRepository;
    }
  }

  private static InventoryReservationAtomicRepositoryV1 inventoryReservationAtomicRepository() {
    InventoryReservationAtomicRepositoryV1 local = cachedInventoryReservationAtomicRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationAtomicRepository == null) {
        cachedInventoryReservationAtomicRepository =
            new InventoryReservationAtomicRepositoryImplV1(ddbClient(), ENV_TABLE);
      }
      return cachedInventoryReservationAtomicRepository;
    }
  }

  private static InventoryReservationTxnRepositoryV1 inventoryReservationTxnRepository() {
    InventoryReservationTxnRepositoryV1 local = cachedInventoryReservationTxnRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationTxnRepository == null) {
        cachedInventoryReservationTxnRepository =
            new InventoryReservationTxnRepositoryImplV1(ddbClient(), ENV_TABLE);
      }
      return cachedInventoryReservationTxnRepository;
    }
  }

  private static InventoryReservationOutboxRepositoryV1 inventoryReservationOutboxRepository() {
    InventoryReservationOutboxRepositoryV1 local = cachedInventoryReservationOutboxRepository;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationWiring.class) {
      if (cachedInventoryReservationOutboxRepository == null) {
        cachedInventoryReservationOutboxRepository =
            new InventoryReservationOutboxRepositoryV1(ddbClient(), RESERVATION_OUTBOX_TABLE);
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
