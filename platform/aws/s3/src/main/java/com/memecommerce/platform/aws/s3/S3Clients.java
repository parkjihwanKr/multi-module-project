package com.memecommerce.platform.aws.s3;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.apache.ApacheHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class S3Clients {
  // 1) AWS_REGION 환경변수 기준 리전 설정
  private static final Region REGION =
      Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  // 2) S3 전용 HTTP 클라이언트 설정
  private static final SdkHttpClient S3_HTTP =
      ApacheHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(400))
          .socketTimeout(Duration.ofSeconds(3))
          .maxConnections(80)
          .tcpKeepAlive(true)
          .build();

  // 3) S3 API 호출 타임아웃과 재시도 정책 설정
  private static final ClientOverrideConfiguration S3_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .apiCallAttemptTimeout(Duration.ofSeconds(3))
          .apiCallTimeout(Duration.ofSeconds(10))
          .retryPolicy(RetryPolicy.defaultRetryPolicy())
          .build();

  // 4) 애플리케이션 전역에서 재사용할 S3Client 생성
  private static final S3Client S3 =
      S3Client.builder()
          .region(REGION)
          .httpClient(S3_HTTP)
          .overrideConfiguration(S3_OVERRIDES)
          .build();

  // 5) Presigned URL 생성을 위한 S3Presigner 생성
  private static final S3Presigner PRESIGNER =
      S3Presigner.builder()
          .region(REGION)
          .build();

  private S3Clients() {}

  public static S3Client s3() {
    // 1) 공유 S3Client 반환
    return S3;
  }

  public static S3Presigner presigner() {
    // 1) 공유 S3Presigner 반환
    return PRESIGNER;
  }
}