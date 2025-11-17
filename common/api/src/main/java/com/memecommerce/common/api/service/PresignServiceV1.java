package com.memecommerce.common.api.service;

import com.memecommerce.common.api.dto.PresignResponseDto;
import java.time.Duration;

public interface PresignServiceV1 {

  /**
   * request S3 Bucket PresignURL
   * @param key : bucket key
   * @param contentType : image/file contentType
   * @param ttl : time to live
   * @return @{@link PresignResponseDto}
   */
  PresignResponseDto presignPutObject(
      String key, String contentType, Duration ttl);

  PresignResponseDto presignDeleteObject(
      String key, Duration ttl);
}
