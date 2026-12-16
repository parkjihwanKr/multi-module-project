package com.memecommerce.platform.aws.s3;

import com.memecommerce.common.api.exception.GlobalCustomException;
import com.memecommerce.common.api.exception.GlobalExceptionCode;
import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.core.exception.SdkException;
import com.memecommerce.common.api.exception.GlobalValidationAssert;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

public final class S3ObjectStorage implements ObjectStoragePort {
  private final S3Client s3;

  public S3ObjectStorage(S3Client s3) {
    this.s3 = GlobalValidationAssert.requireNonNull("s3", s3);
  }

  public byte[] readBounded(String objectBucket, String key, int maxBytes) {
    var request = GetObjectRequest.builder().bucket(objectBucket).key(key).build();
    try (var stream = s3.getObject(request)) {
      return stream.readNBytes(maxBytes + 1);
    } catch (IOException | SdkException exception) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, exception);
    }
  }

  public void put(String objectBucket, String key, String contentType, byte[] content) {
    var request = PutObjectRequest.builder().bucket(objectBucket).key(key).contentType(contentType).build();
    try {
      s3.putObject(request, RequestBody.fromBytes(content));
    } catch (SdkException exception) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, exception);
    }
  }

  @Override
  public void putAll(String objectBucket, List<S3ObjectMeta> fileMetas) {
    requireBucket(objectBucket);

    List<String> keys = extractKeys(fileMetas);
    if (keys.isEmpty()) return;

    for (String key : keys) {
      try {
        PutObjectRequest req =
            PutObjectRequest.builder()
                .bucket(objectBucket)
                .key(key)
                .build();

        s3.putObject(req, RequestBody.empty());

      } catch (Exception e) {
        throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
      }
    }
  }

  @Override
  public void putBatch(String objectBucket, List<String> keys, int chunkSize) {
    requireBucket(objectBucket);

    requireChunkSize(chunkSize);

    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    for (int i = 0; i < validKeys.size(); i += chunkSize) {
      List<String> chunk = validKeys.subList(i, Math.min(i + chunkSize, validKeys.size()));
      List<String> failed = new ArrayList<>();
      Exception firstFailure = null;

      for (String key : chunk) {
        try {
          PutObjectRequest req =
              PutObjectRequest.builder()
                  .bucket(objectBucket)
                  .key(key)
                  .build();

          s3.putObject(req, RequestBody.empty());
        } catch (Exception e) {
          failed.add(key);
          if (firstFailure == null) firstFailure = e;
        }
      }

      if (!failed.isEmpty()) {
        throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, firstFailure);
      }
    }
  }

  @Override
  public void deleteAll(String objectBucket, List<String> keys) {
    requireBucket(objectBucket);

    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    for (String key : validKeys) {
      try {
        s3.deleteObject(
            DeleteObjectRequest.builder()
                .bucket(objectBucket)
                .key(key)
                .build());
      } catch (Exception e) {
        throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
      }
    }
  }

  public void deleteAllBatch(String objectBucket, List<String> keys) {
    requireBucket(objectBucket);

    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    final int MAX_PER_REQ = 1000;

    for (int i = 0; i < validKeys.size(); i += MAX_PER_REQ) {
      List<ObjectIdentifier> chunk =
          validKeys.subList(i, Math.min(i + MAX_PER_REQ, validKeys.size()))
              .stream()
              .map(k -> ObjectIdentifier.builder().key(k).build())
              .toList();

      DeleteObjectsRequest req =
          DeleteObjectsRequest.builder()
              .bucket(objectBucket)
              .delete(Delete.builder().objects(chunk).build())
              .build();

      try {
        s3.deleteObjects(req);
      } catch (Exception e) {
        throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
      }
    }
  }

  @Override
  public boolean exists(String objectBucket, String key) {
    requireBucket(objectBucket);
    if (key == null || key.isBlank()) {
      return false;
    }

    try {
      s3.headObject(
          HeadObjectRequest.builder()
              .bucket(objectBucket)
              .key(key.trim())
              .build());
      return true;
    } catch (NoSuchKeyException e) {
      return false;
    } catch (S3Exception e) {
      if (e.statusCode() == 404) {
        return false;
      }
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
    } catch (SdkException e) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
    }
  }

  @Override
  public S3ObjectMeta head(String objectBucket, String key) {
    requireBucket(objectBucket);
    if (key == null || key.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "key는 필수입니다.");
    }

    try {
      var response = s3.headObject(
          HeadObjectRequest.builder().bucket(objectBucket).key(key.trim()).build());
      return S3ObjectMeta.builder()
          .key(key.trim())
          .contentType(response.contentType())
          .size(response.contentLength())
          .build();
    } catch (NoSuchKeyException e) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OBJECT_NOT_FOUND, e);
    } catch (S3Exception e) {
      if (e.statusCode() == 404) {
        throw new GlobalCustomException(GlobalExceptionCode.S3_OBJECT_NOT_FOUND, e);
      }
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
    } catch (SdkException e) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
    }
  }

  @Override
  public void copy(String objectBucket, String sourceKey, String targetKey) {
    requireBucket(objectBucket);
    if (sourceKey == null || sourceKey.isBlank() || targetKey == null || targetKey.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "sourceKey와 targetKey는 필수입니다.");
    }
    String source = sourceKey.trim();
    String target = targetKey.trim();
    if (source.equals(target)) {
      return;
    }
    try {
      s3.copyObject(CopyObjectRequest.builder()
          .copySource(objectBucket + "/" + source)
          .destinationBucket(objectBucket)
          .destinationKey(target)
          .build());
    } catch (SdkException e) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
    }
  }

  @Override
  public void move(String objectBucket, String sourceKey, String targetKey) {
    copy(objectBucket, sourceKey, targetKey);
    String source = sourceKey.trim();
    String target = targetKey.trim();
    if (source.equals(target)) {
      return;
    }
    try {
      s3.deleteObject(DeleteObjectRequest.builder().bucket(objectBucket).key(source).build());
    } catch (SdkException e) {
      throw new GlobalCustomException(GlobalExceptionCode.S3_OPERATION_FAILED, e);
    }
  }

  private static void requireBucket(String objectBucket) {
    if (objectBucket == null || objectBucket.isBlank()) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "bucket은 필수입니다.");
    }
  }

  private static void requireChunkSize(int chunkSize) {
    if (chunkSize <= 0) {
      throw new GlobalCustomException(GlobalExceptionCode.VALIDATION_ERROR, "chunkSize는 0보다 커야 합니다.");
    }
  }

  private static List<String> normalizeKeys(List<String> keys) {
    if (keys == null || keys.isEmpty()) return Collections.emptyList();

    return keys.stream()
        .filter(k -> k != null && !k.isBlank())
        .toList();
  }

  private static List<String> extractKeys(List<S3ObjectMeta> metas) {
    if (metas == null || metas.isEmpty()) return Collections.emptyList();

    return metas.stream()
        .filter(m -> m != null && m.getKey() != null && !m.getKey().isBlank())
        .map(S3ObjectMeta::getKey)
        .toList();
  }

}
