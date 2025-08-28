package com.memecommerce.common.sessions.repository;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public interface SessionRepositoryV1 {
  void upsertByUserSub(String userSub, String sessionId,
      String refreshToken, Instant expiresAt, Instant now);
  GetItemResponse getByUserSub(String userSub);
  void deleteByUserSub(String userSub);
}
