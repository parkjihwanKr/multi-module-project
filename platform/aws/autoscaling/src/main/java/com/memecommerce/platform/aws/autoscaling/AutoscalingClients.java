package com.memecommerce.platform.aws.autoscaling;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.applicationautoscaling.ApplicationAutoScalingClient;
import software.amazon.awssdk.services.lambda.LambdaClient;

public final class AutoscalingClients {
  private AutoscalingClients() {}
  private static ClientOverrideConfiguration config() {
    return ClientOverrideConfiguration.builder()
        .apiCallAttemptTimeout(Duration.ofSeconds(3))
        .apiCallTimeout(Duration.ofSeconds(8))
        .build();
  }
  private static UrlConnectionHttpClient.Builder http() {
    return UrlConnectionHttpClient.builder()
        .connectionTimeout(Duration.ofMillis(300))
        .socketTimeout(Duration.ofSeconds(2));
  }
  private static final class Holder {
    private static final ApplicationAutoScalingClient SCALING = ApplicationAutoScalingClient.builder()
        .httpClientBuilder(http()).overrideConfiguration(config()).build();
    private static final LambdaClient LAMBDA = LambdaClient.builder()
        .httpClientBuilder(http()).overrideConfiguration(config()).build();
  }
  public static ApplicationAutoScalingClient scaling() { return Holder.SCALING; }
  public static LambdaClient lambda() { return Holder.LAMBDA; }
}
