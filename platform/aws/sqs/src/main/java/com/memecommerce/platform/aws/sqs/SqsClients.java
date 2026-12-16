package com.memecommerce.platform.aws.sqs;

import java.time.Duration;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.core.retry.RetryPolicy;
import software.amazon.awssdk.http.SdkHttpClient;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

public final class SqsClients {

  // 1) AWS_REGION 환경변수 기준 리전 설정
  private static final Region REGION =
      Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  // 2) SQS 전용 HTTP 클라이언트 설정
  private static final SdkHttpClient SQS_HTTP =
      UrlConnectionHttpClient.builder()
          .connectionTimeout(Duration.ofMillis(300))
          .socketTimeout(Duration.ofMillis(1500))
          .build();

  // 3) SQS API 호출 타임아웃과 재시도 정책 설정
  private static final ClientOverrideConfiguration SQS_OVERRIDES =
      ClientOverrideConfiguration.builder()
          .addExecutionInterceptor(new software.amazon.awssdk.core.interceptor.ExecutionInterceptor() {
            @Override public void beforeExecution(software.amazon.awssdk.core.interceptor.Context.BeforeExecution context,
                software.amazon.awssdk.core.interceptor.ExecutionAttributes attributes) {
              com.memecommerce.common.contract.retry.ExecutionBudget.requireCall(8500);
            }
          })
          .apiCallAttemptTimeout(Duration.ofSeconds(2))
          .apiCallTimeout(Duration.ofSeconds(8))
          .retryPolicy(RetryPolicy.builder(software.amazon.awssdk.core.retry.RetryMode.STANDARD).numRetries(2)
              .backoffStrategy(software.amazon.awssdk.core.retry.backoff.FullJitterBackoffStrategy.builder()
                  .baseDelay(Duration.ofMillis(100)).maxBackoffTime(Duration.ofMillis(500)).build())
              .throttlingBackoffStrategy(software.amazon.awssdk.core.retry.backoff.FullJitterBackoffStrategy.builder()
                  .baseDelay(Duration.ofMillis(200)).maxBackoffTime(Duration.ofSeconds(1)).build()).build())
          .build();

  // 4) 애플리케이션 전역에서 재사용할 SqsClient 생성
  private static final SqsClient SQS =
      SqsClient.builder()
          .region(REGION)
          .httpClient(SQS_HTTP)
          .overrideConfiguration(SQS_OVERRIDES)
          .build();

  private SqsClients() {}

  public static SqsClient sqs() {
    // 1) 공유 SqsClient 반환
    return SQS;
  }
}
