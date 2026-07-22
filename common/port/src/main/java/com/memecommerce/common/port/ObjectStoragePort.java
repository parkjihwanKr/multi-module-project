package com.memecommerce.common.port;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;

public interface ObjectStoragePort {
  void putAll(String bucket, List<S3ObjectMeta> fileMetas);
  void putBatch(String bucket, List<String> keys, int chunkSize);
  /** S3 Object deleteAll*/
  void deleteAll(String bucket, List<String> keys);
  void deleteAllBatch(String bucket, List<String> keys);
  boolean exists(String bucket, String key);
  S3ObjectMeta head(String bucket, String key);
  void copy(String bucket, String sourceKey, String targetKey);
  void move(String bucket, String sourceKey, String targetKey);
}
