package com.memecommerce.common.sessions.repository;

import com.memecommerce.common.sessions.entity.SessionRecord;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public interface SessionRepositoryV1 {
  void upsertByUserSub(String userSub, String refreshToken,
      Instant expiresAt, Instant now);
  Optional<SessionRecord> getByUserSub(String userSub);
  void deleteByUserSub(String userSub);
}
