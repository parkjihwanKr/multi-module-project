package com.memecommerce.platform.aws.ddb;

import com.memecommerce.common.contract.retry.ExecutionBudget;
import software.amazon.awssdk.core.interceptor.ExecutionInterceptor;
import software.amazon.awssdk.core.interceptor.ExecutionAttributes;
import software.amazon.awssdk.core.interceptor.Context;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.core.retry.backoff.FullJitterBackoffStrategy;
import software.amazon.awssdk.core.retry.conditions.RetryCondition;
import java.time.Duration;
import java.util.Optional;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class CostOptimizedDdbClients {
  private static volatile SdkHttpClient cachedDdbHttpClient;
  private static volatile DynamoDbClient cachedDdbClient;

  private CostOptimizedDdbClients() {}

  public static DynamoDbClient ddbClient() {
    DynamoDbClient local = cachedDdbClient;
    if (local != null) {
      return local;
    }

    synchronized (CostOptimizedDdbClients.class) {
      if (cachedDdbClient == null) {
        cachedDdbClient =
            DynamoDbClient.builder()
                .region(region())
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

    synchronized (CostOptimizedDdbClients.class) {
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
    var observation = new DdbCallObservation("order-burst");
    return ClientOverrideConfiguration.builder()
        .addExecutionInterceptor(observation)
        .addMetricPublisher(observation)
        .addExecutionInterceptor(new ExecutionInterceptor() {
          @Override public void beforeExecution(Context.BeforeExecution context,
              ExecutionAttributes attributes) {
            ExecutionBudget.requireCall(3500);
          }
        })
        .apiCallAttemptTimeout(Duration.ofMillis(800))
        .apiCallTimeout(Duration.ofSeconds(3))
        .retryPolicy(RetryPolicy.builder(RetryMode.STANDARD).numRetries(2)
            .retryCondition(observation.observe(RetryCondition.defaultRetryCondition()))
            .backoffStrategy(FullJitterBackoffStrategy.builder()
                .baseDelay(Duration.ofMillis(25)).maxBackoffTime(Duration.ofMillis(250)).build())
            .throttlingBackoffStrategy(FullJitterBackoffStrategy.builder()
                .baseDelay(Duration.ofMillis(200)).maxBackoffTime(Duration.ofSeconds(1)).build()).build())
        .build();
  }

  private static Region region() {
    return Region.of(Optional.ofNullable(System.getenv("AWS_REGION")).orElse("ap-northeast-2"));
  }
}

