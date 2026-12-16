package com.memecommerce.user.infra.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.memecommerce.user.domain.entity.UserWithdrawalArchiveSnapshot;
import java.util.Arrays;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

public final class UserWithdrawalArchiveS3AdapterV1 {
  private final S3Client s3;
  private final ObjectMapper mapper;
  private final String bucket;

  public UserWithdrawalArchiveS3AdapterV1(S3Client s3, ObjectMapper mapper, String bucket) {
    this.s3 = s3;
    this.mapper = mapper;
    this.bucket = bucket;
  }

  public String putArchive(UserWithdrawalArchiveSnapshot snapshot) {
    String key = UserWithdrawalArchiveKeyStrategy.getArchiveKey(snapshot.sub(), snapshot.withdrawnAt());
    byte[] payload;
    try {
      payload = mapper.writeValueAsBytes(snapshot);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Could not serialize the withdrawal archive", e);
    }

    try {
      s3.putObject(PutObjectRequest.builder()
          .bucket(bucket)
          .key(key)
          .contentType("application/json")
          .ifNoneMatch("*")
          .build(), RequestBody.fromBytes(payload));
    } catch (S3Exception e) {
      if (e.statusCode() != 412) {
        throw e;
      }
      // 재시도 시 같은 키에 저장된 스냅샷이 일치하는지 확인한다.
      byte[] previous = s3.getObjectAsBytes(GetObjectRequest.builder()
          .bucket(bucket)
          .key(key)
          .range("bytes=0-" + payload.length)
          .build()).asByteArray();
      if (!Arrays.equals(payload, previous)) {
        throw new IllegalStateException("Stored withdrawal archive differs from the expected snapshot");
      }
    }
    return key;
  }
}
