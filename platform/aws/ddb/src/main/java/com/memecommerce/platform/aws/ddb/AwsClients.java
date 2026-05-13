package com.memecommerce.platform.aws.ddb;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

public final class AwsClients {

  private static final Region REGION = Region.of(
      System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  private AwsClients() {}

  private static final SdkHttpClient DDB_HTTP = ApacheHttpClient.builder()
      .connectionTimeout(Duration.ofMillis(250))
      .socketTimeout(Duration.ofMillis(800))
      .maxConnections(80)
      .tcpKeepAlive(true)
      .build();

  private static final ClientOverrideConfiguration DDB_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallAttemptTimeout(Duration.ofMillis(800))
          .apiCallTimeout(Duration.ofSeconds(3))
          .retryPolicy(RetryPolicy.builder().numRetries(1).build())
          .build();

  public static final DynamoDbClient DDB = DynamoDbClient.builder()
      .region(REGION)
      .httpClient(DDB_HTTP)
      .overrideConfiguration(DDB_OVERRIDES)
      .build();

  public static final DynamoDbEnhancedClient ENH
      = DynamoDbEnhancedClient.builder().dynamoDbClient(DDB).build();

}

