package com.memecommerce.platform.adapters.s3;

import com.memecommerce.common.port.ObjectStoragePort;
import java.util.List;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;

public final class S3ObjectStorage implements ObjectStoragePort {
  private final S3Client s3;
  public S3ObjectStorage(S3Client s3) { this.s3 = s3; }

  @Override
  public void deleteAll(String bucket, List<String> keys) {
    if (keys == null || keys.isEmpty()) return;

    for (String key : keys) {
      if (key == null || key.isBlank()) continue;
      DeleteObjectResponse resp = null;
      try {
        s3.deleteObject(DeleteObjectRequest.builder()
            .bucket(bucket)
            .key(key)
            .build());
      }catch (Exception e) {
        throw new IllegalArgumentException("S3 Object 삭제 실패 사유 : "+e.getMessage());
      }
    }
  }
}
