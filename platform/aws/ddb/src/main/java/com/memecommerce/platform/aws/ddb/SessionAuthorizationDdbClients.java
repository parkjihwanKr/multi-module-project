package com.memecommerce.platform.aws.ddb;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.core.retry.backoff.FullJitterBackoffStrategy;
import software.amazon.awssdk.core.retry.conditions.RetryCondition;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.DynamoDbClientBuilder;

/** 인증용 짧은 호출 예산. 일반 세션 쓰기와 주문 소비자의 정책을 변경하지 않는다. */
public final class SessionAuthorizationDdbClients {
  private SessionAuthorizationDdbClients() {}

  private static final class Holder {
    private static final DynamoDbClient CLIENT = clientBuilder()
        .httpClientBuilder(UrlConnectionHttpClient.builder()
            .connectionTimeout(Duration.ofMillis(200)).socketTimeout(Duration.ofMillis(400)))
        .build();
  }

  public static DynamoDbClient ddbClient() { return Holder.CLIENT; }

  static DynamoDbClientBuilder clientBuilder() {
    var observation = new DdbCallObservation("session-auth");
    return DynamoDbClient.builder()
        .region(Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2")))
        .overrideConfiguration(ClientOverrideConfiguration.builder()
            .addExecutionInterceptor(observation)
            .addMetricPublisher(observation)
            .apiCallAttemptTimeout(Duration.ofMillis(400))
            .apiCallTimeout(Duration.ofMillis(1500))
            .retryPolicy(RetryPolicy.builder(RetryMode.STANDARD).numRetries(2)
                .retryCondition(observation.observe(RetryCondition.defaultRetryCondition()))
                .backoffStrategy(FullJitterBackoffStrategy.builder()
                    .baseDelay(Duration.ofMillis(25)).maxBackoffTime(Duration.ofMillis(100)).build())
                .throttlingBackoffStrategy(FullJitterBackoffStrategy.builder()
                    .baseDelay(Duration.ofMillis(100)).maxBackoffTime(Duration.ofMillis(250)).build())
                .build())
            .build());
  }
}
