package com.memecommerce.user.port.usecase.general.result;

import com.memecommerce.common.utils.UseCaseSupport;
import java.time.Instant;
import lombok.Builder;

// 파일 스냅샷을 알 수 없기에 여기서 처리
@Builder
public final class UserFileSnapshotResult {
  private final String id;
  private final String key;
  private final Long size;
  private final String createdAt;
  private final String contentType;

  public static UserFileSnapshotResult of(
      String id, String key, Long size, Instant createdAt, String contentType){
    return UserFileSnapshotResult.builder()
        .id(id)
        .key(key)
        .size(size)
        .createdAt(UseCaseSupport.isoInstant(createdAt))
        .contentType(contentType)
        .build();
  }
}
