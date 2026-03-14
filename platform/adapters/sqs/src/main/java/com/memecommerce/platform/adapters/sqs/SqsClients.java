package com.memecommerce.platform.adapters.sqs;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

public final class SqsClients {

  private static final Region REGION =
      Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  private static final SdkHttpClient SQS_HTTP = ApacheHttpClient.builder()
      .connectionTimeout(Duration.ofMillis(300))
      .socketTimeout(Duration.ofSeconds(3))
      .maxConnections(80)
      .tcpKeepAlive(true)
      .build();

  private static final ClientOverrideConfiguration SQS_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallAttemptTimeout(Duration.ofSeconds(2))
          .apiCallTimeout(Duration.ofSeconds(8))
          .retryPolicy(RetryPolicy.defaultRetryPolicy())
          .build();

  private static final SqsClient SQS = SqsClient.builder()
      .region(REGION)
      .httpClient(SQS_HTTP)
      .overrideConfiguration(SQS_OVERRIDES)
      .build();

  private SqsClients() {}

  public static SqsClient sqs() {
    return SQS;
  }
}