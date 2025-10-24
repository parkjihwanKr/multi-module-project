package com.memecommerce.common.port;

public interface ObjectStoragePort {
  /** S3 Object deleteAll*/
  void deleteAll(String bucket, java.util.List<String> keys);
}