package com.memecommerce.common.port;

public interface ObjectStoragePort {
  void deleteAll(String bucket, java.util.List<String> keys);
}