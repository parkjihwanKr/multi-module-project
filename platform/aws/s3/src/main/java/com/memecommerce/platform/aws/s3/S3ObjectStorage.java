package com.memecommerce.platform.aws.s3;

import com.memecommerce.common.port.ObjectStoragePort;
import com.memecommerce.common.types.S3ObjectMeta;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.Delete;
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
    // 1) S3Client ??
    this.s3 = s3;
  }

  @Override
  public void putAll(String bucket, List<S3ObjectMeta> fileMetas) {
    // 1) ??? ?? ?? ??
    requireBucket(bucket);

    // 2) FileMeta ???? S3 key ??
    List<String> keys = extractKeys(fileMetas);
    if (keys.isEmpty()) return;

    // 3) ? key? 0-byte placeholder object ??
    for (String key : keys) {
      try {
        PutObjectRequest req =
            PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        // 4) ?? ?? ??? ? ? ??? key ??
        s3.putObject(req, RequestBody.empty());

      } catch (S3Exception e) {
        // 5) AWS S3 ??? errorCode? message? ??? ??
        throw new IllegalArgumentException(
            "S3 putObject ??: bucket=" + bucket
                + ", key=" + key
                + ", awsCode=" + safeAwsCode(e)
                + ", message=" + safeAwsMessage(e),
            e);
      } catch (Exception e) {
        // 6) ?? ??? key ???? ?? ??? ??? ??
        throw new IllegalArgumentException(
            "S3 putObject ??: bucket=" + bucket
                + ", key=" + key
                + ", message=" + e.getMessage(),
            e);
      }
    }
  }

  @Override
  public void putBatch(String bucket, List<String> keys, int chunkSize) {
    // 1) ??? ?? ?? ??
    requireBucket(bucket);

    // 2) ?? ?? ?? ??
    requireChunkSize(chunkSize);

    // 3) ??? S3 key? ??
    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    // 4) chunkSize ??? 0-byte object ??
    for (int i = 0; i < validKeys.size(); i += chunkSize) {
      List<String> chunk = validKeys.subList(i, Math.min(i + chunkSize, validKeys.size()));
      List<String> failed = new ArrayList<>();

      // 5) ?? chunk? key? ???? placeholder object ??
      for (String key : chunk) {
        try {
          PutObjectRequest req =
              PutObjectRequest.builder()
                  .bucket(bucket)
                  .key(key)
                  .build();

          s3.putObject(req, RequestBody.empty());
        } catch (Exception e) {
          // 6) ??? key? ??? batch ??? ??
          failed.add(key);
        }
      }

      // 7) ?? key? ??? ?? batch ??? ??
      if (!failed.isEmpty()) {
        throw new IllegalArgumentException(
            "S3 putObject(batch) ?? ??: bucket=" + bucket
                + ", failedKeysCount=" + failed.size()
                + ", failedKeys=" + failed);
      }
    }
  }

  @Override
  public void deleteAll(String bucket, List<String> keys) {
    // 1) ?? ?? ?? ??
    requireBucket(bucket);

    // 2) ??? S3 key? ??
    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    // 3) key ??? S3 object ??
    for (String key : validKeys) {
      try {
        s3.deleteObject(
            DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build());
      } catch (Exception e) {
        // 4) ?? ?? key? ??? ?? ??
        throw new IllegalArgumentException(
            "S3 deleteObject ??: bucket=" + bucket
                + ", key=" + key
                + ", message=" + e.getMessage(),
            e);
      }
    }
  }

  public void deleteAllBatch(String bucket, List<String> keys) {
    // 1) ?? ?? ?? ??
    requireBucket(bucket);

    // 2) ??? S3 key? ??
    List<String> validKeys = normalizeKeys(keys);
    if (validKeys.isEmpty()) return;

    // 3) S3 DeleteObjects ?? ?? ?? ??
    final int MAX_PER_REQ = 1000;

    // 4) S3 ??? ?? 1000? ??? batch ??
    for (int i = 0; i < validKeys.size(); i += MAX_PER_REQ) {
      List<ObjectIdentifier> chunk =
          validKeys.subList(i, Math.min(i + MAX_PER_REQ, validKeys.size()))
              .stream()
              .map(k -> ObjectIdentifier.builder().key(k).build())
              .toList();

      // 5) ?? chunk ?? DeleteObjects ?? ??
      DeleteObjectsRequest req =
          DeleteObjectsRequest.builder()
              .bucket(bucket)
              .delete(Delete.builder().objects(chunk).build())
              .build();

      try {
        // 6) ?? chunk? S3 object batch ??
        s3.deleteObjects(req);
      } catch (Exception e) {
        // 7) batch ?? ?? ??? ??? ?? ??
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

  private static void requireBucket(String bucket) {
    // 1) S3 bucket ??? ??
    if (bucket == null || bucket.isBlank()) {
      throw new IllegalArgumentException("bucket is required");
    }
  }

  private static void requireChunkSize(int chunkSize) {
    // 1) batch chunkSize ?? ??
    if (chunkSize <= 0) {
      throw new IllegalArgumentException("chunkSize must be > 0");
    }
  }

  private static List<String> normalizeKeys(List<String> keys) {
    // 1) key ??? ??? ? ?? ??
    if (keys == null || keys.isEmpty()) return Collections.emptyList();

    // 2) null ?? blank key ??
    return keys.stream()
        .filter(k -> k != null && !k.isBlank())
        .toList();
  }

  private static List<String> extractKeys(List<S3ObjectMeta> metas) {
    // 1) file meta ??? ??? ? ?? ??
    if (metas == null || metas.isEmpty()) return Collections.emptyList();

    // 2) ??? file meta?? S3 key? ??
    return metas.stream()
        .filter(m -> m != null && m.getKey() != null && !m.getKey().isBlank())
        .map(S3ObjectMeta::getKey)
        .toList();
  }

  private static String safeAwsCode(S3Exception e) {
    // 1) AWS errorCode? ??? null ??
    if (e == null || e.awsErrorDetails() == null) return null;

    // 2) AWS errorCode ??
    return e.awsErrorDetails().errorCode();
  }

  private static String safeAwsMessage(S3Exception e) {
    // 1) AWS errorDetails? ??? ?? exception message ??
    if (e == null || e.awsErrorDetails() == null) {
      return e == null ? null : e.getMessage();
    }

    // 2) AWS errorMessage ??
    return e.awsErrorDetails().errorMessage();
  }
}
