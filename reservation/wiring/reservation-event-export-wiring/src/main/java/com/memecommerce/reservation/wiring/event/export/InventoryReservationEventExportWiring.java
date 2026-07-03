package com.memecommerce.reservation.wiring.event.export;

import com.memecommerce.reservation.infra.event.export.repository.InventoryReservationEventOutboxDdbAdapterV1;
import com.memecommerce.reservation.infra.event.export.service.InventoryReservationEventOutboundPortImplV1;
import com.memecommerce.reservation.port.export.event.service.InventoryReservationEventOutboundPortV1;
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

public final class InventoryReservationEventExportWiring {
  private InventoryReservationEventExportWiring(){}

  private static final String RESERVATION_OUTBOX_TABLE =
      Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_TABLE"))
          .or(() -> Optional.ofNullable(System.getenv("RESERVATION_OUTBOX_TABLE_NAME")))
          .orElse("memeowhub-reservation-outbox");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile InventoryReservationEventOutboxDdbAdapterV1 cachedOutboxAdapter;
  private static volatile InventoryReservationEventOutboundPortV1 cachedEventOutboundPort;

  public static InventoryReservationEventOutboundPortV1 eventOutboundPort() {
    InventoryReservationEventOutboundPortV1 local = cachedEventOutboundPort;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedEventOutboundPort == null) {
        cachedEventOutboundPort =
            new InventoryReservationEventOutboundPortImplV1(
                UTC_CLOCK,
                outboxAdapter());
      }
      return cachedEventOutboundPort;
    }
  }

  private static InventoryReservationEventOutboxDdbAdapterV1 outboxAdapter() {
    InventoryReservationEventOutboxDdbAdapterV1 local = cachedOutboxAdapter;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedOutboxAdapter == null) {
        cachedOutboxAdapter =
            new InventoryReservationEventOutboxDdbAdapterV1(ddbClient(), RESERVATION_OUTBOX_TABLE);
      }
      return cachedOutboxAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedDdbClient == null) {
        var builder =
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

    synchronized (InventoryReservationEventExportWiring.class) {
      if (cachedDdbHttpClient == null) {
        cachedDdbHttpClient =
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofSeconds(2))
                .socketTimeout(Duration.ofSeconds(5))
                .build();
      }
      return cachedDdbHttpClient;
    }
  }

  private static ClientOverrideConfiguration ddbOverrides() {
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
