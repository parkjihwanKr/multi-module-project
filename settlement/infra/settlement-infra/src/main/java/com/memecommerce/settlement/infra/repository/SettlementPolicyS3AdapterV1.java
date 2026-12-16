package com.memecommerce.settlement.infra.repository;

import java.time.Duration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

public final class SettlementPolicyS3AdapterV1 {
  private final String bucket;

  public SettlementPolicyS3AdapterV1(String bucket) {
    this.bucket = bucket;
  }

  public String getDocumentUrl(String version) {
    if (bucket == null || bucket.isBlank()) return "";
    try (var presigner = S3Presigner.create()) {
      return presigner.presignGetObject(r -> r.signatureDuration(Duration.ofMinutes(10))
          .getObjectRequest(o -> o.bucket(bucket).key("settlement/" + version + "/policy.html")))
          .url().toExternalForm();
    }
  }
}
