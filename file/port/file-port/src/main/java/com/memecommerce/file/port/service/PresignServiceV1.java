package com.memecommerce.file.port.service;

import com.memecommerce.file.port.usecase.result.PresignResult;
import java.time.Duration;

/**
 * PresignServiceV1의 역할
 *  1. S3 Bucket안에 특정 도메인에 관련된 이미지/파일을 저장하는 용도
 *  2. Bucket은 privateBucket, publicBucket으로 나뉘어 저장됨.
 * */
public interface PresignServiceV1 {

  /**
   * request S3 Bucket PresignURL
   * @param key : bucket key
   * @param contentType : image/file contentType
   * @param ttl : time to live
   * @return @{@link PresignResult}
   */
  PresignResult putPublicObject(String key, String contentType, long contentLength, Duration ttl);

  PresignResult deletePublicObject(String key, Duration ttl);

  PresignResult putPrivateObject(String key, String contentType, long contentLength, Duration ttl);

  PresignResult deletePrivateObject(String key, Duration ttl);
}
