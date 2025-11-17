package com.memecommerce.common.port;

import java.util.List;

public interface ObjectStoragePort {
  /** S3 Object deleteAll*/
  void deleteAll(String bucket, java.util.List<String> keys);
  void deleteAllBatch(String bucket, List<String> keys);
}