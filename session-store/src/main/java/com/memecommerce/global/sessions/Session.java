package com.memecommerce.global.sessions;

import java.time.Instant;

public record Session(
    String id,             // session_id (UUID)
    String userSub,        // Cognito user_sub (id_token에서 파싱)
    String refreshToken,   // 저장 시 암호화된 상태로 DynamoDB에 저장
    Instant createdAt,
    Instant expiresAt
) {
  public int sessionTtlSec() {
    return (int) (expiresAt.getEpochSecond() - Instant.now().getEpochSecond());
  }
}
