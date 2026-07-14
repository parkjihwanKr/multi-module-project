package com.memecommerce.platform.aws.s3;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class S3Presigners {
  private static final Region REGION =
      Region.of(System.getenv().getOrDefault("AWS_REGION", "ap-northeast-2"));

  private static final S3Presigner PRESIGNER = S3Presigner.builder()
      .region(REGION)
      .build();

  private S3Presigners() {}

  public static S3Presigner presigner() {
    return PRESIGNER;
  }
}
