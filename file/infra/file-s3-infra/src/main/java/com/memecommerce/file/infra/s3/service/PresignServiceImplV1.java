package com.memecommerce.file.infra.s3.service;

import com.memecommerce.file.port.service.PresignServiceV1;
import com.memecommerce.file.port.usecase.result.PresignResult;
import java.time.Duration;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.DeleteObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedDeleteObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * S3 PUT presign 생성 유틸.
 * - Content-Type 고정
 * - SSE(AES256 또는 KMS) 헤더 포함
 * - 응답은 url + headers(flat) 반환
 */
@RequiredArgsConstructor
public class PresignServiceImplV1 implements PresignServiceV1 {

  private final S3Presigner presigner;
  private final String SSE;
  private final String PRIVATE_BUCKET;
  private final String PUBLIC_BUCKET;
  // private final String KEY_ARN;

  @Override
  public PresignResult putPublicObject(
      String key, String contentType, long contentLength, Duration ttl) {
    PutObjectRequest.Builder put = PutObjectRequest.builder()
        .key(key)
        .bucket(PUBLIC_BUCKET)
        .serverSideEncryption(SSE)
        .contentType(contentType)
        .contentLength(contentLength);

    PutObjectPresignRequest preReq = PutObjectPresignRequest.builder()
        .signatureDuration(ttl)
        .putObjectRequest(put.build())
        .build();

    PresignedPutObjectRequest pre = presigner.presignPutObject(preReq);

    Map<String, String> flatHeaders = pre.signedHeaders()
        .entrySet().stream()
        .collect(Collectors.toMap(
            e -> e.getKey(),
            e -> String.join(",", e.getValue())
        ));

    return PresignResult.of(pre.url().toString(), key, flatHeaders);
  }

  @Override
  public PresignResult deletePublicObject(String key, Duration ttl) {
    DeleteObjectRequest delete = DeleteObjectRequest.builder()
        .key(key)
        .bucket(PUBLIC_BUCKET)
        .build();

    DeleteObjectPresignRequest preReq = DeleteObjectPresignRequest.builder()
        .signatureDuration(ttl)
        .deleteObjectRequest(delete)
        .build();

    PresignedDeleteObjectRequest pre = presigner.presignDeleteObject(preReq);

    Map<String, String> flatHeaders = pre.signedHeaders()
        .entrySet().stream()
        .collect(Collectors.toMap(
            e -> e.getKey(),
            e -> String.join(",", e.getValue())
        ));

    return PresignResult.of(pre.url().toString(), key, flatHeaders);
  }

  @Override
  public PresignResult putPrivateObject(
      String key, String contentType, long contentLength, Duration ttl){
    PutObjectRequest.Builder put = PutObjectRequest.builder()
        .key(key)
        .bucket(PRIVATE_BUCKET)
        .serverSideEncryption(SSE)
        .contentType(contentType)
        .contentLength(contentLength);

    PutObjectPresignRequest preReq = PutObjectPresignRequest.builder()
        .signatureDuration(ttl)
        .putObjectRequest(put.build())
        .build();

    PresignedPutObjectRequest pre = presigner.presignPutObject(preReq);

    Map<String, String> flatHeaders = pre.signedHeaders()
        .entrySet().stream()
        .collect(Collectors.toMap(
            e -> e.getKey(),
            e -> String.join(",", e.getValue())
        ));

    return PresignResult.of(pre.url().toString(), key, flatHeaders);
  }

  @Override
  public PresignResult deletePrivateObject(String key, Duration ttl) {
    DeleteObjectRequest delete = DeleteObjectRequest.builder()
        .key(key)
        .bucket(PRIVATE_BUCKET)
        .build();

    DeleteObjectPresignRequest preReq = DeleteObjectPresignRequest.builder()
        .signatureDuration(ttl)
        .deleteObjectRequest(delete)
        .build();

    PresignedDeleteObjectRequest pre = presigner.presignDeleteObject(preReq);

    Map<String, String> flatHeaders = pre.signedHeaders()
        .entrySet().stream()
        .collect(Collectors.toMap(
            e -> e.getKey(),
            e -> String.join(",", e.getValue())
        ));

    return PresignResult.of(pre.url().toString(), key, flatHeaders);
  }
}
