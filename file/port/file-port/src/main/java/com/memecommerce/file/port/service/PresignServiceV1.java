package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.result.PresignResult;
import java.time.Duration;

public interface PresignServiceV1 {

  /**
   * request S3 Bucket PresignURL
   * @param key : bucket key
   * @param contentType : image/file contentType
   * @param ttl : time to live
   * @return @{@link PresignResult}
   */
  PresignResult presignPutObject(
      String key, String contentType, Duration ttl);

  PresignResult presignDeleteObject(
      String key, Duration ttl);
}
