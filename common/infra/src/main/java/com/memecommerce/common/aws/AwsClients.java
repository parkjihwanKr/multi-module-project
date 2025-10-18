package com.memecommerce.common.aws;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.s3.S3Client;
// ⬇️ 추가
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class AwsClients {

  private static final Region REGION = Region.of(
      System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2")
  );

  // ---------- DDB ----------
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

  // ---------- S3 (data plane) ----------
  private static final SdkHttpClient S3_HTTP = ApacheHttpClient.builder()
      .connectionTimeout(Duration.ofMillis(400))
      .socketTimeout(Duration.ofSeconds(3))
      .maxConnections(80)
      .tcpKeepAlive(true)
      .build();

  private static final ClientOverrideConfiguration S3_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallAttemptTimeout(Duration.ofSeconds(3))
          .apiCallTimeout(Duration.ofSeconds(10))
          .retryPolicy(RetryPolicy.defaultRetryPolicy())
          .build();

  public static final S3Client S3 = S3Client.builder()
      .region(REGION)
      .httpClient(S3_HTTP)
      .overrideConfiguration(S3_OVERRIDES)
      .build();

  // ---------- S3 Presigner (control plane signing) ----------
  private static final S3Presigner S3_PRESIGNER = S3Presigner.builder()
      .region(REGION)
      .build();

  public static S3Presigner s3Presigner() {
    return S3_PRESIGNER;
  }

  private AwsClients() {}
}
