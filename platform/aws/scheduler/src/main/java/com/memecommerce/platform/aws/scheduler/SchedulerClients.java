package com.memecommerce.platform.aws.scheduler;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.scheduler.SchedulerClient;

public final class SchedulerClients {
  private static final Region REGION =
      Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  private static final SdkHttpClient SCHEDULER_HTTP =
      ApacheHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(300))
          .socketTimeout(Duration.ofSeconds(3))
          .maxConnections(40)
          .tcpKeepAlive(true)
          .build();

  private static final ClientOverrideConfiguration SCHEDULER_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallAttemptTimeout(Duration.ofSeconds(2))
          .apiCallTimeout(Duration.ofSeconds(8))
          .retryPolicy(RetryPolicy.defaultRetryPolicy())
          .build();

  private static final SchedulerClient SCHEDULER =
      SchedulerClient.builder()
          .region(REGION)
          .httpClient(SCHEDULER_HTTP)
          .overrideConfiguration(SCHEDULER_OVERRIDES)
          .build();

  private SchedulerClients() {}

  public static SchedulerClient scheduler() {
    return SCHEDULER;
  }
}
