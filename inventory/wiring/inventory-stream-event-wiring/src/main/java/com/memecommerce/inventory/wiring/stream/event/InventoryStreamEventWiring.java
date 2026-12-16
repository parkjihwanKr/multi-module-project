package com.memecommerce.inventory.wiring.stream.event;

import com.memecommerce.inventory.infra.stream.event.service.InventoryOutboxStreamProcessorServiceImplV1;
import com.memecommerce.inventory.port.stream.event.service.InventoryOutboxStreamProcessorServiceV1;
import com.memecommerce.platform.json.JsonMapperFactory;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.SqsClientBuilder;

public class InventoryStreamEventWiring {
  private InventoryStreamEventWiring(){}
  private static final String OUTBOX_QUEUE_URL =
      Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_QUEUE_URL"))
          .filter(value -> !value.isBlank())
          .orElseThrow(() -> new IllegalStateException("INVENTORY_OUTBOX_QUEUE_URL is required"));
  private static final LazyWiring<InventoryOutboxStreamProcessorServiceV1> cachedService =
      new LazyWiring<>(InventoryStreamEventWiring.class);

  public static InventoryOutboxStreamProcessorServiceV1 service() {
    return cachedService.get(
        () ->
            new InventoryOutboxStreamProcessorServiceImplV1(
                createSqsClient(),
                OUTBOX_QUEUE_URL,
                JsonMapperFactory.defaultMapper(),
                com.memecommerce.platform.aws.ddb.AwsDdbClients.ddbClient(),
                Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE_NAME"))
                    .or(() -> Optional.ofNullable(System.getenv("INVENTORY_OUTBOX_TABLE")))
                    .orElse("memeowhub-inventory-outbox-dev")));
  }

  private static SqsClient createSqsClient() {
    SqsClientBuilder builder =
        SqsClient.builder()
            .httpClient(httpClient())
            .credentialsProvider(DefaultCredentialsProvider.create())
            .overrideConfiguration(clientOverrideConfiguration());
    region().ifPresent(builder::region);
    return builder.build();
  }

  private static SdkHttpClient httpClient() {
    return UrlConnectionHttpClient.builder()
        .connectionTimeout(Duration.ofSeconds(2))
        .socketTimeout(Duration.ofSeconds(2))
        .build();
  }

  private static ClientOverrideConfiguration clientOverrideConfiguration() {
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

}
