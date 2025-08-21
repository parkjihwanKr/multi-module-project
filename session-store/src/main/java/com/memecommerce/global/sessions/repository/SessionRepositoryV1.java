package com.memecommerce.global.sessions.repository;

import java.time.Instant;
import java.util.Map;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;

public interface SessionRepositoryV1 {
  GetItemResponse getItem(String sessionId);
  void putItem(Map<String, AttributeValue> item);
  void updateItem(String sessionId, String newRefreshToken, Instant exp);
  void deleteItem(String sessionId);
}
