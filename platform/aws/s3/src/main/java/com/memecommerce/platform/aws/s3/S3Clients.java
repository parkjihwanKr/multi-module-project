package com.memecommerce.platform.aws.s3;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class S3Clients {
  private static final Region REGION =
      Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  private static final SdkHttpClient S3_HTTP =
      UrlConnectionHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(400))
          .socketTimeout(Duration.ofSeconds(3))
          .build();

  private static final ClientOverrideConfiguration S3_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallAttemptTimeout(Duration.ofSeconds(3))
          .apiCallTimeout(Duration.ofSeconds(10))
          .retryPolicy(RetryPolicy.defaultRetryPolicy())
          .build();

  private static final S3Client S3 =
      S3Client.builder()
          .region(REGION)
          .httpClient(S3_HTTP)
          .overrideConfiguration(S3_OVERRIDES)
          .build();

  private static final S3Presigner PRESIGNER =
      S3Presigner.builder()
          .region(REGION)
          .build();

  private S3Clients() {}

  public static S3Client s3() {
    return S3;
  }

  public static S3Presigner presigner() {
    return PRESIGNER;
  }
}