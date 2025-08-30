package com.memecommerce.common.aws;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;

public class AwsClients {
  private static final Region REGION = Region.of(
      System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2")
  );

  private static final UrlConnectionHttpClient HTTP = (UrlConnectionHttpClient) UrlConnectionHttpClient.builder()
      .connectionTimeout(Duration.ofMillis(500))
      .socketTimeout(Duration.ofSeconds(3))
      .build();

  private static final ClientOverrideConfiguration OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallTimeout(Duration.ofSeconds(5))
          .apiCallAttemptTimeout(Duration.ofSeconds(3))
          .build();

  // ---- Singletons (container-lifecycle) ----
  public static final DynamoDbClient DDB = DynamoDbClient.builder()
      .region(REGION)
      .httpClient(HTTP)
      .overrideConfiguration(OVERRIDES)
      .build();

  public static final DynamoDbEnhancedClient ENH = DynamoDbEnhancedClient.builder()
      .dynamoDbClient(DDB)
      .build();

  public static final S3Client S3 = S3Client.builder()
      .region(REGION)
      .httpClient(HTTP)
      .overrideConfiguration(OVERRIDES)
      .build();

  private AwsClients() {}
}
