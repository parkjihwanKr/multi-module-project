package com.memecommerce.inventory.wiring.event.export;

import com.memecommerce.event.infra.export.event.repository.InventoryOutboxOutboundAdapterV1;
import com.memecommerce.event.infra.export.event.service.InventoryEventOutboundPortImplV1;
import com.memecommerce.event.infra.export.event.validator.InventoryValidator;
import com.memecommerce.inventory.port.event.export.service.InventoryEventOutboundPortV1;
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

public class InventoryEventExportWiring {
  private InventoryEventExportWiring(){}

  private static final String INVENTORY_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE_NAME"))
          .or(() -> Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE")))
          .orElse("memeowhub-inventory-outbox");

  private static final Clock UTC_CLOCK = Clock.systemUTC();

  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile InventoryValidator cachedInventoryValidator;
  private static volatile InventoryOutboxOutboundAdapterV1 cachedInventoryOutboxOutboundAdapter;
  private static volatile InventoryEventOutboundPortV1 cachedInventoryEventOutboundPort;

  public static InventoryEventOutboundPortV1 eventOutboundPort() {
    InventoryEventOutboundPortV1 local = cachedInventoryEventOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventExportWiring.class) {
      if (cachedInventoryEventOutboundPort == null) {
        cachedInventoryEventOutboundPort =
            new InventoryEventOutboundPortImplV1(UTC_CLOCK, inventoryOutboxOutboundAdapter());
      }
      return cachedInventoryEventOutboundPort;
    }
  }

  public static InventoryOutboxOutboundAdapterV1 inventoryOutboxOutboundAdapter() {
    InventoryOutboxOutboundAdapterV1 local = cachedInventoryOutboxOutboundAdapter;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventExportWiring.class) {
      if (cachedInventoryOutboxOutboundAdapter == null) {
        cachedInventoryOutboxOutboundAdapter =
            new InventoryOutboxOutboundAdapterV1(
                dynamoDbClient(), INVENTORY_OUTBOX_TABLE, inventoryValidator());
      }
      return cachedInventoryOutboxOutboundAdapter;
    }
  }

  private static InventoryValidator inventoryValidator() {
    InventoryValidator local = cachedInventoryValidator;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventExportWiring.class) {
      if (cachedInventoryValidator == null) {
        cachedInventoryValidator = new InventoryValidator();
      }
      return cachedInventoryValidator;
    }
  }

  private static DynamoDbClient dynamoDbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (InventoryEventExportWiring.class) {
      if (cachedDdbClient == null) {
        var builder =
            DynamoDbClient.builder()
                .httpClient(httpClient())
                .credentialsProvider(DefaultCredentialsProvider.create())
                .overrideConfiguration(clientOverrideConfiguration());
        region().ifPresent(builder::region);
        cachedDdbClient = builder.build();
      }
      return cachedDdbClient;
    }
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
}
