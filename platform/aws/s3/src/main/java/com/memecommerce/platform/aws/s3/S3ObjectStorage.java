package com.memecommerce.platform.aws.s3;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
import software.amazon.awssdk.services.s3.model.CopyObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectsRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.ObjectIdentifier;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

public final class S3ObjectStorage implements ObjectStoragePort {
  private final S3Client s3;

  public S3ObjectStorage(S3Client s3) {
    this.s3 = s3;
  }

  @Override
  public void putAll(String bucket, List<S3ObjectMeta> fileMetas) {
    requireBucket(bucket);

    List<String> keys = extractKeys(fileMetas);
    if (keys.isEmpty()) return;

    for (String key : keys) {
      try {
        PutObjectRequest req =
            PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        s3.putObject(req, RequestBody.empty());

      } catch (S3Exception e) {
        throw new IllegalArgumentException(
            "S3 putObject : bucket=" + bucket
                + ", key=" + key
                + ", awsCode=" + safeAwsCode(e)
                + ", message=" + safeAwsMessage(e),
            e);
      } catch (Exception e) {
        throw new IllegalArgumentException(
            "S3 putObject : bucket=" + bucket
                + ", key=" + key
                + ", message=" + e.getMessage(),
            e);
      }
    }
  }

  @Override
  public void putBatch(String bucket, List<String> keys, int chunkSize) {
    requireBucket(bucket);

    requireChunkSize(chunkSize);

    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    for (int i = 0; i < validKeys.size(); i += chunkSize) {
      List<String> chunk = validKeys.subList(i, Math.min(i + chunkSize, validKeys.size()));
      List<String> failed = new ArrayList<>();

      for (String key : chunk) {
        try {
          PutObjectRequest req =
              PutObjectRequest.builder()
                  .bucket(bucket)
                  .key(key)
                  .build();

          s3.putObject(req, RequestBody.empty());
        } catch (Exception e) {
          failed.add(key);
        }
      }

      if (!failed.isEmpty()) {
        throw new IllegalArgumentException(
            "S3 putObject(batch) : bucket=" + bucket
                + ", failedKeysCount=" + failed.size()
                + ", failedKeys=" + failed);
      }
    }
  }

  @Override
  public void deleteAll(String bucket, List<String> keys) {
    requireBucket(bucket);

    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    for (String key : validKeys) {
      try {
        s3.deleteObject(
            DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build());
      } catch (Exception e) {
        throw new IllegalArgumentException(
            "S3 deleteObject : bucket=" + bucket
                + ", key=" + key
                + ", message=" + e.getMessage(),
            e);
      }
    }
  }

  public void deleteAllBatch(String bucket, List<String> keys) {
    requireBucket(bucket);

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
              .bucket(bucket)
              .delete(Delete.builder().objects(chunk).build())
              .build();

      try {
        s3.deleteObjects(req);
      } catch (Exception e) {
        throw new IllegalArgumentException(
            "S3 deleteObjects(batch) ??: bucket=" + bucket
                + ", message=" + e.getMessage(),
            e);
      }
    }
  }

  @Override
  public boolean exists(String bucket, String key) {
    requireBucket(bucket);
    if (key == null || key.isBlank()) {
      return false;
    }

    try {
      s3.headObject(
          HeadObjectRequest.builder()
              .bucket(bucket)
              .key(key.trim())
              .build());
      return true;
    } catch (NoSuchKeyException e) {
      return false;
    } catch (S3Exception e) {
      if (e.statusCode() == 404) {
        return false;
      }
      throw e;
    }
  }

  @Override
  public S3ObjectMeta head(String bucket, String key) {
    requireBucket(bucket);
    if (key == null || key.isBlank()) {
      throw new IllegalArgumentException("key is required");
    }

    try {
      var response = s3.headObject(
          HeadObjectRequest.builder().bucket(bucket).key(key.trim()).build());
      return S3ObjectMeta.builder()
          .key(key.trim())
          .contentType(response.contentType())
          .size(response.contentLength())
          .build();
    } catch (NoSuchKeyException e) {
      throw new IllegalArgumentException("S3 object does not exist: " + key, e);
    } catch (S3Exception e) {
      if (e.statusCode() == 404) {
        throw new IllegalArgumentException("S3 object does not exist: " + key, e);
      }
      throw e;
    }
  }

  @Override
  public void copy(String bucket, String sourceKey, String targetKey) {
    requireBucket(bucket);
    if (sourceKey == null || sourceKey.isBlank() || targetKey == null || targetKey.isBlank()) {
      throw new IllegalArgumentException("sourceKey and targetKey are required");
    }
    String source = sourceKey.trim();
    String target = targetKey.trim();
    if (source.equals(target)) {
      return;
    }
    s3.copyObject(CopyObjectRequest.builder()
        .copySource(bucket + "/" + source)
        .destinationBucket(bucket)
        .destinationKey(target)
        .build());
  }

  @Override
  public void move(String bucket, String sourceKey, String targetKey) {
    copy(bucket, sourceKey, targetKey);
    String source = sourceKey.trim();
    String target = targetKey.trim();
    if (source.equals(target)) {
      return;
    }
    s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(source).build());
  }

  private static void requireBucket(String bucket) {
    if (bucket == null || bucket.isBlank()) {
      throw new IllegalArgumentException("bucket is required");
    }
  }

  private static void requireChunkSize(int chunkSize) {
    if (chunkSize <= 0) {
      throw new IllegalArgumentException("chunkSize must be > 0");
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

  private static String safeAwsCode(S3Exception e) {
    if (e == null || e.awsErrorDetails() == null) return null;

    return e.awsErrorDetails().errorCode();
  }

  private static String safeAwsMessage(S3Exception e) {
    if (e == null || e.awsErrorDetails() == null) {
      return e == null ? null : e.getMessage();
    }

    return e.awsErrorDetails().errorMessage();
  }
}
