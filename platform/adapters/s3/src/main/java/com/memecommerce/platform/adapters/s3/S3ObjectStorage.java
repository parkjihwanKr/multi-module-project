package com.memecommerce.platform.adapters.s3;

import com.memecommerce.common.port.ObjectStoragePort;
import java.util.List;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectResponse;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;

public final class S3ObjectStorage implements ObjectStoragePort {
  private final S3Client s3;
  public S3ObjectStorage(S3Client s3) { this.s3 = s3; }

  @Override
  public void deleteAll(String bucket, List<String> keys) {
    if (keys == null || keys.isEmpty()) return;

    for (String key : keys) {
      if (key == null || key.isBlank()) continue;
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

  public void deleteAllBatch(String bucket, List<String> keys) {
    if (keys == null || keys.isEmpty()) return;

    // null / 빈 문자열 필터링
    List<String> validKeys = keys.stream()
        .filter(k -> k != null && !k.isBlank())
        .toList();

    if (validKeys.isEmpty()) return;

    final int MAX_PER_REQ = 1000;

    // 1000개 단위로 잘라서 DeleteObjects 호출
    for (int i = 0; i < validKeys.size(); i += MAX_PER_REQ) {
      List<ObjectIdentifier> chunk = validKeys.subList(i, Math.min(i + MAX_PER_REQ, validKeys.size()))
          .stream()
          .map(k -> ObjectIdentifier.builder().key(k).build())
          .toList();

      DeleteObjectsRequest req = DeleteObjectsRequest.builder()
          .bucket(bucket)
          .delete(Delete.builder().objects(chunk).build())
          .build();

      try {
        s3.deleteObjects(req);
      } catch (Exception e) {
        throw new IllegalArgumentException("S3 Object 배치 삭제 실패 사유 : " + e.getMessage(), e);
      }
    }
  }
}
