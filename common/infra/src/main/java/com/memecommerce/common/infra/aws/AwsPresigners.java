package com.memecommerce.common.infra.aws;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

/**
 * Lambda 안에서 재사용 가능한 S3Presigner 싱글턴.
 * - Region은 AwsClients와 동일한 방식으로 ENV에서 가져옵니다.
 * - S3Presigner는 URL 서명만 하므로 커넥션 풀 설정이 필요 없습니다.
 */
public final class AwsPresigners {

  private static final Region REGION = Region.of(
      System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2")
  );

  /** 재사용 가능한 싱글턴 Presigner */
  public static final S3Presigner S3_PRESIGNER = S3Presigner.builder()
      .region(REGION)
      .build();

  private AwsPresigners() {}
}
