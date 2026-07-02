package com.memecommerce.inventory.wiring.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.inventory.infra.event.service.InventoryOutboxConsumeProcessorServiceImplV1;
import com.memecommerce.inventory.infra.event.service.InventoryOutboxStreamProcessorServiceImplV1;
import com.memecommerce.inventory.port.event.service.InventoryOutboxConsumeProcessorServiceV1;
import com.memecommerce.inventory.port.event.service.InventoryOutboxStreamProcessorServiceV1;
import com.memecommerce.inventory.port.export.InventoryCommandOutboundPortV1;
import com.memecommerce.inventory.wiring.InventoryWiring;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

public final class InventoryEventWiring {
  private InventoryEventWiring() {}

  private static final String OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE")))
          .orElse("memeowhub-inventory-outbox");
  private static final String OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_QUEUE_URL"))
          .orElse("inventory.outbox.fifo");
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile SqsClient cachedSqs;
  private static volatile InventoryCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile InventoryOutboxStreamProcessorServiceV1 cachedStreamProcessorService;
  private static volatile InventoryOutboxConsumeProcessorServiceV1 cachedConsumeProcessorService;
  private static volatile ObjectMapper cachedObjectMapper;

  public static InventoryOutboxStreamProcessorServiceV1 streamProcessorService() {
    InventoryOutboxStreamProcessorServiceV1 local = cachedStreamProcessorService;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventWiring.class) {
      if (cachedStreamProcessorService == null) {
        cachedStreamProcessorService =
            new InventoryOutboxStreamProcessorServiceImplV1(
                sqsClient(), outboxQueueUrl(), objectMapper());
      }
      return cachedStreamProcessorService;
    }
  }

  public static InventoryOutboxConsumeProcessorServiceV1 consumeProcessorService() {
    InventoryOutboxConsumeProcessorServiceV1 local = cachedConsumeProcessorService;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventWiring.class) {
      if (cachedConsumeProcessorService == null) {
        cachedConsumeProcessorService =
            new InventoryOutboxConsumeProcessorServiceImplV1(
                inventoryCommandOutboundPort(), dynamoDbClient(), outboxTable());
      }
      return cachedConsumeProcessorService;
    }
  }

  public static InventoryCommandOutboundPortV1 inventoryCommandOutboundPort() {
    InventoryCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = InventoryWiring.commandOutboundPort();
      }
      return cachedCommandOutboundPort;
    }
  }

  public static DynamoDbClient dynamoDbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventWiring.class) {
      if (cachedDdbClient == null) {
        DynamoDbClientBuilder builder =
            DynamoDbClient.builder()
                .httpClient(ddbHttpClient())
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(ddbOverrides());
        region().ifPresent(builder::region);
        cachedDdbClient = builder.build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventWiring.class) {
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

  public static SqsClient sqsClient() {
    SqsClient local = cachedSqs;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventWiring.class) {
      if (cachedSqs == null) {
        SqsClientBuilder builder =
            SqsClient.builder()
                .httpClient(httpClient())
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(clientOverrideConfiguration());
        region().ifPresent(builder::region);
        cachedSqs = builder.build();
      }
      return cachedSqs;
    }
  }

  public static String outboxTable() {
    return OUTBOX_TABLE;
  }

  public static String outboxQueueUrl() {
    return OUTBOX_QUEUE_URL;
  }

  private static SdkHttpClient httpClient() {
    return UrlConnectionHttpClient.builder()
        .connectionTimeout(Duration.ofSeconds(2))
        .socketTimeout(Duration.ofSeconds(5))
        .build();
  }

  private static ClientOverrideConfiguration clientOverrideConfiguration() {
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

    synchronized (InventoryEventWiring.class) {
      if (cachedObjectMapper == null) {
        cachedObjectMapper = new ObjectMapper();
      }
      return cachedObjectMapper;
    }
  }
}
