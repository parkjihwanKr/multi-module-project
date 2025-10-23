package com.memecommerce.platform.adapters.s3;

import com.memecommerce.common.port.ObjectStoragePort;
import java.util.List;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

public final class S3ObjectStorage implements ObjectStoragePort {
  private final S3Client s3;
  public S3ObjectStorage(S3Client s3) { this.s3 = s3; }

  @Override
  public void deleteAll(String bucket, List<String> keys) {
    if (keys == null || keys.isEmpty()) return;

    for (String key : keys) {
      if (key == null || key.isBlank()) continue;
      s3.deleteObject(DeleteObjectRequest.builder()
          .bucket(bucket)
          .key(key)
          .build());
    }
  }
}
