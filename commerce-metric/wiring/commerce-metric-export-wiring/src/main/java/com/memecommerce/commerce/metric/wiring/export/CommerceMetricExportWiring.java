package com.memecommerce.commerce.metric.wiring.export;

import com.memecommerce.commerce.metric.infra.export.repository.CommerceMetricOutboundDdbAdapterV1;
import com.memecommerce.commerce.metric.infra.export.service.CommerceMetricCommandOutboundPortImplV1;
import com.memecommerce.commerce.metric.infra.export.service.CommerceMetricQueryOutboundPortImplV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricCommandOutboundPortV1;
import com.memecommerce.commerce.metric.port.export.service.CommerceMetricQueryOutboundPortV1;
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
  private static volatile DynamoDbClient cachedDdbClient;
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile CommerceMetricOutboundDdbAdapterV1 cachedAdapter;
  private static volatile CommerceMetricCommandOutboundPortV1 cachedCommandOutboundPort;
  private static volatile CommerceMetricQueryOutboundPortV1 cachedQueryOutboundPort;

  private CommerceMetricExportWiring() {}

  public static CommerceMetricCommandOutboundPortV1 commandOutboundPort() {
    CommerceMetricCommandOutboundPortV1 local = cachedCommandOutboundPort;
    if (local != null) return local;

    synchronized (CommerceMetricExportWiring.class) {
      if (cachedCommandOutboundPort == null) {
        cachedCommandOutboundPort = new CommerceMetricCommandOutboundPortImplV1(
            UTC_CLOCK,
            adapter());
      }
      return cachedCommandOutboundPort;
    }
  }

  public static CommerceMetricQueryOutboundPortV1 queryOutboundPort() {
    CommerceMetricQueryOutboundPortV1 local = cachedQueryOutboundPort;
    if (local != null) return local;

    synchronized (CommerceMetricExportWiring.class) {
      if (cachedQueryOutboundPort == null) {
        cachedQueryOutboundPort = new CommerceMetricQueryOutboundPortImplV1(adapter());
      }
      return cachedQueryOutboundPort;
    }
  }

  public static CommerceMetricQueryOutboundPortV1 queryOutboundPort(DynamoDbClient dynamoDbClient) {
    return new CommerceMetricQueryOutboundPortImplV1(
        new CommerceMetricOutboundDdbAdapterV1(
            dynamoDbClient,
            COMMERCE_METRIC_TABLE));
  }

  private static CommerceMetricOutboundDdbAdapterV1 adapter() {
    CommerceMetricOutboundDdbAdapterV1 local = cachedAdapter;
    if (local != null) return local;

    synchronized (CommerceMetricExportWiring.class) {
      if (cachedAdapter == null) {
        cachedAdapter = new CommerceMetricOutboundDdbAdapterV1(
            ddbClient(),
            COMMERCE_METRIC_TABLE);
      }
      return cachedAdapter;
    }
  }

  private static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (CommerceMetricExportWiring.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2")))
                .httpClient(ddbHttpClient())
                .overrideConfiguration(ddbOverrides())
                .build();
      }
      return cachedDdbClient;
    }
  }

  private static SdkHttpClient ddbHttpClient() {
    SdkHttpClient local = cachedDdbHttpClient;
    if (local != null) {
      return local;
    }

    synchronized (CommerceMetricExportWiring.class) {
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
}
