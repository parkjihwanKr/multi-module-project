package com.memecommerce.common.port;

import com.memecommerce.common.types.S3ObjectMeta;
import java.util.List;

public interface ObjectStoragePort {
  void putAll(String objectBucket, List<S3ObjectMeta> fileMetas);
  void putBatch(String objectBucket, List<String> keys, int chunkSize);
  /** S3 Object deleteAll*/
  void deleteAll(String objectBucket, List<String> keys);
  void deleteAllBatch(String objectBucket, List<String> keys);
  boolean exists(String objectBucket, String key);
  S3ObjectMeta head(String objectBucket, String key);
  void copy(String objectBucket, String sourceKey, String targetKey);
  void move(String objectBucket, String sourceKey, String targetKey);
}
