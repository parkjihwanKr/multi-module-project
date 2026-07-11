package com.memecommerce.user.contract.usecase.result;

import lombok.Builder;
import lombok.Getter;

// 파일 스냅샷을 알 수 없기에 여기서 처리
@Builder
@Getter
public final class UserFileSnapshotResult {
  private final String id;
  private final String key;
  private final Long size;
  private final String createdAt;
  private final String contentType;

  public static UserFileSnapshotResult of(
      String id, String key, Long size, String createdAt, String contentType){
    return UserFileSnapshotResult.builder()
        .id(id)
        .key(key)
        .size(size)
        .createdAt(createdAt)
        .contentType(contentType)
        .build();
  }
}
