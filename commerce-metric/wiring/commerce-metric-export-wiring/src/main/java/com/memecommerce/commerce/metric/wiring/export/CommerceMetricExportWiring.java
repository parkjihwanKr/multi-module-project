package com.memecommerce.commerce.metric.wiring.export;

import com.memecommerce.platform.aws.ddb.AwsDdbClients;

import com.memecommerce.commerce.metric.infra.export.repository.CommerceMetricOutboundDdbAdapterV1;
import com.memecommerce.commerce.metric.infra.export.service.CommerceMetricCommandOutboundPortImplV1;
import com.memecommerce.commerce.metric.infra.export.service.CommerceMetricQueryOutboundPortImplV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
import com.memecommerce.platform.wiring.LazyWiring;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class CommerceMetricExportWiring {
  private static final String COMMERCE_METRIC_TABLE =
      Optional.ofNullable(System.getenv("COMMERCE_METRIC_TABLE"))
          .orElse("memeowhub-commerce-metric");
  private static final Clock UTC_CLOCK = Clock.systemUTC();
  private static final LazyWiring<SdkHttpClient> cachedDdbHttpClient =
      new LazyWiring<>(CommerceMetricExportWiring.class);
  private static final LazyWiring<CommerceMetricOutboundDdbAdapterV1> cachedAdapter =
      new LazyWiring<>(CommerceMetricExportWiring.class);
  private static final LazyWiring<CommerceMetricCommandOutboundPortV1> cachedCommandOutboundPort =
      new LazyWiring<>(CommerceMetricExportWiring.class);
  private static final LazyWiring<CommerceMetricQueryOutboundPortV1> cachedQueryOutboundPort =
      new LazyWiring<>(CommerceMetricExportWiring.class);

  private CommerceMetricExportWiring() {}

  public static CommerceMetricCommandOutboundPortV1 commandOutboundPort() {
    return cachedCommandOutboundPort.get(
        () -> new CommerceMetricCommandOutboundPortImplV1(UTC_CLOCK, adapter(ddbClient())));
  }

  public static CommerceMetricCommandOutboundPortV1 commandOutboundPort(DynamoDbClient dynamoDbClient) {
    return new CommerceMetricCommandOutboundPortImplV1(
            UTC_CLOCK,
            adapter(dynamoDbClient));
  }

  public static CommerceMetricQueryOutboundPortV1 queryOutboundPort() {
    return cachedQueryOutboundPort.get(
        () -> new CommerceMetricQueryOutboundPortImplV1(adapter(ddbClient())));
  }

  public static CommerceMetricQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new CommerceMetricQueryOutboundPortImplV1(
        new CommerceMetricOutboundDdbAdapterV1(
            dynamoDbClient,
            COMMERCE_METRIC_TABLE));
  }

  private static CommerceMetricOutboundDdbAdapterV1 adapter(DynamoDbClient dynamoDbClient) {
    return cachedAdapter.get(
        () -> new CommerceMetricOutboundDdbAdapterV1(dynamoDbClient, COMMERCE_METRIC_TABLE));
  }

  private static DynamoDbClient ddbClient() {
    return AwsDdbClients.ddbClient();
  }

  private static SdkHttpClient ddbHttpClient() {
    return cachedDdbHttpClient.get(
        () ->
            UrlConnectionHttpClient.builder()
                .connectionTimeout(Duration.ofMillis(250))
                .socketTimeout(Duration.ofMillis(800))
                .build());
  }

  private static ClientOverrideConfiguration ddbOverrides() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder().numRetries(1).build())
        .build();
  }
}
